package com.huake.erp.business.service.change;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.internal.model.SaleChangeQuantitySagaContext;
import com.huake.erp.business.util.BizSourceOrderLockUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.api.dto.InventoryOwnershipChangeRespDto;
import com.huake.erp.wms.api.dto.SalesCommitmentReleaseSourceDto;
import com.huake.erp.wms.api.dto.SalesInventoryCommitmentAdjustItemDto;
import com.huake.erp.wms.api.dto.SalesInventoryCommitmentAdjustItemRespDto;
import com.huake.erp.wms.api.dto.SalesInventoryCommitmentAdjustRespDto;
import com.huake.erp.wms.service.inv.WmsInventoryCostOrchestrationService;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 核对WMS销售库存占用调整（动作38）的完整返回结果后，按原变更键结转成本，不再次释放库存。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class SaleChangeQuantityCostSagaHandler implements SagaStepHandler {

    /**
     * 用于选择“销售减量库存成本结转”处理步骤的标识。
     */
    public static final String HANDLER_KEY = "SALE_CHANGE_QUANTITY_COST";

    @Resource
    private SagaStepService stepService;
    @Resource
    private BizSaleChangeQuantityGateService gateService;
    @Resource
    private WmsInventoryCostOrchestrationService costService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        SaleChangeQuantitySagaContext context = JSON.parseObject(step.getHandlerPayload(), SaleChangeQuantitySagaContext.class);
        BizSourceOrderLockUtil.executeWithSourceLocks(List.of(saga.getRootBusinessId()), () -> {
            gateService.rejectOriginalTasks(saga.getBusinessType(), saga.getRootBusinessId(), context.execution().facts(), saga.getId());
            SagaStep dependency = stepService.requireSucceededDependency(step);
            SalesInventoryCommitmentAdjustRespDto response = JSON.parseObject(
                    dependency.getResultPayload(), SalesInventoryCommitmentAdjustRespDto.class);
            validate(context, dependency.getOperationId(), response);
            costService.settleOwnershipTransfers(dependency.getOperationId(), response.getOwnershipChanges());
            log.info("销售库存占用释放结果核对及专用库存转公共库存成本结转完成，sagaId={}，operationId={}", saga.getId(), dependency.getOperationId());
        });
    }

    /**
     * 核对库存占用记录、变更后数量及各实收明细释放量；缺少记录或来源不匹配时停止后续处理。
     */
    private void validate(SaleChangeQuantitySagaContext context, String operationId,
                          SalesInventoryCommitmentAdjustRespDto response) {
        if (response == null || !Objects.equals(operationId, response.getOperationId())
                || response.getItems() == null || response.getOwnershipChanges() == null) {
            throw inconsistent(operationId, "承诺回执缺失或操作号不符");
        }
        Map<String, SalesInventoryCommitmentAdjustItemDto> expected = context.execution().actions().commitment().getItems().stream()
                .collect(Collectors.toMap(item -> item.getReservationBillProduct().getLineKey(), Function.identity()));
        Map<String, BigDecimal> before = context.execution().facts().commitments().stream()
                .collect(Collectors.toMap(item -> item.getRequestKey(), item -> item.getCurrentOccupiedQty()));
        Set<String> actual = new HashSet<>();
        Map<Long, SalesInventoryCommitmentAdjustItemDto> byReceipt = new HashMap<>();
        Map<Long, BigDecimal> expectedByReceipt = new HashMap<>();
        for (SalesInventoryCommitmentAdjustItemRespDto result : response.getItems()) {
            SalesInventoryCommitmentAdjustItemDto item = expected.get(result.getLineKey());
            if (item == null || !actual.add(result.getLineKey()) || !Objects.equals(item.getStockUpType(), result.getStockUpType())
                    || item.getWarehouseType() == 4 || !same(item.getTargetTotalQuantity(), result.getAfterTotalQuantity())
                    || !same(before.get(result.getLineKey()), result.getBeforeTotalQuantity())) {
                throw inconsistent(result.getLineKey(), "承诺桶集合或绝对目标不符");
            }
            BigDecimal release = BigDecimal.ZERO;
            for (SalesCommitmentReleaseSourceDto source : item.getReleaseSources()) {
                if (byReceipt.putIfAbsent(source.getInboundReceiptDetailId(), item) != null) {
                    throw inconsistent(source.getInboundReceiptDetailId(), "冻结实收重复");
                }
                expectedByReceipt.put(source.getInboundReceiptDetailId(), source.getReleaseQuantity());
                release = release.add(source.getReleaseQuantity());
            }
            BigDecimal expectedRelease = Objects.equals(item.getStockUpType(), 0)
                    ? result.getBeforeTotalQuantity().subtract(result.getAfterTotalQuantity()) : release;
            if (!same(expectedRelease, result.getReleasedQuantity())) {
                throw inconsistent(result.getLineKey(), "桶释放量与指定实收不符");
            }
        }
        if (!actual.equals(expected.keySet())) {
            throw inconsistent(operationId, "承诺桶响应漏行");
        }
        validateOwnership(context, response.getOwnershipChanges(), byReceipt, expectedByReceipt);
    }

    /**
     * 同一入库实收明细可对应多条成本记录；每个库存变更键只能出现一次，合计释放数量须与请求一致。
     */
    private void validateOwnership(SaleChangeQuantitySagaContext context, List<InventoryOwnershipChangeRespDto> changes,
                                   Map<Long, SalesInventoryCommitmentAdjustItemDto> byReceipt,
                                   Map<Long, BigDecimal> expectedByReceipt) {
        Map<Long, BigDecimal> actual = new HashMap<>();
        Set<String> keys = new HashSet<>();
        for (InventoryOwnershipChangeRespDto change : changes) {
            SalesInventoryCommitmentAdjustItemDto item = byReceipt.get(change.getInboundReceiptDetailId());
            if (item == null || change.getChangeKey() == null || !keys.add(change.getChangeKey())
                    || change.getQuantity() == null || change.getQuantity().signum() <= 0
                    || !Objects.equals(item.getWarehouseType(), change.getWarehouseType()) || change.getWarehouseType() == 4
                    || !Objects.equals(item.getPdId(), change.getPdId()) || !Objects.equals(item.getSkuPdId(), change.getSkuPdId())
                    || !Objects.equals(item.getStockUpType(), change.getStockUpType())
                    || !Objects.equals(context.execution().sale().getReservationBillId(), change.getSourceOwnerBillId())
                    || !Objects.equals(context.execution().sale().getReservationBillType(), change.getSourceOwnerBillType())
                    || !Objects.equals(item.getReservationBillProduct().getReservationBillPdId(), change.getSourceOwnerBillLineId())) {
                throw inconsistent(change.getInboundReceiptDetailId(), "归属变化的实收、销售或普通品级不符");
            }
            actual.merge(change.getInboundReceiptDetailId(), change.getQuantity(), BigDecimal::add);
        }
        expectedByReceipt.forEach((id, expected) -> {
            if (!same(expected, actual.get(id))) {
                throw inconsistent(id, "实际归属释放未逐实收足额返回");
            }
        });
    }

    private boolean same(BigDecimal expected, BigDecimal actual) {
        return expected != null && actual != null && expected.compareTo(actual) == 0;
    }

    private ServiceException inconsistent(Object id, String reason) {
        ServiceException exception = new ServiceException(CommonErrorCode.OPERATION_ERROR);
        exception.initCause(new IllegalStateException("销售变更处理异常，id=" + id + "，reason=" + reason));
        return exception;
    }
}
