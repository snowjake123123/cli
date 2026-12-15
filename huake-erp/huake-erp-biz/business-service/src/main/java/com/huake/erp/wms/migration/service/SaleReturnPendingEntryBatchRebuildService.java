package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.dao.BizProductSkuSnapshotMapper;
import com.huake.erp.business.dao.BizSaleReturnOrderMapper;
import com.huake.erp.business.dao.BizSaleReturnProductBatchMapper;
import com.huake.erp.business.dao.BizSaleReturnProductSkuMapper;
import com.huake.erp.business.entity.BizSaleReturnOrder;
import com.huake.erp.business.entity.BizSaleReturnProductBatch;
import com.huake.erp.business.entity.BizSaleReturnProductSku;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.service.BizSaleReturnBatchService;
import com.huake.erp.business.vo.req.BizSaleReturnBatchQueryReq;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.api.dto.SaleReturnableShipmentBatchRespDto;
import com.huake.erp.wms.dao.WmsSaleReturnEntryMapper;
import com.huake.erp.wms.dao.WmsSaleReturnEntryProductMapper;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import com.huake.erp.wms.migration.model.SaleReturnPendingEntryBatchRebuildResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 待入库退货单上游销售退货单批次明细重建服务（TX-100 后续）。
 *
 * <p>候选为存在未完成(1)/执行中(2)下游退货入库单的销售退货单（退货单自身状态不限）：
 * 历史单据提交时批次管理未启用，批次明细表无批次选择行；若不重建，下游退货入库单
 * 无法继承批次提交入库，流程会卡在落位环节。本服务按源销售订单（sale_type/sale_id）
 * 该 SKU 的出库批次先进先出（候选按最早出库时间排序）为 returns_count 分配批次并
 * 重建批次明细行。</p>
 *
 * <p>边界：源订单无出库记录（如未出库直接退货、手工退货码）的 SKU 跳过不建行，
 * 由用户后续在退货入库落位时通过批次弹窗（WMS 实时可退查询）自行选择；
 * 按数据条件幂等：已存在批次明细行的退货单自动跳过。
 * 已完成入库单的上游退货单已由 SaleReturnBatchRebuildService 覆盖。</p>
 *
 * @author kimi0614
 * @since 2026-10-09
 */
@Slf4j
@Service
public class SaleReturnPendingEntryBatchRebuildService {

    @Resource
    private BizSaleReturnOrderMapper saleReturnOrderMapper;
    @Resource
    private BizSaleReturnProductSkuMapper saleReturnProductSkuMapper;
    @Resource
    private BizProductSkuSnapshotMapper productSkuSnapshotMapper;
    @Resource
    private BizSaleReturnBatchService saleReturnBatchService;
    @Resource
    private WmsSaleReturnEntryMapper saleReturnEntryMapper;
    @Resource
    private BizSaleReturnProductBatchMapper bizSaleReturnProductBatchMapper;
    @Resource
    private WmsSaleReturnEntryProductMapper saleReturnEntryProductMapper;
    @Resource
    private MigrationRebuildPersistService rebuildPersistService;

