package com.huake.erp.pm.service.wms;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.service.wms.common.SaleOriginSourceSupport;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.pm.entity.PmProductionRequisition;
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
import com.huake.erp.wms.api.dto.ActualShipmentBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ActualShipmentQueryItemDto;
import com.huake.erp.wms.api.dto.ActualShipmentRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.PickCancelItemDto;
import com.huake.erp.wms.api.dto.PickCancelReqDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.dto.ShipmentReverseItemDto;
import com.huake.erp.wms.api.dto.ShipmentReverseReqDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 生产领料单拣货并出库的逆向 Saga 登记服务。
 *
 * <p>冲销出库（动作 10）、ERP 逆向成本结转和撤销拣货（动作 8）的请求报文在领料单
 * 作废/关闭本地事务内按 WMS 当前净出库事实组装并冻结，提交后由 Saga 底座按原
 * operationId 派发；本类不再直接调用 WMS 写接口。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class ProductionRequisitionReverseService {

    private static final int REASON_CODE = 1;
    private static final int INVENTORY_STOCK_UP_TYPE = 0;
    private static final String REVERSE_PREFIX = "ERP-PROD-REQ-REV-";

    @Resource
    private BizProductionOrderBaseMapper productionOrderBaseMapper;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor dispatchExecutor;

    /**
     * 在领料单作废/关闭事务内登记逆向 Saga：冲销出库 -> ERP 逆向成本结转 -> 撤销拣货 -> 收尾再检查。
     *
     * <p>冲销与撤销按 WMS 当前净出库事实组装并冻结；无可逆向事实时跳过登记。
     * 各步均为不可逆库存事实，失败只允许按原操作号重试或人工修复。</p>
     *
     * @param requisition 生产领料单
     */
    public void registerReverse(PmProductionRequisition requisition) {
        if (isRevokeActive(requisition.getRequisitionId())) {
            log.info("生产领料逆向已存在活动 Saga，幂等跳过登记，requisitionId={}",
                    requisition.getRequisitionId());
            return;
        }
        BizProductionOrderBase productionOrder = productionOrderBaseMapper.selectById(
                requisition.getSourceOrderId());
        if (productionOrder == null) {
            throw invalidData(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, requisition.getSourceOrderId());
        }
        if (!Objects.equals(productionOrder.getOrgId(), requisition.getOrgId())) {
            throw invalidData(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN,
                    requisition.getBillCode(), productionOrder.getOrderCode());
        }
        ReverseContext context = loadContext(requisition);
        if (context.lines().isEmpty()) {
            return;
        }
        List<SagaStepCommand> steps = new ArrayList<>();
        List<ShipmentReverseItemDto> reverseItems = context.lines().stream()
                .filter(item -> item.netOutboundQuantity().signum() > 0)
                .map(item -> reverseItem(item.representative(), item.netOutboundQuantity())).toList();
        if (!reverseItems.isEmpty()) {
            ShipmentReverseReqDto reverseData = new ShipmentReverseReqDto();
            reverseData.setSourceBill(sourceBill(productionOrder));
            // 出库流水的业务单据为生产领料单，按领料单身份定位原出库并落冲销流水
            reverseData.setMovementBusinessBill(requisitionBill(requisition));
            // 生产领料链路源头单据固定为生产订单自身，不上溯关联销售订单
            reverseData.setOriginSourceBill(SaleOriginSourceSupport.selfOf(productionOrder));
            reverseData.setExecutionBill(executionBill(requisition));
            reverseData.setOriginalOutboundOperationId(context.originalOperationId());
            reverseData.setReverseReasonCode(REASON_CODE);
            reverseData.setReverseItems(reverseItems);
            steps.add(remoteStep(steps.size() + 1, WmsActionTypeEnum.SHIPMENT_REVERSE, null,
                    operation(operationId("OB", requisition.getRequisitionId()),
                            requisition.getOrgId(), requisition.getBillDate(), reverseData)));
            // 复用通用冲销成本结转处理器，业务来源单据类型由冻结上下文携带
            steps.add(costStep(steps.size() + 1, steps.size(), buildCostContext(
                    requisition, context)));
        }
        List<PickCancelItemDto> cancelItems = context.lines().stream()
                .filter(item -> item.originalQuantity().signum() > 0)
                .map(item -> cancelPickItem(item.representative(), item.originalQuantity())).toList();
        if (!cancelItems.isEmpty()) {
            PickCancelReqDto cancelData = new PickCancelReqDto();
            cancelData.setReservationBill(reservationBill(productionOrder));
            // 撤销拣货流水的业务单据同样展示生产领料单
            cancelData.setMovementBusinessBill(requisitionBill(requisition));
            cancelData.setExecutionBill(executionBill(requisition));
            // 分配加载锚点与正向领料拣货一致取生产订单：动作24自动分配未绑定领料单，
            // 缺省会按 executionBill(领料单)圈定分配而落空，WMS 以 51009 拒绝（TX-167 同族）
            cancelData.setAllocationExecutionBill(allocationExecutionBill(productionOrder));
            cancelData.setOriginalPickOperationId(context.originalOperationId());
            cancelData.setCancelReasonCode(REASON_CODE);
            cancelData.setCancelItems(cancelItems);
            // 冲销出库先完成再撤销拣货；未发生冲销时撤销拣货作为首步执行
            steps.add(remoteStep(steps.size() + 1, WmsActionTypeEnum.PICK_CANCEL,
                    steps.isEmpty() ? null : steps.size(),
                    operation(operationId("PICK", requisition.getRequisitionId()),
                            requisition.getOrgId(), requisition.getBillDate(), cancelData)));
        }
        if (steps.isEmpty()) {
            return;
        }
        // 撤拣落地后生产订单的分配量才恢复：收尾步骤重跑其取消分配/释放占用登记（幂等收敛，TX-173 时序洞）
        ReverseFollowUpContext followUpContext = new ReverseFollowUpContext();
        followUpContext.setProductionOrderId(productionOrder.getId());
        steps.add(ReverseFollowUpSagaHandler.followUpStep(steps.size() + 1, steps.size(), followUpContext));
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.REVOKE.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue());
        command.setBusinessId(requisition.getRequisitionId());
        command.setRootBusinessId(requisition.getRequisitionId());
        command.setBusinessCode(requisition.getBillCode());
        command.setSteps(steps);
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("生产领料逆向 Saga 已登记，sagaId={}，requisitionId={}，stepCount={}",
                saga.getId(), requisition.getRequisitionId(), steps.size());
    }

    /**
     * 按 WMS 当前事实加载逆向上下文：代表行、原始拣货量与净出库量。
     */
    private ReverseContext loadContext(PmProductionRequisition requisition) {
        ActualShipmentQueryItemDto item = new ActualShipmentQueryItemDto();
        item.setRequestKey(String.valueOf(requisition.getRequisitionId()));
        // 反查锚定按领料单自身：领料出库流水的业务单据列是领料单（见下方 movementBusinessBill 同口径），
        // 传生产订单会被 WMS 按 businessBill 判不匹配而查空，作废侧静默跳过冲销登记（TX-173）
        item.setSourceBill(requisitionBill(requisition));
        item.setExecutionBill(executionBill(requisition));
        ActualShipmentBatchQueryReqDto request = new ActualShipmentBatchQueryReqDto();
        request.setOrgId(requisition.getOrgId());
        request.setItems(List.of(item));
        List<ActualShipmentRespDto> shipments = wmsInvRemoteQueryService.actualShipmentBatchQuery(request);

        Map<String, ActualShipmentRespDto> representatives = new LinkedHashMap<>();
        Map<String, BigDecimal> originalQuantities = new HashMap<>();
        Map<String, BigDecimal> netQuantities = new HashMap<>();
        Set<String> originalOperationIds = new HashSet<>();
        for (ActualShipmentRespDto shipment : shipments) {
            if (!Boolean.TRUE.equals(shipment.getFound()) || shipment.getQuantity() == null) {
                continue;
            }
            String key = lineKey(shipment);
            if (Objects.equals(shipment.getActionType(), 9)) {
                representatives.putIfAbsent(key, shipment);
                originalQuantities.merge(key, shipment.getQuantity(), BigDecimal::add);
                originalOperationIds.add(shipment.getOperationId());
                netQuantities.merge(key, shipment.getQuantity(), BigDecimal::add);
            } else if (Objects.equals(shipment.getActionType(), 10)) {
                netQuantities.merge(key, shipment.getQuantity().negate(), BigDecimal::add);
            }
        }
        if (representatives.isEmpty()) {
            return new ReverseContext(null, List.of(), Map.of());
        }
        if (originalOperationIds.size() != 1) {
            // 原出库操作号多于 1 个时无法锚定唯一冲销目标，流程定义不完整
            throw invalidData(WmsErrorCode.WMS_SAGA_DEFINITION_INVALID);
        }
        List<ReverseLine> lines = representatives.entrySet().stream()
                .map(entry -> new ReverseLine(entry.getValue(), originalQuantities.get(entry.getKey()),
                        positive(netQuantities.get(entry.getKey())))).toList();
        return new ReverseContext(originalOperationIds.iterator().next(), lines, netQuantities);
    }

    /**
     * 固化冲销成本上下文：按净出库事实组装期望行，重试不重新读取 WMS。
     */
    private ReverseOutboundCostSagaContext buildCostContext(PmProductionRequisition requisition,
                                                            ReverseContext context) {
        ReverseOutboundCostSagaContext costContext = new ReverseOutboundCostSagaContext();
        costContext.setBillId(requisition.getRequisitionId());
        costContext.setBillCode(requisition.getBillCode());
        costContext.setTenantId(requisition.getTenantId());
        costContext.setOrgId(requisition.getOrgId());
        costContext.setBusinessSourceType(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue());
        List<ReverseOutboundCostLineContext> lines = new ArrayList<>();
        for (ReverseLine line : context.lines()) {
            if (line.netOutboundQuantity().signum() <= 0) {
                continue;
            }
            ActualShipmentRespDto shipment = line.representative();
            ReverseOutboundCostLineContext costLine = new ReverseOutboundCostLineContext();
            costLine.setLineKey(lineKey(shipment));
            costLine.setSourceLineId(shipment.getBusinessLineId());
            costLine.setExecutionLineId(shipment.getExecutionLineId());
            costLine.setPdId(shipment.getPdId());
            costLine.setSkuPdId(shipment.getSkuPdId());
            costLine.setReverseQuantity(line.netOutboundQuantity());
            lines.add(costLine);
        }
        costContext.setCostLines(lines);
        return costContext;
    }

    /**
     * 构造冲销成本结转本地步骤。
     */
    private SagaStepCommand costStep(int stepNo, int dependsOnStepNo,
                                     ReverseOutboundCostSagaContext costContext) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        step.setDependsOnStepNo(dependsOnStepNo);
        step.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(ReverseOutboundCostSettlementSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(JSON.toJSONString(costContext));
        return step;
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
     * 按"领料单 + REVOKE 事件"精确判断活动逆向 Saga。
     */
    private boolean isRevokeActive(Long requisitionId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        long count = sagaService.count(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue())
                .eq(SagaInstance::getBusinessId, requisitionId)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.REVOKE.getEventType())
                .eq(SagaInstance::getOrgId, user.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
        return count > 0;
    }

    private ShipmentReverseItemDto reverseItem(ActualShipmentRespDto shipment, BigDecimal quantity) {
        ShipmentReverseItemDto item = new ShipmentReverseItemDto();
        item.setSourceBillProduct(sourceProduct(shipment));
        item.setExecutionBillProduct(executionProduct(shipment));
        item.setPdId(shipment.getPdId());
        item.setSkuPdId(shipment.getSkuPdId());
        item.setReverseQuantity(quantity);
        return item;
    }

    private PickCancelItemDto cancelPickItem(ActualShipmentRespDto shipment, BigDecimal quantity) {
        PickCancelItemDto item = new PickCancelItemDto();
        ReservationBillProductInfoDto sourceProduct = new ReservationBillProductInfoDto();
        sourceProduct.setReservationBillPdId(shipment.getBusinessLineId());
        sourceProduct.setLineKey(String.valueOf(shipment.getExecutionLineId()));
        item.setReservationBillProduct(sourceProduct);
        item.setExecutionBillProduct(executionProduct(shipment));
        item.setPdId(shipment.getPdId());
        item.setSkuPdId(shipment.getSkuPdId());
        item.setStockUpType(INVENTORY_STOCK_UP_TYPE);
        item.setCancelQuantity(quantity);
        return item;
    }

    private SourceBillProductInfoDto sourceProduct(ActualShipmentRespDto shipment) {
        SourceBillProductInfoDto product = new SourceBillProductInfoDto();
        product.setSourceBillPdId(shipment.getBusinessLineId());
        product.setLineKey(String.valueOf(shipment.getExecutionLineId()));
        return product;
    }

    private ExecutionBillProductInfoDto executionProduct(ActualShipmentRespDto shipment) {
        ExecutionBillProductInfoDto product = new ExecutionBillProductInfoDto();
        product.setExecutionBillPdId(shipment.getExecutionLineId());
        product.setLineKey(String.valueOf(shipment.getExecutionLineId()));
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
        // 撤销拣货流水的源头单据随占用单据身份统一透传，源头恒为生产订单自身
        bill.setOriginSourceBill(SaleOriginSourceSupport.selfOf(order));
        return bill;
    }

    /**
     * 生产领料单自身的业务单据身份，作为冲销出库流水的业务单据定位与展示。
     *
     * @param requisition 领料单
     * @return 业务单据身份（生产领料单）
     */
    private BusinessBillInfoDto requisitionBill(PmProductionRequisition requisition) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue());
        bill.setBusinessBillId(requisition.getRequisitionId());
        bill.setBusinessBillCode(requisition.getBillCode());
        bill.setBusinessBillCreatorId(requisition.getPreparedBy());
        return bill;
    }

    private ExecutionBillInfoDto executionBill(PmProductionRequisition requisition) {
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue());
        bill.setExecutionBillId(requisition.getRequisitionId());
        bill.setExecutionBillCode(requisition.getBillCode());
        bill.setExecutionBillCreatorId(requisition.getPreparedBy());
        return bill;
    }

    /**
     * 分配落库锚点单据身份（生产订单），与正向领料拣货的分配加载锚一致。
     *
     * @param order 生产订单
     * @return 分配锚点单据身份（生产订单）
     */
    private ExecutionBillInfoDto allocationExecutionBill(BizProductionOrderBase order) {
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        bill.setExecutionBillId(order.getId());
        bill.setExecutionBillCode(order.getOrderCode());
        bill.setExecutionBillCreatorId(order.getPreparedBy());
        return bill;
    }

    private <T> WarehouseOperationReqDto<T> operation(String operationId, Long orgId, Date effectiveAt, T data) {
        WarehouseOperationReqDto<T> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId);
        request.setOrgId(orgId);
        request.setEffectiveAt(requireEventTime(operationId, effectiveAt));
        request.setData(data);
        return request;
    }

    private LocalDateTime requireEventTime(String operationId, Date value) {
        if (value == null) {
            throw invalidData(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, operationId);
        }
        return LocalDateTime.ofInstant(value.toInstant(), ZoneId.systemDefault());
    }

    private String operationId(String action, Long requisitionId) {
        return REVERSE_PREFIX + action + "-" + requisitionId;
    }

    private String lineKey(ActualShipmentRespDto item) {
        return item.getBusinessLineId() + ":" + item.getExecutionLineId() + ":" + item.getSkuPdId();
    }

    private BigDecimal positive(BigDecimal quantity) {
        return quantity == null ? BigDecimal.ZERO : quantity.max(BigDecimal.ZERO);
    }

    /**
     * 构建携带场景化错误码与定位参数的业务异常。
     *
     * @param code 场景化错误码
     * @param args 错误文案占位符参数
     * @return 业务异常
     */
    private ServiceException invalidData(ErrorCodeModel code, Object... args) {
        return new ServiceException(code, args);
    }

    private record ReverseContext(String originalOperationId,
                                  List<ReverseLine> lines,
                                  Map<String, BigDecimal> netQuantities) {
    }

    private record ReverseLine(ActualShipmentRespDto representative,
                               BigDecimal originalQuantity,
                               BigDecimal netOutboundQuantity) {
    }
}
