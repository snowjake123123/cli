package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.fms.dao.FmsInventoryReconciliationBuildMapper;
import com.huake.erp.fms.dao.FmsInventoryReconciliationResultMapper;
import com.huake.erp.fms.entity.FmsInventoryReconciliationBuild;
import com.huake.erp.fms.entity.FmsInventoryReconciliationResult;
import com.huake.erp.fms.internal.model.FmsInventoryCostAggregate;
import com.huake.erp.fms.internal.model.FmsInventoryDataWatermark;
import com.huake.erp.fms.internal.model.FmsInventoryWmsBusinessException;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.api.dto.InventoryReconciliationFactBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryReconciliationFactBatchRespDto;
import com.huake.erp.wms.api.dto.InventoryReconciliationFactCursorDto;
import com.huake.erp.wms.api.dto.InventoryReconciliationFactItemDto;
import com.huake.erp.wms.api.dto.InventoryReconciliationWatermarkQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryReconciliationWatermarkRespDto;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 库存对账异步构建执行服务。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FmsInventoryReconciliationWorkerService {

    private static final int BATCH_SIZE = 500;
    private static final int AMOUNT_SCALE = 6;
    private final FmsInventoryReconciliationBuildMapper buildMapper;
    private final FmsInventoryReconciliationResultMapper resultMapper;
    private final RemoteWmsQueryService remoteWmsQueryService;

    @Resource(name = "inventoryReconciliationTaskExecutor")
    private ThreadPoolTaskExecutor taskExecutor;

    /**
     * 在 prepare 事务提交后提交构建任务。
     *
     * @param buildId 构建 ID
     * @param user    提交时的完整登录上下文
     */
    public void submitAfterCommit(Long buildId, SecurityUserInfo user) {
        Runnable task = () -> {
            try {
                taskExecutor.execute(() -> execute(buildId, user));
            } catch (RuntimeException exception) {
                buildMapper.markFailed(buildId, "INV_RECON_EXECUTOR_REJECTED", truncate(exception.getMessage()));
                log.error("库存对账构建任务提交失败，buildId={}", buildId, exception);
            }
        };
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    private void execute(Long buildId, SecurityUserInfo user) {
        long started = System.currentTimeMillis();
        try {
            HuakeSecurityContextHolder.setContext(user);
            FmsInventoryReconciliationBuild build = buildMapper.selectById(buildId);
            if (build == null || !Objects.equals(build.getStatus(), 0)) {
                return;
            }
            // 1. 固定首次水位分批拉取 WMS 数量事实。
            buildMapper.updateStage(buildId, 1);
            pullWmsFacts(build, user);
            if (resultMapper.countSkuProductConflicts(buildId, build.getOrgId()) > 0) {
                throw new IllegalStateException("INV_RECON_SKU_PRODUCT_CONFLICT");
            }
            verifyWmsWatermark(build);

            // 2. 批量补齐 ERP 原始主数据快照。
            buildMapper.updateStage(buildId, 2);
            resultMapper.enrichMasterData(buildId, build.getOrgId());
            if (resultMapper.countMissingMasterData(buildId, build.getOrgId()) > 0) {
                throw new IllegalStateException("INV_RECON_MASTER_DATA_MISSING");
            }

            // 3. 校验成本完整性并按仓库数量比例分摊金额。
            buildMapper.updateStage(buildId, 3);
            assembleCosts(build);
            verifyErpWatermarks(build);

            // 4. 只有全部阶段成功才发布 READY。
            buildMapper.updateStage(buildId, 4);
            long rowCount = resultMapper.countBuildResults(buildId, build.getOrgId());
            if (buildMapper.markReady(buildId, rowCount, LocalDateTime.now().plusHours(24)) != 1) {
                throw new IllegalStateException("INV_RECON_READY_CAS_FAILED");
            }
            log.info("库存对账构建完成，buildId={}，rowCount={}，costMs={}",
                    buildId, rowCount, System.currentTimeMillis() - started);
        } catch (Exception exception) {
            String code = stableErrorCode(exception);
            buildMapper.markFailed(buildId, code, truncate(exception.getMessage()));
            log.error("库存对账构建失败，buildId={}，errorCode={}", buildId, code, exception);
        } finally {
            HuakeSecurityContextHolder.clearContext();
        }
    }

    private void pullWmsFacts(FmsInventoryReconciliationBuild build, SecurityUserInfo user) {
        if (build.getWmsWatermarkRecordedAt() == null && build.getWmsBoundedFactCount() == 0) {
            return;
        }
        InventoryReconciliationFactCursorDto cursor = null;
        do {
            InventoryReconciliationFactBatchQueryReqDto request = new InventoryReconciliationFactBatchQueryReqDto();
            request.setOrgId(build.getOrgId());
            request.setStartTime(build.getStartTime());
            request.setEndTimeExclusive(build.getEndTimeExclusive());
            request.setSnapshotRecordedAt(build.getWmsWatermarkRecordedAt());
            request.setSnapshotMovementDetailId(build.getWmsWatermarkDetailId());
            request.setLimit(BATCH_SIZE);
            if (cursor != null) {
                request.setLastSkuPdId(cursor.getSkuPdId());
                request.setLastWarehouseType(cursor.getWarehouseType());
                request.setLastWarehouseId(cursor.getWarehouseId());
            }
            InventoryReconciliationFactBatchRespDto batch = queryFactWithRetry(request);
            validateBatchContract(cursor, batch);
            List<FmsInventoryReconciliationResult> rows = batch.getItems().stream()
                    .map(item -> toResult(build, user, item)).toList();
            if (!rows.isEmpty()) {
                resultMapper.insertBatch(rows);
                buildMapper.incrementProcessedCount(build.getId(), rows.size());
            }
            cursor = batch.getNextCursor();
        } while (cursor != null);
    }

    private InventoryReconciliationFactBatchRespDto queryFactWithRetry(
            InventoryReconciliationFactBatchQueryReqDto request) {
        RuntimeException last = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                BaseResult<InventoryReconciliationFactBatchRespDto> response =
                        remoteWmsQueryService.inventoryReconciliationFactBatchQuery(request);
                if (response != null && response.isSuccess() && response.getData() != null) {
                    return response.getData();
                }
                throw new FmsInventoryWmsBusinessException();
            } catch (FmsInventoryWmsBusinessException exception) {
                throw new IllegalStateException("INV_RECON_WMS_BUSINESS_ERROR", exception);
            } catch (RuntimeException exception) {
                if (exception instanceof FeignException feignException
                        && (feignException.status() == 401 || feignException.status() == 403)) {
                    throw new IllegalStateException("INV_RECON_WMS_AUTH_FAILED", exception);
                }
                last = exception;
                log.warn("库存对账 WMS 批查失败，attempt={}，skuCursor={}", attempt, request.getLastSkuPdId());
            }
        }
        throw new IllegalStateException("INV_RECON_WMS_QUERY_FAILED", last);
    }

    private void verifyWmsWatermark(FmsInventoryReconciliationBuild build) {
        if (build.getWmsWatermarkRecordedAt() == null && build.getWmsBoundedFactCount() == 0) {
            return;
        }
        InventoryReconciliationWatermarkQueryReqDto request = new InventoryReconciliationWatermarkQueryReqDto();
        request.setOrgId(build.getOrgId());
        request.setEndTimeExclusive(build.getEndTimeExclusive());
        request.setVerifyMode(1);
        request.setSnapshotRecordedAt(build.getWmsWatermarkRecordedAt());
        request.setSnapshotMovementDetailId(build.getWmsWatermarkDetailId());
        BaseResult<InventoryReconciliationWatermarkRespDto> response =
                remoteWmsQueryService.inventoryReconciliationWatermarkQuery(request);
        if (response == null || !response.isSuccess() || response.getData() == null
                || !Objects.equals(build.getWmsBoundedFactCount(), response.getData().getBoundedFactCount())) {
            throw new IllegalStateException("INV_RECON_WMS_SNAPSHOT_CHANGED");
        }
    }

    private void assembleCosts(FmsInventoryReconciliationBuild build) {
        if (resultMapper.countOrphanCostDimensions(
                build.getId(), build.getOrgId(), build.getEndTimeExclusive()) > 0) {
            throw new IllegalStateException("INV_RECON_COST_WITHOUT_WMS_FACT");
        }
        if (resultMapper.countMissingAdjustmentBaselines(
                build.getId(), build.getOrgId(), build.getEndTimeExclusive()) > 0) {
            throw new IllegalStateException("INV_RECON_ADJUSTMENT_BASELINE_MISSING");
        }
        List<FmsInventoryReconciliationResult> rows = resultMapper.selectBuildResults(build.getId(), build.getOrgId());
        Map<String, List<FmsInventoryReconciliationResult>> groups = rows.stream()
                .collect(Collectors.groupingBy(this::groupKey));
        List<Long> skuPdIds = rows.stream().map(FmsInventoryReconciliationResult::getSkuPdId).distinct().toList();
        Map<String, FmsInventoryCostAggregate> costs = loadCosts(build, skuPdIds);
        for (Map.Entry<String, List<FmsInventoryReconciliationResult>> entry : groups.entrySet()) {
            FmsInventoryCostAggregate cost = costs.get(entry.getKey());
            validateCostQuantities(entry.getValue(), cost);
            allocateGroup(entry.getValue(), cost);
        }
        for (int from = 0; from < rows.size(); from += BATCH_SIZE) {
            resultMapper.updateAmountsBatch(rows.subList(from, Math.min(from + BATCH_SIZE, rows.size())));
        }
    }

    private Map<String, FmsInventoryCostAggregate> loadCosts(
            FmsInventoryReconciliationBuild build, List<Long> skuPdIds) {
        Map<String, FmsInventoryCostAggregate> result = new HashMap<>();
        for (int from = 0; from < skuPdIds.size(); from += BATCH_SIZE) {
            List<Long> batch = skuPdIds.subList(from, Math.min(from + BATCH_SIZE, skuPdIds.size()));
            for (FmsInventoryCostAggregate cost : resultMapper.selectCostAggregates(
                    build.getOrgId(), build.getStartTime(), build.getEndTimeExclusive(), batch)) {
                result.put(cost.getSkuPdId() + ":" + cost.getWarehouseType(), cost);
            }
        }
        return result;
    }

    private void validateCostQuantities(
            List<FmsInventoryReconciliationResult> rows, FmsInventoryCostAggregate cost) {
        BigDecimal inbound = sum(rows, FmsInventoryReconciliationResult::getCostBearingInboundQty);
        BigDecimal reverseInbound = sum(rows, FmsInventoryReconciliationResult::getCostBearingReverseInboundQty);
        BigDecimal outbound = sum(rows, FmsInventoryReconciliationResult::getCostBearingOutboundQty);
        BigDecimal reverseOutbound = sum(rows, FmsInventoryReconciliationResult::getCostBearingReverseOutboundQty);
        if (cost == null && inbound.signum() == 0 && reverseInbound.signum() == 0
                && outbound.signum() == 0 && reverseOutbound.signum() == 0) {
            return;
        }
        if (cost == null || inbound.compareTo(zero(cost.getInboundQty())) != 0
                || reverseInbound.compareTo(zero(cost.getReverseInboundQty())) != 0
                || outbound.compareTo(zero(cost.getOutboundQty())) != 0
                || reverseOutbound.compareTo(zero(cost.getReverseOutboundQty())) != 0) {
            throw new IllegalStateException("INV_RECON_COST_QUANTITY_MISMATCH");
        }
    }

    private void allocateGroup(List<FmsInventoryReconciliationResult> rows, FmsInventoryCostAggregate cost) {
        if (cost == null) {
            cost = new FmsInventoryCostAggregate();
        }
        rows.sort(Comparator.comparing(FmsInventoryReconciliationResult::getWarehouseId));
        // 六项分摊分母统一使用 costBearing 数量（非调拨口径）：成本金额聚合不含调拨结转，
        // 用含调拨的原始数量当分母会在调拨净额抵零时误判分母为零。
        boolean allocationAbnormal = allocate(rows, zero(cost.getOpeningAmount()),
                FmsInventoryReconciliationResult::getCostBearingOpeningBalance,
                FmsInventoryReconciliationResult::setOpeningBalanceAmount);
        allocationAbnormal |= allocate(rows, zero(cost.getInboundAmount()),
                FmsInventoryReconciliationResult::getCostBearingInboundQty,
                FmsInventoryReconciliationResult::setInboundAmount);
        allocationAbnormal |= allocate(rows, zero(cost.getReverseInboundAmount()),
                FmsInventoryReconciliationResult::getCostBearingReverseInboundQty,
                FmsInventoryReconciliationResult::setReverseInboundAmount);
        allocationAbnormal |= allocate(rows, zero(cost.getOutboundAmount()),
                FmsInventoryReconciliationResult::getCostBearingOutboundQty,
                FmsInventoryReconciliationResult::setOutboundGrossAmount);
        allocationAbnormal |= allocate(rows, zero(cost.getReverseOutboundAmount()),
                FmsInventoryReconciliationResult::getCostBearingReverseOutboundQty,
                FmsInventoryReconciliationResult::setReverseOutboundAmount);
        allocationAbnormal |= allocate(rows, zero(cost.getClosingAmount()),
                FmsInventoryReconciliationResult::getCostBearingClosingBalance,
                FmsInventoryReconciliationResult::setClosingBalanceAmount);
        // lambda 捕获要求实际最终变量，单独承接异常标记。
        boolean finalAllocationAbnormal = allocationAbnormal;
        rows.forEach(row -> {
            row.setEntryAmount(row.getInboundAmount().subtract(row.getReverseInboundAmount()));
            row.setOutboundAmount(row.getOutboundGrossAmount().subtract(row.getReverseOutboundAmount()));
            // 结存单价按非调拨口径数量计算；数量为零时单价置零（金额已保留，差异由状态位暴露）。
            row.setInvUnitPrice(row.getCostBearingClosingBalance().signum() == 0 ? BigDecimal.ZERO
                    : row.getClosingBalanceAmount().divide(row.getCostBearingClosingBalance(), AMOUNT_SCALE, RoundingMode.HALF_UP));
            // 分摊异常（数量平但金额不平，如历史 0 元出库）不阻断构建：整笔金额已保留在组内，
            // 标记成本状态为异常（2），由对账报告暴露差异供人工核对。
            row.setCostDataStatus(finalAllocationAbnormal ? 2 : 1);
        });
    }

    /**
     * 组内按数量比例分摊单项金额。
     *
     * @return 是否发生零分母摊不平（分母为零且金额非零）：金额整笔保留在组内末行以保证
     * 组内总额守恒，由调用方标记组合成本状态异常，不再阻断整个构建。
     */
    private boolean allocate(List<FmsInventoryReconciliationResult> rows, BigDecimal amount,
                             Function<FmsInventoryReconciliationResult, BigDecimal> quantity,
                             java.util.function.BiConsumer<FmsInventoryReconciliationResult, BigDecimal> setter) {
        BigDecimal denominator = sum(rows, quantity);
        if (denominator.signum() == 0) {
            if (amount.signum() != 0) {
                rows.forEach(row -> setter.accept(row, BigDecimal.ZERO));
                setter.accept(rows.get(rows.size() - 1), amount);
                return true;
            }
            rows.forEach(row -> setter.accept(row, BigDecimal.ZERO));
            return false;
        }
        BigDecimal allocated = BigDecimal.ZERO;
        for (int index = 0; index < rows.size(); index++) {
            BigDecimal value = index == rows.size() - 1 ? amount.subtract(allocated)
                    : amount.multiply(zero(quantity.apply(rows.get(index))))
                    .divide(denominator, AMOUNT_SCALE, RoundingMode.HALF_UP);
            setter.accept(rows.get(index), value);
            allocated = allocated.add(value);
        }
        return false;
    }

    private void verifyErpWatermarks(FmsInventoryReconciliationBuild build) {
        FmsInventoryDataWatermark cost = buildMapper.selectCostWatermark(build.getOrgId());
        FmsInventoryDataWatermark dimension = buildMapper.selectDimensionWatermark(build.getOrgId());
        if (!sameWatermark(build.getCostWatermarkUpdateTime(), build.getCostWatermarkId(), cost)
                || !sameWatermark(build.getDimensionWatermarkUpdateTime(), build.getDimensionWatermarkId(), dimension)) {
            throw new IllegalStateException("SNAPSHOT_CHANGED");
        }
    }

    private boolean sameWatermark(LocalDateTime time, Long id, FmsInventoryDataWatermark actual) {
        return actual != null && Objects.equals(time, actual.getUpdateTime())
                && Objects.equals(id, actual.getId() == null ? 0L : actual.getId());
    }

    private FmsInventoryReconciliationResult toResult(FmsInventoryReconciliationBuild build,
                                                      SecurityUserInfo user,
                                                      InventoryReconciliationFactItemDto item) {
        FmsInventoryReconciliationResult result = new FmsInventoryReconciliationResult();
        // 批量写入前需要稳定主键，供后续 CASE 批量更新金额。
        result.setId(IdWorker.getId());
        result.setBuildId(build.getId());
        result.setPdId(item.getPdId());
        result.setSkuPdId(item.getSkuPdId());
        result.setWarehouseType(item.getWarehouseType());
        result.setWarehouseId(item.getWarehouseId());
        result.setOpeningBalance(zero(item.getOpeningQty()));
        // 期初/期末取非调拨（单据类型 20/21）净额：成本金额聚合不含调拨结转，分摊分母必须同口径。
        result.setCostBearingOpeningBalance(zero(item.getCostBearingOpeningQty()));
        result.setCostBearingClosingBalance(zero(item.getCostBearingClosingQty()));
        result.setInboundQty(zero(item.getInboundQty()));
        result.setReverseInboundQty(zero(item.getReverseInboundQty()));
        result.setEntryBalance(zero(item.getNetInboundQty()));
        result.setOutboundQty(zero(item.getOutboundQty()));
        result.setReverseOutboundQty(zero(item.getReverseOutboundQty()));
        result.setOutboundBalance(zero(item.getNetOutboundQty()));
        result.setClosingBalance(zero(item.getClosingQty()));
        result.setCostBearingInboundQty(zero(item.getCostBearingInboundQty()));
        result.setCostBearingReverseInboundQty(zero(item.getCostBearingReverseInboundQty()));
        result.setCostBearingOutboundQty(zero(item.getCostBearingOutboundQty()));
        result.setCostBearingReverseOutboundQty(zero(item.getCostBearingReverseOutboundQty()));
        result.setTenantId(build.getTenantId());
        result.setOrgId(build.getOrgId());
        result.setCreateBy(user.getUserId());
        result.setUpdateBy(user.getUserId());
        return result;
    }

    private void validateBatchContract(InventoryReconciliationFactCursorDto previous,
                                       InventoryReconciliationFactBatchRespDto batch) {
        if (batch == null || batch.getItems() == null || batch.getHasMore() == null
                || batch.getItems().size() > BATCH_SIZE) {
            throw new IllegalStateException("INV_RECON_WMS_CURSOR_INVALID");
        }
        if (Boolean.TRUE.equals(batch.getHasMore())
                && (batch.getItems().isEmpty() || batch.getNextCursor() == null)) {
            throw new IllegalStateException("INV_RECON_WMS_CURSOR_INVALID");
        }
        if (Boolean.FALSE.equals(batch.getHasMore()) && batch.getNextCursor() != null) {
            throw new IllegalStateException("INV_RECON_WMS_CURSOR_INVALID");
        }
        if (!batch.getItems().isEmpty()) {
            InventoryReconciliationFactItemDto last = batch.getItems().get(batch.getItems().size() - 1);
            InventoryReconciliationFactCursorDto lastCursor = toCursor(last);
            if (previous != null && compareCursor(previous, lastCursor) >= 0
                    || batch.getNextCursor() != null && compareCursor(lastCursor, batch.getNextCursor()) != 0) {
                throw new IllegalStateException("INV_RECON_WMS_CURSOR_INVALID");
            }
        }
    }

    private InventoryReconciliationFactCursorDto toCursor(InventoryReconciliationFactItemDto item) {
        InventoryReconciliationFactCursorDto cursor = new InventoryReconciliationFactCursorDto();
        cursor.setSkuPdId(item.getSkuPdId());
        cursor.setWarehouseType(item.getWarehouseType());
        cursor.setWarehouseId(item.getWarehouseId());
        return cursor;
    }

    private int compareCursor(InventoryReconciliationFactCursorDto left,
                              InventoryReconciliationFactCursorDto right) {
        int sku = left.getSkuPdId().compareTo(right.getSkuPdId());
        if (sku != 0) {
            return sku;
        }
        int type = left.getWarehouseType().compareTo(right.getWarehouseType());
        return type != 0 ? type : left.getWarehouseId().compareTo(right.getWarehouseId());
    }

    private BigDecimal sum(List<FmsInventoryReconciliationResult> rows,
                           Function<FmsInventoryReconciliationResult, BigDecimal> getter) {
        return rows.stream().map(getter).map(this::zero).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String groupKey(FmsInventoryReconciliationResult row) {
        return row.getSkuPdId() + ":" + row.getWarehouseType();
    }

    private String stableErrorCode(Exception exception) {
        String message = exception.getMessage();
        return message != null && message.startsWith("INV_RECON") || "SNAPSHOT_CHANGED".equals(message)
                ? message : "INV_RECON_BUILD_FAILED";
    }

    private String truncate(String message) {
        return message == null ? null : message.substring(0, Math.min(message.length(), 500));
    }

}