    /**
     * 扫描并重建全部待入库退货单上游销售退货单的批次明细。
     *
     * <p>处理步骤：1. 跨租户扫描存在未完成/执行中退货入库单且批次明细行缺失的销售退货单；
     * 2. 逐单逐 SKU 查询 WMS 可退批次候选（按最早出库时间先进先出排序）分配退货量并
     * 构造批次明细行；3. 循环外批量落库；4. 回填下游未完成入库单产品行的批次溯源字段
     * （与已完成入库单重建同构：首个批次行承担溯源引用）。单内失败不影响其他单，幂等可重跑。</p>
     *
     * @param user 当前操作用户
     * @return 重建结果统计
     */
    public SaleReturnPendingEntryBatchRebuildResult rebuildPendingEntryUpstream(SecurityUserInfo user) {
        SaleReturnPendingEntryBatchRebuildResult result = new SaleReturnPendingEntryBatchRebuildResult();
        // 1. 跨租户扫描：存在未完成/执行中退货入库单且批次明细行缺失的销售退货单（状态不限）
        List<BizSaleReturnOrder> orders = saleReturnOrderMapper.selectWithoutBatchRowsForPendingEntry();
        result.setCandidateCount(orders.size());
        if (orders.isEmpty()) {
            log.info("待入库退货单上游退货单批次重建：无待处理候选，继续核查已有批次的溯源");
            backfillPersistedBatchRows(user, result);
            return result;
        }
        List<Long> plannedOrderIds = new ArrayList<>();
        List<BizSaleReturnProductBatch> allBatchRows = new ArrayList<>();
        // 2. 逐单按单据自身租户/组织构造系统上下文（内部凭证降级），失败单记录原因不中断整体。
        // 逐单处理为迁移刻意设计：每单需独立租户上下文执行 WMS 实时可退查询，且单内失败需与整体隔离
        for (BizSaleReturnOrder order : orders) {
            SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
            SecurityUserInfo orderContext = SecurityUserInfo.build(
                    order.getTenantId(), order.getOrgId(), user == null ? null : user.getUserId());
            try {
                HuakeSecurityContextHolder.setContext(orderContext);
                SecurityUtil.setUser(orderContext);
                List<BizSaleReturnProductBatch> rows = planOrderRebuild(order, user, result);
                allBatchRows.addAll(rows);
                if (!rows.isEmpty()) {
                    plannedOrderIds.add(order.getId());
                }
            } catch (RuntimeException exception) {
                log.error("待入库退货单上游退货单批次重建失败，orderId={}", order.getId(), exception);
                result.getFailedOrderMessages().add(order.getId() + ":" + exception.getMessage());
            } finally {
                SecurityUtil.clearUser();
                if (previous != null) {
                    HuakeSecurityContextHolder.setContext(previous);
                }
            }
        }
        // 3. 循环外批量落库：插入与溯源回填同事务（TX-048），避免半完成态。
        //    插入经 MP 参数处理器回填行主键后，再计算入库产品行溯源引用（行数已逐单累计）
        if (!allBatchRows.isEmpty()) {
            List<WmsSaleReturnEntryProduct> sourceUpdates =
                    collectPendingEntryProductSource(orders, allBatchRows, user);
            rebuildPersistService.persistSaleReturnBatchRows(allBatchRows, sourceUpdates,
                    user == null ? null : user.getUserId());
            result.getRebuiltOrderIds().addAll(plannedOrderIds);
            result.setInsertedBatchRowCount(allBatchRows.size());
            result.setUpdatedEntryProductCount(sourceUpdates.size());
        }
        log.info("待入库退货单上游退货单批次重建完成，候选={}，重建单={}，批次行={}，入库明细回填={}",
                result.getCandidateCount(), result.getRebuiltOrderIds().size(),
                result.getInsertedBatchRowCount(), result.getUpdatedEntryProductCount());
        // 4. TX-171 补回填兜底：批次行已存在（如手工保存上游退货单批次明细）但下游入库产品行
        //    溯源键未回填的单子，原"批次行缺失"候选判定会永久跳过——此处按同一事务补齐回填。
        backfillPersistedBatchRows(user, result);
        return result;
    }

    /**
     * TX-171 补回填：批次行已存在但下游未完成退货入库单产品行溯源键未回填的单子，
     * 按已有批次行（bill_id + sku_snapshot_id 匹配，首批承担溯源引用）回填下游产品行
     * 的溯源字段；仅补空、不覆盖已有值。单内失败不影响其他单，幂等可重跑。
     *
     * @param user   当前操作用户
     * @param result 重建结果统计（回填数并入 updatedEntryProductCount）
     */
    private void backfillPersistedBatchRows(SecurityUserInfo user,
                                            SaleReturnPendingEntryBatchRebuildResult result) {
        List<BizSaleReturnOrder> orders = saleReturnOrderMapper.selectPersistedBatchRowsMissingBackfill();
        if (orders.isEmpty()) {
            return;
        }
        int backfilled = 0;
        for (BizSaleReturnOrder order : orders) {
            SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
            SecurityUserInfo orderContext = SecurityUserInfo.build(
                    order.getTenantId(), order.getOrgId(), user == null ? null : user.getUserId());
            try {
                HuakeSecurityContextHolder.setContext(orderContext);
                SecurityUtil.setUser(orderContext);
                backfilled += backfillOrderProductSources(order, user);
            } catch (RuntimeException exception) {
                log.error("待入库退货单溯源补回填失败，orderId={}", order.getId(), exception);
                result.getFailedOrderMessages().add(order.getId() + ":溯源补回填失败:" + exception.getMessage());
            } finally {
                SecurityUtil.clearUser();
                if (previous != null) {
                    HuakeSecurityContextHolder.setContext(previous);
                }
            }
        }
        result.setUpdatedEntryProductCount(result.getUpdatedEntryProductCount() + backfilled);
        log.info("待入库退货单溯源补回填完成，候选={}，回填={}", orders.size(), backfilled);
    }

