package com.huake.erp.pm.service.wms;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.service.wms.common.MaterialMovementOriginService;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.pm.dao.PmOutsourcingOutboundMapper;
import com.huake.erp.pm.dao.PmOutsourcingPackingBaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingIssueMaterial;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import com.huake.erp.pm.entity.PmOutsourcingOutboundMaterial;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.service.PmOutsourcingIssueMaterialService;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.pm.service.PmOutsourcingOutboundMaterialService;
import com.huake.erp.pm.service.PmOutsourcingPackingMaterialService;
import com.huake.erp.pm.vo.resp.PmOutsourcingIssueMaterialRespVo;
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
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.CostContextDto;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.ShipmentConfirmItemDto;
import com.huake.erp.wms.api.dto.ShipmentConfirmItemRespDto;
import com.huake.erp.wms.api.dto.ShipmentConfirmReqDto;
import com.huake.erp.wms.api.dto.ShipmentConfirmRespDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.wms.service.inv.WmsCostResultSyncService;
import com.huake.erp.wms.service.inv.WmsInventoryCostOrchestrationService;
import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostEventCommand;
import com.huake.erp.wms.service.inv.model.CostEventType;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import com.huake.erp.wms.service.inv.model.CostLineResult;
import com.huake.erp.wms.service.inv.model.CostSettlementResult;
import com.huake.erp.wms.service.wms.WmsEntryRemoteService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 委外出库单确认出库的 WMS 远程服务。
 *
 * @author 杨海生
 * @since 2026-08-12
 */
@Service
@Slf4j
public class OutsourcingOutboundWmsService {
    @Resource
    private MaterialMovementOriginService materialMovementOriginService;

    private static final String OPERATION_PREFIX = "ERP-OUT-OB-";
    private static final String COST_SYNC_OPERATION_SUFFIX = "-COST-SYNC";
    private static final int INVENTORY_STOCK_UP_TYPE = 0;
    private static final Set<Integer> SUCCESS_STATUSES = Set.of(0, 1);

    @Resource
    private PmOutsourcingPackingBaseMapper packingBaseMapper;
    @Resource
    private PmOutsourcingOutboundMapper outboundMapper;
    @Resource
    private PmOutsourcingOrderService outsourcingOrderService;
    @Resource
    private PmOutsourcingIssueMaterialService outsourcingIssueMaterialService;
    @Resource
    private PmOutsourcingPackingMaterialService packingMaterialService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private WmsInventoryCostOrchestrationService costOrchestrationService;
    @Resource
    private WmsCostResultSyncService costResultSyncService;
    @Resource
    private PmOutsourcingOutboundMaterialService outboundMaterialService;
    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor dispatchExecutor;

