package com.huake.erp.pm.service.wms;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.service.wms.common.SaleOriginSourceSupport;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.AllocationCancelItemDto;
import com.huake.erp.wms.api.dto.AllocationCancelReqDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.InventoryRelationBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryRelationRespDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.dto.ReservationReleaseItemDto;
import com.huake.erp.wms.api.dto.ReservationReleaseReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 生产订单剩余辅料预约的逆向 Saga 登记服务。
 *
 * <p>取消分配（动作 6）与释放占用（动作 1）的请求报文在作废/撤回本地事务内按 WMS
 * 当前预约关系组装并冻结，提交后由 Saga 底座按原 operationId 派发；本类不再直接
 * 调用 WMS 写接口。</p>
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Slf4j
@Service
public class ProductionInventoryReverseService {

    private static final int REASON_CODE = 1;
    private static final int STANDARD_WAREHOUSE_TYPE = WarehouseTypeEnum.STANDARD.getValue();
    private static final int INVENTORY_STOCK_UP_TYPE = 0;
    private static final String OPERATION_PREFIX = "ERP-PROD-ORDER-REV-";

    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor dispatchExecutor;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;

    /**
     * 在生产订单作废/撤回事务内登记取消分配与释放占用两步骤 Saga：动作 6 -> 动作 1。
     *
     * <p>先按来源行取消未拣货的已分配量，成功后再释放仍未分配的占用量；两步均为
     * 不可逆库存事实，失败只允许按原操作号重试或人工修复。无可逆向事实时跳过登记。</p>
     *
     * @param order 生产订单
     * @return true 表示已登记或无剩余量；false 表示已有活动逆向，收尾调用方必须延后再检查
     */
    public boolean registerCancelAllocationAndRelease(BizProductionOrderBase order) {
        // 1. 保留活动逆向互斥，由收尾调用方决定是否需要延后再检查。
        if (isRevokeActive(order.getId())) {
            log.info("生产订单逆向已存在活动 Saga，幂等跳过登记，orderId={}", order.getId());
            return false;
        }
        // 2. 按当前关系冻结取消分配和释放占用量，后续重试不改本轮报文。
        List<InventoryRelationRespDto> relationList = relations(order);
        List<AllocationCancelItemDto> cancelItems = aggregateBySourceLine(relationList).stream()
                .filter(item -> positive(item.getUnpickedQty()).signum() > 0)
                .map(this::cancelItem).toList();
        // 取消分配落地后未拣货量会退回未分配占用桶：释放量必须一并计入，否则已分配链路作废后占用残留
        Map<Long, BigDecimal> returningByLine = new LinkedHashMap<>();
        for (AllocationCancelItemDto item : cancelItems) {
            returningByLine.merge(item.getReservationBillProduct().getReservationBillPdId(),
                    positive(item.getCancelQuantity()), BigDecimal::add);
        }
        Map<Long, InventoryRelationRespDto> relationByLine = relationList.stream()
                .collect(Collectors.toMap(InventoryRelationRespDto::getSourceLineId,
                        Function.identity(), (left, right) -> {
                            left.setUnallocatedQty(positive(left.getUnallocatedQty())
                                    .max(positive(right.getUnallocatedQty())));
                            return left;
                        }));
        relationByLine.forEach((lineId, relation) -> relation.setUnallocatedQty(
                positive(relation.getUnallocatedQty()).add(returningByLine.getOrDefault(lineId, BigDecimal.ZERO))));
        relationByLine.values().removeIf(relation ->
                positive(relation.getUnallocatedQty()).signum() <= 0);
        if (cancelItems.isEmpty() && relationByLine.isEmpty()) {
            return true;
        }
        List<SagaStepCommand> steps = new ArrayList<>();
        if (!cancelItems.isEmpty()) {
            AllocationCancelReqDto data = new AllocationCancelReqDto();
            data.setReservationBill(reservationBill(order));
            data.setCancelReasonCode(REASON_CODE);
            data.setCancelItems(cancelItems);
            steps.add(remoteStep(1, WmsActionTypeEnum.ALLOCATION_CANCEL, null,
                    operation(roundOperationId("ALLOC", order.getId()), order.getOrgId(), order.getOrderTime(), data)));
        }
        if (!relationByLine.isEmpty()) {
            List<ReservationReleaseItemDto> items = relationByLine.values().stream()
                    .map(this::releaseItem).toList();
            ReservationReleaseReqDto data = new ReservationReleaseReqDto();
            data.setReservationBill(reservationBill(order));
            data.setReleaseReasonCode(REASON_CODE);
            data.setReleaseItems(items);
            // 释放占用依赖取消分配先完成，取消分配未登记时释放作为首步执行
            steps.add(remoteStep(steps.size() + 1, WmsActionTypeEnum.RESERVATION_RELEASE,
                    steps.isEmpty() ? null : steps.size(),
                    operation(roundOperationId("RES", order.getId()), order.getOrgId(), order.getOrderTime(), data)));
        }
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.REVOKE.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        command.setBusinessId(order.getId());
        command.setRootBusinessId(order.getId());
        command.setBusinessCode(order.getOrderCode());
        command.setSteps(steps);
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("生产订单取消分配/释放占用 Saga 已登记，sagaId={}，orderId={}，stepCount={}",
                saga.getId(), order.getId(), steps.size());
        return true;
    }

