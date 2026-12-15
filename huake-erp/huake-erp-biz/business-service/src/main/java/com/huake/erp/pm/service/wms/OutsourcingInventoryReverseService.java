package com.huake.erp.pm.service.wms;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.pm.entity.PmOutsourcingIssueMaterial;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.service.PmOutsourcingIssueMaterialService;
import com.huake.erp.pm.service.PmOutsourcingPackingMaterialService;
import com.huake.erp.pm.vo.resp.PmOutsourcingPackingMaterialDetailRespVo;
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
import com.huake.erp.wms.api.dto.AllocationCancelItemDto;
import com.huake.erp.wms.api.dto.AllocationCancelReqDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.InventoryRelationBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryRelationRespDto;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.PickCancelItemDto;
import com.huake.erp.wms.api.dto.PickCancelReqDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.dto.ReservationReleaseItemDto;
import com.huake.erp.wms.api.dto.ReservationReleaseReqDto;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 委外库存动作的逆向 Saga 登记服务。
 *
 * <p>冲销出库（动作 10）、撤销拣货（动作 8）、取消分配（动作 6）和释放占用（动作 1）
 * 的请求报文在作废/关闭本地事务内按 WMS 当前事实组装并冻结，提交后由 Saga 底座按
 * 原 operationId 派发；本类不再直接调用 WMS 写接口。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class OutsourcingInventoryReverseService {

    private static final int REASON_CODE = 1;
    private static final int INVENTORY_STOCK_UP_TYPE = 0;
    private static final String PACK_PICK_PREFIX = "ERP-OUT-PACK-PICK-";
    private static final String OUTBOUND_PREFIX = "ERP-OUT-OB-";
    private static final String REVERSE_PREFIX = "ERP-OUT-REV-";

    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor dispatchExecutor;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private PmOutsourcingPackingMaterialService packingMaterialService;
    @Resource
    private PmOutsourcingIssueMaterialService issueMaterialService;

    /**
     * 在出库单作废/关闭事务内登记冲销出库三步骤 Saga：动作 10 冲销 -> ERP 逆向成本结转 -> 收尾再检查。
     *
     * <p>冲销请求按 WMS 当前净出库事实组装并冻结；无可冲销事实时跳过登记。
     * 冲销是不可逆库存事实，失败只允许按原操作号重试或人工修复。</p>
     *
     * @param order 委外订单
     * @param outbound 委外出库单
     */
    public void registerReverseOutbound(PmOutsourcingOrder order, PmOutsourcingOutbound outbound) {
        if (isRevokeActive(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue(), outbound.getOutboundId())) {
            log.info("委外出库冲销已存在活动 Saga，幂等跳过登记，outboundId={}", outbound.getOutboundId());
            return;
        }
        List<ActualShipmentRespDto> actualShipments = actualShipments(order, outbound);
        List<ActualShipmentRespDto> shipments = actualShipments.stream()
                .filter(item -> Boolean.TRUE.equals(item.getFound()) && Objects.equals(item.getActionType(), 9))
                .filter(item -> positive(item.getQuantity()).signum() > 0).toList();
        if (shipments.isEmpty()) {
            return;
        }
        Map<String, BigDecimal> quantities = netOutboundQuantities(actualShipments);
        List<ActualShipmentRespDto> reversibleShipments = shipments.stream()
                .collect(Collectors.toMap(this::shipmentKey, Function.identity(), (left, right) -> left))
                .entrySet().stream().filter(entry -> positive(quantities.get(entry.getKey())).signum() > 0)
                .map(Map.Entry::getValue).toList();
        if (reversibleShipments.isEmpty()) {
            return;
        }
        ShipmentReverseReqDto data = new ShipmentReverseReqDto();
        data.setSourceBill(sourceBill(order));
        // 委外发料冲销出库的源头单据即委外订单，与来源业务单据同一身份，直接复用
        data.setOriginSourceBill(originSourceBill(sourceBill(order)));
        data.setExecutionBill(executionBill(outbound));
        data.setOriginalOutboundOperationId(OUTBOUND_PREFIX + outbound.getOutboundId());
        data.setReverseReasonCode(REASON_CODE);
        data.setReverseItems(reversibleShipments.stream()
                .map(shipment -> reverseItem(shipment, positive(quantities.get(shipmentKey(shipment)))))
                .toList());
        WarehouseOperationReqDto<ShipmentReverseReqDto> request = operation(
                operationId("OB", outbound.getOutboundId()), order.getOrgId(), outbound.getBillDate(), data);
        ReverseOutboundCostSagaContext costContext = buildReverseCostContext(order, outbound,
                BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue(), reversibleShipments, quantities);
        SagaStepCommand reverseStep = remoteStep(1, WmsActionTypeEnum.SHIPMENT_REVERSE, null, request);
        SagaStepCommand costStep = new SagaStepCommand();
        costStep.setStepNo(2);
        costStep.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        costStep.setDependsOnStepNo(1);
        costStep.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
        costStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        // 复用通用冲销成本结转处理器，业务来源单据类型由冻结上下文携带
        costStep.setHandlerKey(ReverseOutboundCostSettlementSagaHandler.HANDLER_KEY);
        costStep.setHandlerPayload(JSON.toJSONString(costContext));
        // 冲销出库落地后已拣量才恢复：收尾步骤重跑拣配撤拣/释放占用登记（幂等收敛，TX-173 时序洞）
        ReverseFollowUpContext followUpContext = new ReverseFollowUpContext();
        followUpContext.setOutsourcingOrderId(order.getOrderId());
        SagaStepCommand followUpStep = ReverseFollowUpSagaHandler.followUpStep(3, 2, followUpContext);
        SagaInstance saga = sagaService.register(reverseCommand(
                BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue(), outbound.getOutboundId(),
                outbound.getBillCode(), outbound.getOutboundId(), List.of(reverseStep, costStep, followUpStep)));
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("委外出库冲销 Saga 已登记，sagaId={}，outboundId={}，operationId={}",
                saga.getId(), outbound.getOutboundId(), request.getOperationId());
    }

    /**
     * 固化冲销成本上下文：按净出库事实组装期望行，重试不重新读取 WMS。
     */
    private ReverseOutboundCostSagaContext buildReverseCostContext(PmOutsourcingOrder order,
                                                                   PmOutsourcingOutbound outbound,
                                                                   Integer businessSourceType,
                                                                   List<ActualShipmentRespDto> shipments,
                                                                   Map<String, BigDecimal> quantities) {
        ReverseOutboundCostSagaContext context = new ReverseOutboundCostSagaContext();
        context.setBillId(outbound.getOutboundId());
        context.setBillCode(outbound.getBillCode());
        context.setTenantId(order.getTenantId());
        context.setOrgId(order.getOrgId());
        context.setBusinessSourceType(businessSourceType);
        List<ReverseOutboundCostLineContext> lines = new ArrayList<>();
        for (ActualShipmentRespDto shipment : shipments) {
            BigDecimal quantity = positive(quantities.get(shipmentKey(shipment)));
            if (quantity.signum() <= 0) {
                continue;
            }
            ReverseOutboundCostLineContext line = new ReverseOutboundCostLineContext();
            line.setLineKey(shipmentKey(shipment));
            line.setSourceLineId(shipment.getBusinessLineId());
            line.setExecutionLineId(shipment.getExecutionLineId());
            line.setPdId(shipment.getPdId());
            line.setSkuPdId(shipment.getSkuPdId());
            line.setReverseQuantity(quantity);
            lines.add(line);
        }
        context.setCostLines(lines);
        return context;
    }

    /**
     * 在拣配单作废/关闭事务内登记撤销拣货两步骤 Saga：动作 8 撤拣 -> 收尾再检查。
     *
     * <p>撤销数量按来源行已拣待发量与发料数量取小，无已拣事实时跳过登记。</p>
     *
     * @param order 委外订单
     * @param packing 委外拣配单
     */
    public void registerCancelPackingPick(PmOutsourcingOrder order, PmOutsourcingPackingBase packing) {
        if (isRevokeActive(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue(), packing.getOrderId())) {
            log.info("委外拣配撤销已存在活动 Saga，幂等跳过登记，packingId={}", packing.getOrderId());
            return;
        }
        Map<String, BigDecimal> pickedBySourceLine = aggregateBySourceLine(relations(order)).stream()
                .collect(Collectors.toMap(item -> String.valueOf(item.getSourceLineId()),
                        item -> positive(item.getPickedPendingQty()), BigDecimal::add));
        // 键按 SKU 快照 ID 对齐：发料物料行的 pdId/skuPdId 是快照展示字段不落库（list 直查实体恒 null），
        // 按其组键与拣配明细（SQL 快照 join 解析出的真实 pd/sku）永不相等，撤拣登记被静默跳过（TX-173）
        Map<String, PmOutsourcingPackingMaterialDetailRespVo> packingBySku = packingMaterialService
                .getPackingMaterialsDetailList(List.of(packing.getOrderId())).stream()
                .collect(Collectors.toMap(item -> String.valueOf(item.getSkuSnapshotId()),
                        Function.identity(), (left, right) -> {
                            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_DUPLICATED,
                                    packing.getBillCode(), left.getSkuSnapshotId());
                        }));
        List<PmOutsourcingIssueMaterial> issueMaterials = issueMaterialService.list(
                new LambdaQueryWrapper<PmOutsourcingIssueMaterial>()
                        .eq(PmOutsourcingIssueMaterial::getIssueId, packing.getSourceOrderId()));
        List<PickCancelItemDto> items = issueMaterials.stream()
                .filter(item -> positive(item.getIssueMaterialQuantity()).signum() > 0)
                .map(item -> {
                    PmOutsourcingPackingMaterialDetailRespVo packingMaterial =
                            packingBySku.get(String.valueOf(item.getSkuSnapshotId()));
                    BigDecimal picked = pickedBySourceLine.getOrDefault(
                            String.valueOf(item.getOutsourcingMaterialId()), BigDecimal.ZERO);
                    if (packingMaterial == null || packingMaterial.getMaterialId() == null || picked.signum() <= 0) {
                        return null;
                    }
                    PickCancelItemDto result = new PickCancelItemDto();
                    result.setReservationBillProduct(reservationProduct(item.getOutsourcingMaterialId()));
                    result.setExecutionBillProduct(executionProduct(packingMaterial.getMaterialId(),
                            item.getOutsourcingMaterialId()));
                    result.setPdId(packingMaterial.getPdId());
                    result.setSkuPdId(packingMaterial.getSkuPdId());
                    result.setStockUpType(INVENTORY_STOCK_UP_TYPE);
                    result.setCancelQuantity(positive(item.getIssueMaterialQuantity()).min(picked));
                    return result;
                }).filter(Objects::nonNull).toList();
        if (items.isEmpty()) {
            return;
        }
        PickCancelReqDto data = new PickCancelReqDto();
        data.setReservationBill(reservationBill(order));
        data.setExecutionBill(executionBill(packing));
        data.setOriginalPickOperationId(PACK_PICK_PREFIX + packing.getOrderId());
        data.setCancelReasonCode(REASON_CODE);
        data.setCancelItems(items);
        WarehouseOperationReqDto<PickCancelReqDto> request = operation(
                roundOperationId("PICK", packing.getOrderId()), order.getOrgId(), packing.getBillDate(), data);
        SagaStepCommand pickCancelStep = remoteStep(1, WmsActionTypeEnum.PICK_CANCEL, null, request);
        // 撤拣落地后委外订单的分配量才恢复：收尾步骤重跑释放占用登记（幂等收敛，TX-173 时序洞）
        ReverseFollowUpContext followUpContext = new ReverseFollowUpContext();
        followUpContext.setOutsourcingOrderId(order.getOrderId());
        SagaStepCommand followUpStep = ReverseFollowUpSagaHandler.followUpStep(2, 1, followUpContext);
        SagaInstance saga = sagaService.register(reverseCommand(
                BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue(), packing.getOrderId(),
                packing.getBillCode(), packing.getOutsourceOrderId(), List.of(pickCancelStep, followUpStep)));
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("委外拣配撤销单步骤 Saga 已登记，sagaId={}，packingId={}，operationId={}",
                saga.getId(), packing.getOrderId(), request.getOperationId());
    }

    /**
     * 在委外订单作废事务内登记取消分配与释放占用两步骤 Saga：动作 6 -> 动作 1。
     *
     * <p>先按来源行取消未拣货的已分配量，成功后再释放仍未分配的占用量；
     * 两步均为不可逆库存事实，失败只允许按原操作号重试或人工修复。</p>
     *
     * @param order 委外订单
     * @return true 表示已登记或无剩余量；false 表示已有活动逆向，收尾调用方必须延后再检查
     */
    public boolean registerCancelAllocationAndRelease(PmOutsourcingOrder order) {
        // 1. 保留活动逆向互斥，由收尾调用方决定是否需要延后再检查。
        if (isRevokeActive(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), order.getOrderId())) {
            log.info("委外订单逆向已存在活动 Saga，幂等跳过登记，orderId={}", order.getOrderId());
            return false;
        }
        // 2. 按当前关系冻结取消分配和释放占用量，后续重试不改本轮报文。
        List<InventoryRelationRespDto> relationList = relations(order);
        List<AllocationCancelItemDto> cancelItems = aggregateBySourceLine(relationList).stream()
                .filter(item -> positive(item.getUnpickedQty()).signum() > 0)
                .map(this::cancelAllocationItem).toList();
        // 与生产订单侧同口径：取消分配退回的未拣货量计入释放量，只剩未分配占用量时仍登记释放步骤
        Map<Long, BigDecimal> returningByLine = new LinkedHashMap<>();
        for (AllocationCancelItemDto item : cancelItems) {
            returningByLine.merge(item.getReservationBillProduct().getReservationBillPdId(),
                    positive(item.getCancelQuantity()), BigDecimal::add);
        }
        Map<Long, InventoryRelationRespDto> byLine = relationList.stream()
                .collect(Collectors.toMap(InventoryRelationRespDto::getSourceLineId, Function.identity(),
                        (left, right) -> {
                            left.setUnallocatedQty(positive(left.getUnallocatedQty())
                                    .max(positive(right.getUnallocatedQty())));
                            return left;
                        }));
        byLine.forEach((lineId, relation) -> relation.setUnallocatedQty(
                positive(relation.getUnallocatedQty()).add(returningByLine.getOrDefault(lineId, BigDecimal.ZERO))));
        byLine.values().removeIf(relation -> positive(relation.getUnallocatedQty()).signum() <= 0);
        if (cancelItems.isEmpty() && byLine.isEmpty()) {
            return true;
        }
        List<SagaStepCommand> steps = new ArrayList<>();
        if (!cancelItems.isEmpty()) {
            AllocationCancelReqDto cancelData = new AllocationCancelReqDto();
            cancelData.setReservationBill(reservationBill(order));
            cancelData.setCancelReasonCode(REASON_CODE);
            cancelData.setCancelItems(cancelItems);
            WarehouseOperationReqDto<AllocationCancelReqDto> cancelRequest = operation(
                    roundOperationId("ALLOC", order.getOrderId()), order.getOrgId(), order.getBillDate(), cancelData);
            steps.add(remoteStep(1, WmsActionTypeEnum.ALLOCATION_CANCEL, null, cancelRequest));
        }
        if (!byLine.isEmpty()) {
            List<ReservationReleaseItemDto> items = byLine.values().stream().map(item -> {
                ReservationReleaseItemDto result = new ReservationReleaseItemDto();
                result.setReservationBillProduct(reservationProduct(item.getSourceLineId()));
                result.setPdId(item.getPdId());
                result.setSkuPdId(item.getSkuPdId());
                result.setWarehouseType(WarehouseTypeEnum.STANDARD.getValue());
                result.setStockUpType(INVENTORY_STOCK_UP_TYPE);
                result.setReleaseQuantity(item.getUnallocatedQty());
                return result;
            }).toList();
            ReservationReleaseReqDto releaseData = new ReservationReleaseReqDto();
            releaseData.setReservationBill(reservationBill(order));
            releaseData.setReleaseReasonCode(REASON_CODE);
            releaseData.setReleaseItems(items);
            WarehouseOperationReqDto<ReservationReleaseReqDto> releaseRequest = operation(
                    roundOperationId("RES", order.getOrderId()), order.getOrgId(), order.getBillDate(), releaseData);
            // 释放占用依赖取消分配先完成，取消分配未登记时释放作为首步执行
            steps.add(remoteStep(steps.size() + 1, WmsActionTypeEnum.RESERVATION_RELEASE,
                    steps.isEmpty() ? null : steps.size(), releaseRequest));
        }
        SagaInstance saga = sagaService.register(reverseCommand(
                BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), order.getOrderId(),
                order.getBillCode(), order.getOrderId(), steps));
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("委外订单取消分配/释放占用 Saga 已登记，sagaId={}，orderId={}，stepCount={}",
                saga.getId(), order.getOrderId(), steps.size());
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
     * 构造 REVOKE 事件登记命令；逆向上下文全部固化在步骤报文中。
     */
    private SagaRegisterCommand reverseCommand(Integer businessType, Long businessId, String businessCode,
                                               Long rootBusinessId, List<SagaStepCommand> steps) {
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.REVOKE.getEventType());
        command.setBusinessType(businessType);
        command.setBusinessId(businessId);
        command.setRootBusinessId(rootBusinessId);
        command.setBusinessCode(businessCode);
        command.setSteps(steps);
        return command;
    }

    /**
     * 按"单据 + REVOKE 事件"精确判断活动逆向 Saga，其它链路活动不误判幂等。
     */
    private boolean isRevokeActive(Integer businessType, Long businessId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        long count = sagaService.count(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, businessType)
                .eq(SagaInstance::getBusinessId, businessId)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.REVOKE.getEventType())
                .eq(SagaInstance::getOrgId, user.getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey));
        return count > 0;
    }

    private List<InventoryRelationRespDto> relations(PmOutsourcingOrder order) {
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
        return new ArrayList<>(result.values());
    }

    private List<ActualShipmentRespDto> actualShipments(PmOutsourcingOrder order,
                                                        PmOutsourcingOutbound outbound) {
        ActualShipmentQueryItemDto item = new ActualShipmentQueryItemDto();
        item.setRequestKey(String.valueOf(outbound.getOutboundId()));
        item.setSourceBill(sourceBill(order));
        item.setExecutionBill(executionBill(outbound));
        ActualShipmentBatchQueryReqDto request = new ActualShipmentBatchQueryReqDto();
        request.setOrgId(order.getOrgId());
        request.setItems(List.of(item));
        return wmsInvRemoteQueryService.actualShipmentBatchQuery(request);
    }

    private Map<String, BigDecimal> netOutboundQuantities(List<ActualShipmentRespDto> shipments) {
        Map<String, BigDecimal> result = new HashMap<>();
        for (ActualShipmentRespDto item : shipments) {
            if (!Boolean.TRUE.equals(item.getFound())) {
                continue;
            }
            BigDecimal quantity = positive(item.getQuantity());
            result.merge(shipmentKey(item), Objects.equals(item.getActionType(), 10)
                    ? quantity.negate() : quantity, BigDecimal::add);
        }
        return result;
    }

    private ShipmentReverseItemDto reverseItem(ActualShipmentRespDto shipment, BigDecimal quantity) {
        ShipmentReverseItemDto item = new ShipmentReverseItemDto();
        SourceBillProductInfoDto sourceProduct = new SourceBillProductInfoDto();
        sourceProduct.setSourceBillPdId(shipment.getBusinessLineId());
        sourceProduct.setLineKey(String.valueOf(shipment.getBusinessLineId()));
        item.setSourceBillProduct(sourceProduct);
        item.setExecutionBillProduct(executionProduct(shipment.getExecutionLineId(), shipment.getBusinessLineId()));
        item.setPdId(shipment.getPdId());
        item.setSkuPdId(shipment.getSkuPdId());
        item.setReverseQuantity(quantity);
        return item;
    }

    private AllocationCancelItemDto cancelAllocationItem(InventoryRelationRespDto relation) {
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

    private BusinessBillInfoDto sourceBill(PmOutsourcingOrder order) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        bill.setBusinessBillId(order.getOrderId());
        bill.setBusinessBillCode(order.getBillCode());
        bill.setBusinessBillCreatorId(order.getPreparedBy());
        return bill;
    }

    /**
     * 委外逆向链路的源头单据身份：源头即委外订单，与来源业务单据同一身份，直接复用。
     *
     * @param sourceBill 来源业务单据（委外订单身份）
     * @return 源头单据身份
     */
    private OriginSourceBillInfoDto originSourceBill(BusinessBillInfoDto sourceBill) {
        if (sourceBill == null) {
            return null;
        }
        OriginSourceBillInfoDto origin = new OriginSourceBillInfoDto();
        origin.setOriginSourceBillType(sourceBill.getBusinessBillType());
        origin.setOriginSourceBillId(sourceBill.getBusinessBillId());
        origin.setOriginSourceBillCode(sourceBill.getBusinessBillCode());
        origin.setOriginSourceBillCreatorId(sourceBill.getBusinessBillCreatorId());
        return origin;
    }

    private ReservationBillInfoDto reservationBill(PmOutsourcingOrder order) {
        ReservationBillInfoDto bill = new ReservationBillInfoDto();
        bill.setReservationBillType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        bill.setReservationBillId(order.getOrderId());
        bill.setReservationBillCode(order.getBillCode());
        bill.setReservationBillCreatorId(order.getPreparedBy());
        // 委外发料链路源头单据固定为委外订单自身，占用族流水显式携带，避免兜底继承到在途销售源头
        bill.setOriginSourceBill(originSourceBill(sourceBill(order)));
        return bill;
    }

    private ExecutionBillInfoDto executionBill(PmOutsourcingPackingBase packing) {
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue());
        bill.setExecutionBillId(packing.getOrderId());
        bill.setExecutionBillCode(packing.getBillCode());
        bill.setExecutionBillCreatorId(packing.getPreparedBy());
        return bill;
    }

    private ExecutionBillInfoDto executionBill(PmOutsourcingOutbound outbound) {
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue());
        bill.setExecutionBillId(outbound.getOutboundId());
        bill.setExecutionBillCode(outbound.getBillCode());
        bill.setExecutionBillCreatorId(outbound.getPreparedBy());
        return bill;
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

    private String operationId(String action, Long billId) {
        return REVERSE_PREFIX + action + "-" + billId;
    }

    /**
     * 多轮逆向操作号：同一单据的取消分配/释放占用/撤销拣货可能在作废直登与收尾再检查
     * 分多轮登记（量随冲销/撤拣分批回来），操作号必须按登记轮次唯一，否则第二轮与
     * 首轮成功记录同号不同摘要会被幂等校验拒绝（51003），退回的量永远释放不掉。
     */
    private String roundOperationId(String action, Long billId) {
        return operationId(action, billId) + "-" + System.currentTimeMillis();
    }

    private String shipmentKey(ActualShipmentRespDto item) {
        return item.getBusinessLineId() + ":" + item.getExecutionLineId() + ":" + item.getSkuPdId();
    }

    private String skuKey(Long pdId, Long skuPdId) {
        return pdId + ":" + skuPdId;
    }

    private BigDecimal positive(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.max(BigDecimal.ZERO);
    }
}