    /**
     * 在委外出库审核事务内登记四步骤 Saga：动作 9 出库、ERP 成本结转、动作 21 成本同步和 ERP 完成。
     *
     * <p>委外发料的库存动作与成本结转必须拆开：动作 9 是关键不可逆库存事实，成功后禁止自动补偿；
     * 动作 21 操作号登记时固定，报文由成本结转步骤固化，不得在本地完成处理器内直调 WMS。</p>
     *
     * @param outbound 委外出库单实体
     * @param outboundMaterials 委外出库物料行
     * @param operatorId 审核操作人 ID
     */
    public void registerConfirmShipment(PmOutsourcingOutbound outbound,
                                        List<PmOutsourcingOutboundMaterial> outboundMaterials,
                                        Long operatorId) {
        // 单据日期为日期粒度时补齐时分秒并回写，库存生效时间不再落在零点
        stampOutboundEffectiveTime(outbound);
        WarehouseOperationReqDto<ShipmentConfirmReqDto> request = buildRequest(outbound, outboundMaterials);
        OutsourcingOutboundSagaContext context = buildSagaContext(outbound, outboundMaterials, operatorId);
        String contextJson = JSON.toJSONString(context);
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.SHIP.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue());
        command.setBusinessId(outbound.getOutboundId());
        command.setRootBusinessId(outbound.getOutboundId());
        command.setBusinessCode(outbound.getBillCode());
        command.setOldStateJson(contextJson);
        command.setSteps(List.of(outboundStep(request), costSettlementStep(contextJson),
                costSyncStep(request), finishStep(contextJson)));
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("委外发料四步骤 Saga 已登记，sagaId={}，outboundId={}，operationId={}",
                saga.getId(), outbound.getOutboundId(), request.getOperationId());
    }

    /**
     * 构造关键的 WMS 确认出库步骤（动作 9）。
     */
    private SagaStepCommand outboundStep(WarehouseOperationReqDto<ShipmentConfirmReqDto> request) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(1);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        // 动作 9 成功即形成不可逆库存事实，失败只允许按原操作号重试或人工收尾
        step.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        step.setCriticalFlag(1);
        step.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.NO_COMPENSATION.getValue());
        // 动作 9 被 WMS 明确拒绝时按业务失败终态关闭并释放门禁键，发料单保持审核待出库可撤回重提
        step.setFailureHandlerKey(OutsourcingOutboundFailureSagaHandler.HANDLER_KEY);
        step.setActionType(WmsActionTypeEnum.OUTBOUND.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 构造 ERP 成本结转本地步骤。
     */
    private SagaStepCommand costSettlementStep(String contextJson) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(2);
        step.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        step.setDependsOnStepNo(1);
        step.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(OutsourcingOutboundCostSettlementSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(contextJson);
        return step;
    }

    /**
     * 构造 WMS 成本同步远程步骤（动作 21）；操作号登记时固定，请求正文由步骤 2 绑定。
     */
    private SagaStepCommand costSyncStep(WarehouseOperationReqDto<ShipmentConfirmReqDto> request) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(3);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        step.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        step.setDependsOnStepNo(2);
        step.setExecutorKey(WmsSagaRouteEnum.COST_SYNC.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setActionType(WmsActionTypeEnum.COST_SYNC.getActionType());
        step.setOperationId(request.getOperationId() + COST_SYNC_OPERATION_SUFFIX);
        return step;
    }

    /**
     * 构造 ERP 单据完成本地步骤。
     */
    private SagaStepCommand finishStep(String contextJson) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(4);
        step.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        step.setDependsOnStepNo(3);
        step.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(OutsourcingOutboundFinishSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(contextJson);
        return step;
    }

    /**
     * 动作 9 成功后的 ERP 成本结转：校验出库回执、结转双账成本、回写物料行成本并组装动作 21 请求。
     *
     * <p>由 Saga 本地步骤事务调用，输入全部来自已固化上下文、动作 9 冻结请求和成功回执；
     * 成本结转按操作号幂等，重试不会重复计算。委外发料没有单据侧业务金额：物料行
     * outbound_cost 由结转成功后回写，登记快照中恒为空，金额行按 0 传递，
     * 出库实际成本全部由 WMS 库存事实对应的成本层/成本池计算。</p>
     *
     * @param context 登记时固化的完成上下文
     * @param operationId 动作 9 的稳定操作号
     * @param request 已固化的动作 9 请求
     * @param response WMS 出库成功回执
     * @return 已固化的 WMS 动作 21 成本同步请求
     */
    public WarehouseOperationReqDto<CostResultSyncReqDto> settleCostForSync(
            OutsourcingOutboundSagaContext context, String operationId,
            WarehouseOperationReqDto<ShipmentConfirmReqDto> request,
            ShipmentConfirmRespDto response) {
        validateResponse(request, response);
        Map<Long, OutsourcingOutboundMaterialContext> materialMap = context.getMaterials().stream()
                .collect(Collectors.toMap(OutsourcingOutboundMaterialContext::getMaterialId, item -> item));
        CostEventCommand command = new CostEventCommand();
        command.setEventType(CostEventType.OUTBOUND);
        command.setOperationId(operationId);
        command.setCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        command.setTenantId(context.getTenantId());
        command.setOrgId(context.getOrgId());
        List<CostExpectedLine> expectedLines = new ArrayList<>();
        List<CostBusinessAmountLine> amountLines = new ArrayList<>();
        for (ShipmentConfirmItemDto item : request.getData().getShipmentItems()) {
            Long executionLineId = item.getExecutionBillProduct().getExecutionBillPdId();
            OutsourcingOutboundMaterialContext material = materialMap.get(executionLineId);
            if (material == null) {
                throw invalidData(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, executionLineId);
            }
            CostExpectedLine expected = new CostExpectedLine();
            expected.setLineKey(item.getSourceBillProduct().getLineKey());
            expected.setSourceLineId(item.getSourceBillProduct().getSourceBillPdId());
            expected.setExecutionLineId(executionLineId);
            expected.setPdId(item.getPdId());
            expected.setSkuPdId(item.getSkuPdId());
            expected.setWarehouseType(1);
            expected.setExpectedQuantity(item.getOutboundQuantity());
            expectedLines.add(expected);
            CostBusinessAmountLine amount = new CostBusinessAmountLine();
            amount.setLineKey(expected.getLineKey());
            // 委外发料出库成本是结转结果而非业务输入：登记时 outbound_cost 尚未回写必为空，
            // 无单据金额的出库按 0 参与结转，实际成本由库存成本层/成本池计算
            amount.setBusinessAmount(Objects.requireNonNullElse(material.getOutboundCost(), BigDecimal.ZERO));
            amountLines.add(amount);
        }
        command.setExpectedLines(expectedLines);
        command.setBusinessAmountLines(amountLines);
        CostSettlementResult result = costOrchestrationService.settleOutbound(command);
        updateOutboundMaterialCosts(context.getMaterials(), request, result);
        return costResultSyncService.buildRequest(command, result, executionBill(context));
    }

    /**
     * 固化委外发料 Saga 完成上下文，避免完成事务重新读取可变单据。
     */
    private OutsourcingOutboundSagaContext buildSagaContext(PmOutsourcingOutbound outbound,
                                                            List<PmOutsourcingOutboundMaterial> outboundMaterials,
                                                            Long operatorId) {
        OutsourcingOutboundSagaContext context = new OutsourcingOutboundSagaContext();
        context.setOutboundId(outbound.getOutboundId());
        context.setSourceOrderId(outbound.getSourceOrderId());
        context.setBillCode(outbound.getBillCode());
        context.setPreparedBy(outbound.getPreparedBy());
        context.setOrgId(outbound.getOrgId());
        context.setTenantId(outbound.getTenantId());
        context.setOperatorId(operatorId);
        context.setFlowStatus(outbound.getFlowStatus());
        context.setTargetFlowStatus(BizCommonCheckUtils.stableApprovalStatus(outbound.getInstanceId()));
        context.setBillStatus(outbound.getBillStatus());
        List<OutsourcingOutboundMaterialContext> materials = new ArrayList<>(outboundMaterials.size());
        for (PmOutsourcingOutboundMaterial material : outboundMaterials) {
            OutsourcingOutboundMaterialContext materialContext = new OutsourcingOutboundMaterialContext();
            materialContext.setMaterialId(material.getMaterialId());
            materialContext.setOutboundCost(material.getOutboundCost());
            materials.add(materialContext);
        }
        context.setMaterials(materials);
        return context;
    }

    /**
     * 按双账结转结果聚合回写委外出库物料行成本，定向批量 SQL 只更新成本相关列。
     */
    private void updateOutboundMaterialCosts(List<OutsourcingOutboundMaterialContext> materials,
                                             WarehouseOperationReqDto<ShipmentConfirmReqDto> request,
                                             CostSettlementResult result) {
        Map<String, Long> executionLineByCostLine = request.getData().getShipmentItems().stream()
                .collect(Collectors.toMap(item -> item.getSourceBillProduct().getLineKey(),
                        item -> item.getExecutionBillProduct().getExecutionBillPdId()));
        Map<Long, CostLineResult> totals = new HashMap<>();
        for (CostLineResult line : result.getLineCostResults()) {
            Long executionLineId = executionLineByCostLine.get(line.getLineKey());
            if (executionLineId == null) {
                throw invalidData(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, line.getLineKey());
            }
            CostLineResult total = totals.computeIfAbsent(executionLineId, ignored -> new CostLineResult());
            total.setQuantity(sum(line.getLineKey(), total.getQuantity(), line.getQuantity()));
            total.setFifoAmount(sum(line.getLineKey(), total.getFifoAmount(), line.getFifoAmount()));
            total.setMwamAmount(sum(line.getLineKey(), total.getMwamAmount(), line.getMwamAmount()));
            total.setSelectedAmount(sum(line.getLineKey(), total.getSelectedAmount(), line.getSelectedAmount()));
        }
        Map<Long, OutsourcingOutboundMaterialContext> materialMap = materials.stream()
                .collect(Collectors.toMap(OutsourcingOutboundMaterialContext::getMaterialId, item -> item));
        if (totals.size() != materialMap.size()) {
            throw invalidData(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH, materialMap.size(), totals.size());
        }
        List<PmOutsourcingOutboundMaterial> updates = new ArrayList<>(materials.size());
        totals.forEach((materialId, total) -> {
            OutsourcingOutboundMaterialContext material = materialMap.get(materialId);
            if (material == null || total.getQuantity() == null || total.getQuantity().signum() <= 0) {
                throw invalidData(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING,
                        request.getData().getExecutionBill().getExecutionBillCode());
            }
            PmOutsourcingOutboundMaterial update = new PmOutsourcingOutboundMaterial();
            update.setMaterialId(materialId);
            update.setCostFIFO(total.getFifoAmount());
            update.setCostMWAM(total.getMwamAmount());
            update.setUnitPriceFIFO(costUnitPrice(String.valueOf(materialId),
                    total.getFifoAmount(), total.getQuantity()));
            update.setUnitPriceMWAM(costUnitPrice(String.valueOf(materialId),
                    total.getMwamAmount(), total.getQuantity()));
            update.setOutboundCost(total.getSelectedAmount());
            update.setOutboundUnitPrice(costUnitPrice(String.valueOf(materialId),
                    total.getSelectedAmount(), total.getQuantity()));
            updates.add(update);
        });
        if (!outboundMaterialService.updateCostBatch(updates)) {
            throw invalidData(WmsErrorCode.WMS_BILL_DETAIL_SAVE_FAILED,
                    request.getData().getExecutionBill().getExecutionBillCode());
        }
    }

    /**
     * 累加成本结果行金额数量，结果行为空时按场景化错误码拒绝。
     */
    private BigDecimal sum(String lineKey, BigDecimal left, BigDecimal right) {
        if (right == null) {
            throw invalidData(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH, lineKey, left, right);
        }
        return Objects.requireNonNullElse(left, BigDecimal.ZERO).add(right);
    }

    /**
     * 按成本结果行计算结转单价，金额或数量非法时按场景化错误码拒绝。
     */
    private BigDecimal costUnitPrice(String lineKey, BigDecimal amount, BigDecimal quantity) {
        if (amount == null || quantity == null || quantity.signum() <= 0) {
            throw invalidData(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH, lineKey, amount, quantity);
        }
        return amount.divide(quantity, 7, RoundingMode.HALF_UP);
    }

    /**
     * 委外出库单单据日期补齐时分秒并回写：单据日期由前端按日期粒度提交，零点单据
     * 日期按“业务日期当天 + 当前时分秒”回写单据；出库操作号按单据稳定，重复组装
     * 报文读取同一落库值，请求摘要保持一致。
     *
     * @param outbound 委外出库单
     */
    private void stampOutboundEffectiveTime(PmOutsourcingOutbound outbound) {
        Date stamped = WmsEntryRemoteService.ensureTimeOfDay(outbound.getBillDate());
        if (stamped == outbound.getBillDate()) {
            return;
        }
        outbound.setBillDate(stamped);
        outboundMapper.update(null, new LambdaUpdateWrapper<PmOutsourcingOutbound>()
                .eq(PmOutsourcingOutbound::getOutboundId, outbound.getOutboundId())
                .set(PmOutsourcingOutbound::getBillDate, stamped));
    }

    private WarehouseOperationReqDto<ShipmentConfirmReqDto> buildRequest(
            PmOutsourcingOutbound outbound, List<PmOutsourcingOutboundMaterial> outboundMaterials) {
        if (outbound == null) {
            throw invalidData(WmsErrorCode.E44408, "委外出库单");
        }
        if (outbound.getOutboundId() == null || outbound.getSourceOrderId() == null
                || outbound.getOrderId() == null || outbound.getOrgId() == null || outbound.getBillDate() == null
                || outbound.getBillCode() == null || outbound.getPreparedBy() == null) {
            throw invalidData(WmsErrorCode.E44408, outbound.getOutboundId());
        }
        PmOutsourcingPackingBase packing = packingBaseMapper.selectById(outbound.getSourceOrderId());
        PmOutsourcingOrder order = outsourcingOrderService.getById(outbound.getOrderId());
        if (packing == null) {
            throw invalidData(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, outbound.getSourceOrderId());
        }
        if (order == null) {
            throw invalidData(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, outbound.getOrderId());
        }
        if (packing.getSourceOrderId() == null
                || !Objects.equals(packing.getOrgId(), outbound.getOrgId())
                || !Objects.equals(order.getOrgId(), outbound.getOrgId())
                || !Objects.equals(packing.getOutsourceOrderId(), outbound.getOrderId())) {
            throw invalidData(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN,
                    outbound.getOutboundId(), packing.getBillCode());
        }
        // pdId、skuPdId 是快照关联字段，必须走带快照 join 的查询，MyBatis-Plus 原生 list 查不出会恒为 null
        List<PmOutsourcingIssueMaterialRespVo> issueMaterials = outsourcingIssueMaterialService
                .listSnapshotMaterialByIssueId(packing.getSourceOrderId());
        List<PmOutsourcingPackingMaterialDetailRespVo> packingMaterials = packingMaterialService
                .getPackingMaterialsDetailList(List.of(packing.getOrderId()));
        List<ShipmentConfirmItemDto> items = buildItems(outboundMaterials, issueMaterials, packingMaterials,
                packing.getBillCode());

        ShipmentConfirmReqDto data = new ShipmentConfirmReqDto();
        data.setSourceBill(sourceBill(order));
        // 委外发料出库的源头单据即委外订单，与来源业务单据同一身份，直接复用
        data.setOriginSourceBill(materialMovementOriginService.outsourcing(order));
        data.setExecutionBill(executionBill(outbound));
        data.setAllocationExecutionBill(executionBill(packing));
        // 已拣待发数量属于上游拣配单，不能按当前出库单身份消费拣货原片。
        data.setPickingExecutionBill(executionBill(packing));
        data.setShipmentItems(items);
        data.setCostContext(costContext(outbound.getOrgId()));

        WarehouseOperationReqDto<ShipmentConfirmReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(OPERATION_PREFIX + outbound.getOutboundId());
        request.setOrgId(outbound.getOrgId());
        request.setEffectiveAt(LocalDateTime.ofInstant(outbound.getBillDate().toInstant(),
                ZoneId.of("Asia/Shanghai")));
        request.setData(data);
        return request;
    }

    private List<ShipmentConfirmItemDto> buildItems(
            List<PmOutsourcingOutboundMaterial> outboundMaterials,
            List<PmOutsourcingIssueMaterialRespVo> issueMaterials,
            List<PmOutsourcingPackingMaterialDetailRespVo> packingMaterials, String packingBillCode) {
        Map<String, PmOutsourcingOutboundMaterial> outboundBySku = outboundBySku(outboundMaterials,
                packingBillCode);
        Map<String, PmOutsourcingPackingMaterialDetailRespVo> packingBySku = packingMaterials.stream()
                .collect(Collectors.toMap(item -> skuKey(item.getPdId(), item.getSkuPdId()), item -> item,
                        (left, right) -> {
                            throw invalidData(WmsErrorCode.WMS_BILL_LINE_DUPLICATED,
                                    packingBillCode, left.getPdId());
                        }));
        Map<String, BigDecimal> requestedBySku = new HashMap<>();
        List<ShipmentConfirmItemDto> items = new ArrayList<>();
        Set<String> lineKeys = new HashSet<>();
        List<PmOutsourcingIssueMaterialRespVo> sortedIssueMaterials = issueMaterials.stream()
                .sorted(Comparator.comparing(PmOutsourcingIssueMaterial::getOutsourcingMaterialId,
                        Comparator.nullsLast(Long::compareTo)))
                .toList();
        for (PmOutsourcingIssueMaterial material : sortedIssueMaterials) {
            BigDecimal quantity = material.getIssueMaterialQuantity();
            if (quantity == null || quantity.signum() <= 0) {
                continue;
            }
            String skuKey = skuKey(material.getPdId(), material.getSkuPdId());
            PmOutsourcingOutboundMaterial outboundMaterial = outboundBySku.get(skuKey);
            PmOutsourcingPackingMaterialDetailRespVo packingMaterial = packingBySku.get(skuKey);
            String lineKey = String.valueOf(material.getOutsourcingMaterialId());
            if (outboundMaterial == null || packingMaterial == null) {
                // 出库行或拣配料行匹配缺失
                throw invalidData(WmsErrorCode.WMS_BATCH_LINE_UNMATCHED, packingBillCode, lineKey);
            }
            if (material.getOutsourcingMaterialId() == null || outboundMaterial.getMaterialId() == null
                    || packingMaterial.getMaterialId() == null) {
                // 明细行关联 id 缺失
                throw invalidData(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packingBillCode);
            }
            if (!lineKeys.add(lineKey)) {
                // 发料行键重复
                throw invalidData(WmsErrorCode.WMS_BILL_LINE_DUPLICATED, packingBillCode, lineKey);
            }
            items.add(shipmentItem(material, outboundMaterial, packingMaterial, lineKey, quantity));
            requestedBySku.merge(skuKey, quantity, BigDecimal::add);
        }
        if (items.isEmpty()) {
            throw invalidData(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packingBillCode);
        }
        if (requestedBySku.size() != outboundBySku.size()) {
            throw invalidData(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packingBillCode);
        }
        for (Map.Entry<String, PmOutsourcingOutboundMaterial> entry : outboundBySku.entrySet()) {
            PmOutsourcingOutboundMaterial material = entry.getValue();
            if (!sameQuantity(material.getSendNum(), material.getPackingNum())) {
                throw invalidData(WmsErrorCode.WMS_LINE_QUANTITY_MISMATCH, packingBillCode,
                        material.getSkuPdId(), material.getSendNum(), material.getPackingNum());
            }
            BigDecimal requestedQuantity = requestedBySku.get(entry.getKey());
            if (!sameQuantity(material.getSendNum(), requestedQuantity)) {
                throw invalidData(WmsErrorCode.WMS_LINE_QUANTITY_MISMATCH, packingBillCode,
                        material.getSkuPdId(), material.getSendNum(), requestedQuantity);
            }
        }
        return items;
    }

    private Map<String, PmOutsourcingOutboundMaterial> outboundBySku(
            List<PmOutsourcingOutboundMaterial> materials, String packingBillCode) {
        if (materials == null) {
            throw invalidData(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packingBillCode);
        }
        Map<String, PmOutsourcingOutboundMaterial> result = new HashMap<>();
        for (PmOutsourcingOutboundMaterial material : materials) {
            if (material.getMaterialId() == null || material.getPdId() == null || material.getSkuPdId() == null) {
                // 出库物料行关键字段缺失
                throw invalidData(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packingBillCode);
            }
            if (material.getSendNum() == null || material.getSendNum().signum() <= 0) {
                throw invalidData(WmsErrorCode.E44362, material.getSkuPdId());
            }
            if (result.putIfAbsent(skuKey(material.getPdId(), material.getSkuPdId()), material) != null) {
                // 按 SKU 组合重复的出库物料行
                throw invalidData(WmsErrorCode.WMS_BILL_LINE_DUPLICATED, packingBillCode, material.getSkuPdId());
            }
        }
        if (result.isEmpty()) {
            throw invalidData(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packingBillCode);
        }
        return result;
    }

    private ShipmentConfirmItemDto shipmentItem(PmOutsourcingIssueMaterial material,
                                                PmOutsourcingOutboundMaterial outboundMaterial,
                                                PmOutsourcingPackingMaterialDetailRespVo packingMaterial,
                                                String lineKey, BigDecimal quantity) {
        SourceBillProductInfoDto sourceProduct = new SourceBillProductInfoDto();
        sourceProduct.setSourceBillPdId(material.getOutsourcingMaterialId());
        sourceProduct.setLineKey(lineKey);
        ExecutionBillProductInfoDto executionProduct = new ExecutionBillProductInfoDto();
        executionProduct.setExecutionBillPdId(outboundMaterial.getMaterialId());
        executionProduct.setLineKey(lineKey);

        ShipmentConfirmItemDto item = new ShipmentConfirmItemDto();
        item.setSourceBillProduct(sourceProduct);
        item.setExecutionBillProduct(executionProduct);
        ExecutionBillProductInfoDto allocationProduct = new ExecutionBillProductInfoDto();
        allocationProduct.setExecutionBillPdId(packingMaterial.getMaterialId());
        allocationProduct.setLineKey(lineKey);
        item.setAllocationExecutionBillProduct(allocationProduct);
        // 对齐原拣货实际执行行，保留当前出库行用于出库流水和成本结转。
        item.setPickingExecutionLineId(packingMaterial.getMaterialId());
        item.setPdId(material.getPdId());
        item.setSkuPdId(material.getSkuPdId());
        item.setStockUpType(INVENTORY_STOCK_UP_TYPE);
        item.setOutboundQuantity(quantity);
        return item;
    }

    private BusinessBillInfoDto sourceBill(PmOutsourcingOrder order) {
        if (order.getOrderId() == null || order.getBillCode() == null || order.getPreparedBy() == null) {
            throw invalidData(WmsErrorCode.E44408, order.getOrderId());
        }
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        bill.setBusinessBillId(order.getOrderId());
        bill.setBusinessBillCode(order.getBillCode());
        bill.setBusinessBillCreatorId(order.getPreparedBy());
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

    private ExecutionBillInfoDto executionBill(PmOutsourcingPackingBase packing) {
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue());
        bill.setExecutionBillId(packing.getOrderId());
        bill.setExecutionBillCode(packing.getBillCode());
        bill.setExecutionBillCreatorId(packing.getPreparedBy());
        return bill;
    }

    /**
     * 按完成事务固化的上下文组装成本同步单据，避免恢复时重新读取可变单据。
     */
    private ExecutionBillInfoDto executionBill(OutsourcingOutboundSagaContext context) {
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue());
        bill.setExecutionBillId(context.getOutboundId());
        bill.setExecutionBillCode(context.getBillCode());
        bill.setExecutionBillCreatorId(context.getPreparedBy());
        return bill;
    }

    private CostContextDto costContext(Long orgId) {
        CostContextDto context = new CostContextDto();
        Boolean fifo = sysParamSettingService.getBooleanValue(SysParamKeyEnum.COST_CAL_TYPE, orgId);
        context.setCostMethod(Boolean.TRUE.equals(fifo) ? 1 : 0);
        context.setCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        return context;
    }

    private void validateResponse(WarehouseOperationReqDto<ShipmentConfirmReqDto> request,
                                  ShipmentConfirmRespDto response) {
        if (!Objects.equals(request.getOperationId(), response.getOperationId())) {
            throw invalidData(WmsErrorCode.WMS_RESPONSE_OPERATION_MISMATCH,
                    request.getOperationId(), response.getOperationId());
        }
        if (response.getItems() == null) {
            throw invalidData(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        if (response.getItems().size() != request.getData().getShipmentItems().size()) {
            throw invalidData(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH,
                    request.getData().getShipmentItems().size(), response.getItems().size());
        }
        Map<String, ShipmentConfirmItemDto> expected = new HashMap<>();
        for (ShipmentConfirmItemDto item : request.getData().getShipmentItems()) {
            expected.put(item.getSourceBillProduct().getLineKey(), item);
        }
        Set<String> returned = new HashSet<>();
        for (ShipmentConfirmItemRespDto item : response.getItems()) {
            ShipmentConfirmItemDto requestItem = expected.get(item.getLineKey());
            if (requestItem == null || !returned.add(item.getLineKey())) {
                // 回执行键未知或重复返回
                throw invalidData(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, item.getLineKey());
            }
            if (!sameQuantity(requestItem.getOutboundQuantity(), item.getOutboundQuantity())) {
                throw invalidData(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH, item.getLineKey(),
                        requestItem.getOutboundQuantity(), item.getOutboundQuantity());
            }
            if (!SUCCESS_STATUSES.contains(item.getStatus())) {
                throw invalidData(WmsErrorCode.WMS_RESPONSE_LINE_STATUS_INVALID,
                        item.getLineKey(), item.getStatus());
            }
        }
        if (returned.size() != expected.size()) {
            throw invalidData(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH, expected.size(), returned.size());
        }
    }

    private String skuKey(Long pdId, Long skuPdId) {
        if (pdId == null || skuPdId == null) {
            throw invalidData(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, pdId);
        }
        return pdId + ":" + skuPdId;
    }

    private boolean sameQuantity(BigDecimal expected, BigDecimal actual) {
        return expected != null && actual != null && expected.compareTo(actual) == 0;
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
}