    /**
     * 构造远程逆向步骤公共字段。
     */
    private SagaStepCommand remoteStep(int stepNo, WmsActionTypeEnum action, Integer dependsOnStepNo,
                                       WarehouseOperationReqDto<?> request) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        // 逆向同样是不可逆库存事实，成功后禁止自动补偿，失败只按原操作号重试或转修复
        step.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        step.setCriticalFlag(1);
        step.setDependsOnStepNo(dependsOnStepNo);
        step.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.NO_COMPENSATION.getValue());
        step.setActionType(action.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 按"生产订单 + REVOKE 事件"精确判断活动逆向 Saga。
     */
    private boolean isRevokeActive(Long orderId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        long count = sagaService.count(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())
                .eq(SagaInstance::getBusinessId, orderId)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.REVOKE.getEventType())
                .eq(SagaInstance::getOrgId, user.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
        return count > 0;
    }

    private List<InventoryRelationRespDto> relations(BizProductionOrderBase order) {
        InventoryRelationBatchQueryReqDto request = new InventoryRelationBatchQueryReqDto();
        request.setOrgId(order.getOrgId());
        request.setSourceBills(List.of(sourceBill(order)));
        return wmsInvRemoteQueryService.relationBatchQuery(request);
    }

    private List<InventoryRelationRespDto> aggregateBySourceLine(List<InventoryRelationRespDto> relations) {
        Map<String, InventoryRelationRespDto> result = new LinkedHashMap<>();
        for (InventoryRelationRespDto relation : relations) {
            String key = relation.getSourceLineId() + ":" + relation.getSkuPdId();
            InventoryRelationRespDto current = result.get(key);
            if (current == null) {
                relation.setExecutionBill(null);
                relation.setExecutionLineId(null);
                result.put(key, relation);
                continue;
            }
            current.setUnpickedQty(positive(current.getUnpickedQty()).add(positive(relation.getUnpickedQty())));
        }
        return List.copyOf(result.values());
    }

    private AllocationCancelItemDto cancelItem(InventoryRelationRespDto relation) {
        AllocationCancelItemDto item = new AllocationCancelItemDto();
        item.setReservationBillProduct(reservationProduct(relation.getSourceLineId()));
        if (relation.getExecutionBill() != null && relation.getExecutionLineId() != null
                && relation.getExecutionLineId() != 0L) {
            item.setExecutionBillProduct(executionProduct(relation.getExecutionLineId(), relation.getSourceLineId()));
        }
        item.setPdId(relation.getPdId());
        item.setSkuPdId(relation.getSkuPdId());
        item.setStockUpType(INVENTORY_STOCK_UP_TYPE);
        item.setCancelQuantity(relation.getUnpickedQty());
        return item;
    }

    private ReservationReleaseItemDto releaseItem(InventoryRelationRespDto relation) {
        ReservationReleaseItemDto item = new ReservationReleaseItemDto();
        item.setReservationBillProduct(reservationProduct(relation.getSourceLineId()));
        item.setPdId(relation.getPdId());
        item.setSkuPdId(relation.getSkuPdId());
        item.setWarehouseType(STANDARD_WAREHOUSE_TYPE);
        item.setStockUpType(INVENTORY_STOCK_UP_TYPE);
        item.setReleaseQuantity(relation.getUnallocatedQty());
        return item;
    }

    private ReservationBillProductInfoDto reservationProduct(Long lineId) {
        ReservationBillProductInfoDto product = new ReservationBillProductInfoDto();
        product.setReservationBillPdId(lineId);
        product.setLineKey(String.valueOf(lineId));
        return product;
    }

    private ExecutionBillProductInfoDto executionProduct(Long executionLineId, Long sourceLineId) {
        ExecutionBillProductInfoDto product = new ExecutionBillProductInfoDto();
        product.setExecutionBillPdId(executionLineId);
        product.setLineKey(String.valueOf(sourceLineId));
        return product;
    }

    private BusinessBillInfoDto sourceBill(BizProductionOrderBase order) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        bill.setBusinessBillId(order.getId());
        bill.setBusinessBillCode(order.getOrderCode());
        bill.setBusinessBillCreatorId(order.getPreparedBy());
        return bill;
    }

    private ReservationBillInfoDto reservationBill(BizProductionOrderBase order) {
        ReservationBillInfoDto bill = new ReservationBillInfoDto();
        bill.setReservationBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        bill.setReservationBillId(order.getId());
        bill.setReservationBillCode(order.getOrderCode());
        bill.setReservationBillCreatorId(order.getPreparedBy());
        // 取消分配/释放流水的源头单据随占用单据身份统一透传，源头恒为生产订单自身
        bill.setOriginSourceBill(SaleOriginSourceSupport.selfOf(order));
        return bill;
    }

    private String operationId(String action, Long orderId) {
        return OPERATION_PREFIX + action + "-" + orderId;
    }

    /**
     * 多轮逆向操作号：同一订单的取消分配/释放占用可能在作废直登与收尾再检查分多轮登记
     * （量随冲销/撤拣分批回来），操作号必须按登记轮次唯一，否则第二轮与首轮成功记录
     * 同号不同摘要会被幂等校验拒绝（51003），退回的量永远释放不掉。
     */
    private String roundOperationId(String action, Long orderId) {
        return operationId(action, orderId) + "-" + System.currentTimeMillis();
    }

    private <T> WarehouseOperationReqDto<T> operation(String operationId, Long orgId, Date effectiveAt, T data) {
        WarehouseOperationReqDto<T> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId);
        request.setOrgId(orgId);
        if (effectiveAt == null) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, operationId);
        }
        request.setEffectiveAt(LocalDateTime.ofInstant(effectiveAt.toInstant(), ZoneId.systemDefault()));
        request.setData(data);
        return request;
    }

    private BigDecimal positive(BigDecimal quantity) {
        return quantity == null ? BigDecimal.ZERO : quantity.max(BigDecimal.ZERO);
    }
}