    /**
     * 单个候选销售退货单：按已有批次行回填其未完成退货入库单产品行的溯源字段（仅补空）。
     *
     * @param order 销售退货单
     * @return 实际回填的产品行数
     */
    private int backfillOrderProductSources(BizSaleReturnOrder order, SecurityUserInfo user) {
        List<BizSaleReturnProductBatch> persisted = bizSaleReturnProductBatchMapper
                .selectList(new LambdaQueryWrapper<BizSaleReturnProductBatch>()
                        .eq(BizSaleReturnProductBatch::getBillId, order.getId())
                        .eq(BizSaleReturnProductBatch::getDeleteFlag, false)
                        .orderByAsc(BizSaleReturnProductBatch::getId));
        if (persisted.isEmpty()) {
            return 0;
        }
        // 复用主流程的快照 → SKU 行映射；不能拿快照 ID 直接查 SKU 行 ID map。
        List<WmsSaleReturnEntryProduct> updates = collectPendingEntryProductSource(List.of(order), persisted, user);
        if (!updates.isEmpty()) {
            rebuildPersistService.persistSaleReturnBatchRows(List.of(), updates, user == null ? null : user.getUserId());
        }
        return updates.size();
    }

    /**
     * 计算单张未完成销售退货单的批次明细重建行。
     *
     * <p>步骤：1. 查退货单 SKU 行（退货量大于 0）并经 SKU 快照补产品 ID；2. 逐 SKU
     * 查询 WMS 可退批次候选（按最早出库时间先进先出排序）；3. 按退货量顺序分配批次
     * 构造明细行；无候选的 SKU 跳过并计数。</p>
     *
     * @param order 销售退货单
     * @param user  当前操作用户
     * @return 批次明细重建行
     */
    private List<BizSaleReturnProductBatch> planOrderRebuild(BizSaleReturnOrder order, SecurityUserInfo user,
                                                             SaleReturnPendingEntryBatchRebuildResult result) {
        List<BizSaleReturnProductBatch> rows = new ArrayList<>();
        // 1. 跨租户手写 SQL 查退货单 SKU 行，退货量大于 0 的行参与批次分配
        List<BizSaleReturnProductSku> skuRows = saleReturnProductSkuMapper
                .selectByBillIdsIgnoreTenant(List.of(order.getId())).stream()
                .filter(row -> row.getReturnsCount() != null
                        && row.getReturnsCount().compareTo(BigDecimal.ZERO) > 0)
                .toList();
        // 循环外批量跨租户联查 SPU 快照补产品 ID（快照表无 pd_id 列，产品 ID 必须来自 SPU 快照联查）
        Map<Long, BizProductSkuSnapshot> snapshots = skuRows.isEmpty() ? Map.of()
                : productSkuSnapshotMapper.querySkuSnapshotWithProductByIdsIgnoreTenant(skuRows.stream()
                        .map(BizSaleReturnProductSku::getSkuSnapshotId).filter(Objects::nonNull).toList())
                .stream().collect(Collectors.toMap(BizProductSkuSnapshot::getSkuSnapshotId,
                        Function.identity(), (first, second) -> first));
        for (BizSaleReturnProductSku skuRow : skuRows) {
            BizProductSkuSnapshot snapshot = snapshots.get(skuRow.getSkuSnapshotId());
            if (snapshot == null || snapshot.getSkuPdId() == null || snapshot.getPdId() == null) {
                throw new IllegalStateException("SALE_RETURN_SOURCE_INCOMPLETE");
            }
            // 2. 查询 WMS 可退批次完整候选（含批次身份字段），按最早出库时间先进先出排序
            BizSaleReturnBatchQueryReq request = new BizSaleReturnBatchQueryReq();
            request.setSaleType(order.getSaleType());
            request.setSaleId(order.getSaleId());
            request.setPdId(snapshot.getPdId());
            request.setSkuPdId(snapshot.getSkuPdId());
            List<SaleReturnableShipmentBatchRespDto> candidates = saleReturnBatchService
                    .outboundBatchCandidates(request);
            candidates.sort(Comparator.comparing(SaleReturnableShipmentBatchRespDto::getEarliestShipmentAt,
                    Comparator.nullsLast(Comparator.naturalOrder())));
            if (candidates.isEmpty()) {
                throw new IllegalStateException("SALE_RETURN_SOURCE_INCOMPLETE");
            }
            // 3. 按候选顺序（最早出库优先）分配退货量构造批次明细行
            BigDecimal remaining = Objects.requireNonNullElse(skuRow.getReturnsCount(),
                    BigDecimal.ZERO);
            for (SaleReturnableShipmentBatchRespDto candidate : candidates) {
                if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                    break;
                }
                BigDecimal available = candidate.getWmsReturnableQuantity() == null
                        ? BigDecimal.ZERO : candidate.getWmsReturnableQuantity();
                if (available.compareTo(java.math.BigDecimal.ZERO) <= 0) {
                    continue;
                }
                BigDecimal allocated = available.min(remaining);
                rows.add(buildBatchRow(order, skuRow, candidate, allocated, user));
                remaining = remaining.subtract(allocated);
            }
            if (remaining.signum() > 0) {
                throw new IllegalStateException("SALE_RETURN_RETURNABLE_QUANTITY_INSUFFICIENT");
            }
        }
        return rows;
    }

    /**
     * 构造批次明细行：批次身份（稳定键/批次号/类型/效期）取 WMS 可退候选，退货单与
     * SKU 行锚定历史单据。
     */
    private BizSaleReturnProductBatch buildBatchRow(BizSaleReturnOrder order,
                                                    BizSaleReturnProductSku skuRow,
                                                    SaleReturnableShipmentBatchRespDto candidate,
                                                    BigDecimal quantity, SecurityUserInfo user) {
        BizSaleReturnProductBatch row = new BizSaleReturnProductBatch();
        // 下游产品行在批量插入前需要引用批次主键，因此必须预生成。
        row.setId(IdWorker.getId());
        row.setBillId(order.getId());
        row.setBillProductSkuId(skuRow.getId());
        row.setReturnableBatchKey(candidate.getReturnableBatchKey());
        row.setPdId(candidate.getPdId());
        row.setSkuPdId(candidate.getSkuPdId());
        row.setSourceSystemBatchNo(candidate.getSystemBatchNo());
        row.setSourceSystemBatchType(candidate.getSystemBatchType());
        row.setSourceExternalBatchNo(candidate.getExternalBatchNo());
        row.setProductionDate(candidate.getProductionDate());
        row.setExpiryDate(candidate.getExpiryDate());
        row.setReturnQuantity(quantity);
        row.setOrgId(order.getOrgId());
        row.setTenantId(order.getTenantId());
        row.setCreateBy(user == null ? null : user.getUserId());
        row.setUpdateBy(user == null ? null : user.getUserId());
        return row;
    }

    /**
     * 计算下游未完成退货入库单产品行的批次溯源回填行（只计算不落库）。
     *
     * <p>与已完成入库单重建同构：入库产品行经 SKU 快照匹配源退货单 SKU 行的首个重建
     * 批次行，由首批承担溯源引用；无批次行的 SKU（源订单无出库记录或退货量为 0）对应
     * 产品行保留原样，由用户入库落位时自行选择。全部数据循环外一次预加载，
     * 落库由 {@link MigrationRebuildPersistService} 与批次行插入同事务完成。</p>
     *
     * @param orders    已重建的销售退货单
     * @param batchRows 已计算的批次明细行（行主键已回填）
     * @param user      当前操作用户
     * @return 入库产品行溯源回填行
     */
    private List<WmsSaleReturnEntryProduct> collectPendingEntryProductSource(
            List<BizSaleReturnOrder> orders,
            List<BizSaleReturnProductBatch> batchRows,
            SecurityUserInfo user) {
        List<Long> orderIds = orders.stream().map(BizSaleReturnOrder::getId).toList();
        // 1. 批次行按退货单 SKU 行分组取首批（插入顺序第一行承担溯源引用）
        Map<Long, BizSaleReturnProductBatch> firstBatchBySkuRow = batchRows.stream()
                .collect(Collectors.toMap(BizSaleReturnProductBatch::getBillProductSkuId,
                        Function.identity(), (first, second) -> first));
        // 2. 退货单 SKU 行按单建 SKU 快照到 SKU 行 ID 的映射（与入库产品行按快照匹配）
        Map<Long, Map<Long, Long>> skuRowIdBySnapshotByOrder = new HashMap<>();
        for (BizSaleReturnProductSku skuRow : saleReturnProductSkuMapper
                .selectByBillIdsIgnoreTenant(orderIds)) {
            Long previous = skuRowIdBySnapshotByOrder.computeIfAbsent(skuRow.getBillId(), key -> new HashMap<>())
                    .putIfAbsent(skuRow.getSkuSnapshotId(), skuRow.getId());
            if (previous != null && !Objects.equals(previous, skuRow.getId())) {
                throw new IllegalStateException("SALE_RETURN_SKU_SOURCE_AMBIGUOUS");
            }
        }
        // 3. 候选退货单的未完成退货入库单及其产品行，一次跨租户预加载
        List<WmsSaleReturnEntry> entries = saleReturnEntryMapper
                .selectPendingBySourceBillIdsIgnoreTenant(orderIds);
        if (entries.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> sourceBillByEntry = entries.stream().collect(Collectors.toMap(
                WmsSaleReturnEntry::getEntryId, WmsSaleReturnEntry::getSourceBillId, (first, second) -> first));
        List<WmsSaleReturnEntryProduct> products = saleReturnEntryProductMapper
                .selectByEntryIdsIgnoreTenant(entries.stream().map(WmsSaleReturnEntry::getEntryId).toList());
        // 4. 入库产品行经 SKU 快照匹配源退货单 SKU 行的首个重建批次行并装配溯源字段
        List<WmsSaleReturnEntryProduct> updates = new ArrayList<>();
        for (WmsSaleReturnEntryProduct product : products) {
            Long returnOrderId = sourceBillByEntry.get(product.getOrderId());
            Map<Long, Long> skuRowIdBySnapshot = returnOrderId == null ? null
                    : skuRowIdBySnapshotByOrder.get(returnOrderId);
            Long skuRowId = skuRowIdBySnapshot == null ? null
                    : skuRowIdBySnapshot.get(product.getSkuSnapshotId());
            BizSaleReturnProductBatch firstBatch = skuRowId == null ? null : firstBatchBySkuRow.get(skuRowId);
            if (firstBatch == null) {
                continue;
            }
            if (Objects.equals(product.getSourceSaleReturnProductBatchId(), firstBatch.getId())
                    && Objects.equals(product.getSourceReturnableBatchKey(), firstBatch.getReturnableBatchKey())
                    && Objects.equals(product.getSourceSystemBatchNo(), firstBatch.getSourceSystemBatchNo())
                    && Objects.equals(product.getSourceSystemBatchType(), firstBatch.getSourceSystemBatchType())
                    && Objects.equals(product.getSourceExternalBatchNo(), firstBatch.getSourceExternalBatchNo())) {
                continue;
            }
            product.setSourceSaleReturnProductBatchId(firstBatch.getId());
            product.setSourceReturnableBatchKey(firstBatch.getReturnableBatchKey());
            product.setSourceSystemBatchNo(firstBatch.getSourceSystemBatchNo());
            product.setSourceSystemBatchType(firstBatch.getSourceSystemBatchType());
            product.setSourceExternalBatchNo(firstBatch.getSourceExternalBatchNo());
            updates.add(product);
        }
        return updates;
    }
}
