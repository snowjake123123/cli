package com.huake.erp.pm.service.wms;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.service.wms.common.MaterialMovementOriginService;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.pm.entity.PmProductionRequisitionMaterial;
import com.huake.erp.pm.service.PmProductionRequisitionMaterialService;
import com.huake.erp.pm.vo.resp.PMProductionRequisitionRespVo;
import com.huake.erp.pm.vo.resp.PmProductionRequisitionMaterialRespVo;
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
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmItemDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmItemRespDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmReqDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmRespDto;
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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 生产领料单按数量拣货并出库的 WMS 远程服务。
 *
 * @author 杨海生
 * @since 2026-08-12
 */
@Service
@Slf4j
public class ProductionRequisitionWmsService {

    private static final String OPERATION_PREFIX = "ERP-PROD-REQ-PO-";
    private static final String COST_SYNC_OPERATION_SUFFIX = "-COST-SYNC";
    private static final int INVENTORY_STOCK_UP_TYPE = 0;
    private static final Set<Integer> SUCCESS_STATUSES = Set.of(0, 1);

    @Resource
    private BizProductionOrderBaseMapper productionOrderBaseMapper;
    @Resource
    private MaterialMovementOriginService materialMovementOriginService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private WmsInventoryCostOrchestrationService costOrchestrationService;
    @Resource
    private WmsCostResultSyncService costResultSyncService;
    @Resource
    private PmProductionRequisitionMaterialService materialService;
    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor dispatchExecutor;

    /**
     * 在生产领料审核事务内登记四步骤 Saga：动作 14 出库、ERP 成本结转、动作 21 成本同步和 ERP 完成。
     *
     * <p>动作 14 是关键不可逆库存事实，成功后禁止自动补偿；动作 21 操作号在登记时固定，
     * 报文由成本结转步骤固化，不得在本地完成处理器内直调 WMS。</p>
     *
     * @param requisition 生产领料单快照
     * @param materials   本次审核物料行
     */
    public void registerPickAndOutbound(PMProductionRequisitionRespVo requisition,
                                        List<PmProductionRequisitionMaterialRespVo> materials) {
        WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> request = buildRequest(requisition, materials);
        ProductionRequisitionDispatchContext context = buildCompletionContext(requisition, materials);
        String contextJson = JSON.toJSONString(context);
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.SHIP.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue());
        command.setBusinessId(requisition.getRequisitionId());
        command.setRootBusinessId(requisition.getRequisitionId());
        command.setBusinessCode(requisition.getBillCode());
        command.setOldStateJson(contextJson);
        command.setSteps(List.of(outboundStep(request), costSettlementStep(contextJson),
                costSyncStep(request), finishStep(contextJson)));
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("生产领料审核四步骤 Saga 已登记，sagaId={}，requisitionId={}，operationId={}",
                saga.getId(), requisition.getRequisitionId(), request.getOperationId());
    }

    /**
     * 构造关键的 WMS 拣货并出库步骤（动作 14）。
     */
    private SagaStepCommand outboundStep(WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> request) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(1);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        // 动作 14 成功即形成不可逆库存事实，失败只允许按原操作号重试或人工收尾
        step.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        step.setCriticalFlag(1);
        step.setExecutorKey(WmsSagaRouteEnum.PICK_AND_OUTBOUND.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.NO_COMPENSATION.getValue());
        // 动作 14 被 WMS 明确拒绝时按业务失败终态关闭并释放门禁键，领料单保持审核待出库可撤回重提
        step.setFailureHandlerKey(ProductionRequisitionFailureSagaHandler.HANDLER_KEY);
        step.setActionType(WmsActionTypeEnum.PICK_AND_OUTBOUND.getActionType());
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
        step.setHandlerKey(ProductionRequisitionCostSettlementSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(contextJson);
        return step;
    }

    /**
     * 构造 WMS 成本同步远程步骤（动作 21）；操作号登记时固定，请求正文由步骤 2 绑定。
     */
    private SagaStepCommand costSyncStep(WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> request) {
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
        step.setHandlerKey(ProductionRequisitionDispatchCompletionService.HANDLER_KEY);
        step.setHandlerPayload(contextJson);
        return step;
    }

    /**
     * 动作 14 成功后的 ERP 成本结转：校验出库回执、结转双账成本、回写物料行成本并组装动作 21 请求。
     *
     * <p>由 Saga 本地步骤事务调用，输入全部来自已固化上下文与动作 14 成功回执；
     * 成本结转按操作号幂等，重试不会重复计算。</p>
     *
     * @param context    登记时固化的完成上下文
     * @param operationId 动作 14 的稳定操作号
     * @param response   WMS 拣货出库成功回执
     * @return 已固化的 WMS 动作 21 成本同步请求
     */
    public WarehouseOperationReqDto<CostResultSyncReqDto> settleCostForSync(
            ProductionRequisitionDispatchContext context, String operationId,
            PickAndOutboundConfirmRespDto response) {
        List<ProductionRequisitionMaterialDispatchContext> materials = context.getMaterials();
        validateResponse(operationId, materials, response);
        CostEventCommand command = buildCostCommand(context, materials, operationId);
        CostSettlementResult result = costOrchestrationService.settleOutbound(command);
        updateMaterialCosts(materials, result);
        return costResultSyncService.buildRequest(command, result, executionBill(context));
    }

    /**
     * WMS 拣货出库成功后，按实际出库事实结转 FIFO/MWAM 双账成本。
     */
    private void settleProductionMaterialCost(ProductionRequisitionDispatchContext context,
                                               List<ProductionRequisitionMaterialDispatchContext> materials,
                                               String operationId) {
        CostEventCommand command = buildCostCommand(context, materials, operationId);
        CostSettlementResult result = costOrchestrationService.settleOutbound(command);
        updateMaterialCosts(materials, result);
        costResultSyncService.sync(command, result, executionBill(context));
    }

    /**
     * 按固化上下文组装生产领料成本事件命令。
     *
     * <p>生产领料单没有单据侧业务金额：物料行 outbound_cost 由结转成功后回写，登记快照中恒为空，
     * 因此金额行按 0 传递，出库实际成本全部由 WMS 库存事实对应的成本层/成本池计算。</p>
     */
    private CostEventCommand buildCostCommand(ProductionRequisitionDispatchContext context,
                                              List<ProductionRequisitionMaterialDispatchContext> materials,
                                              String operationId) {
        CostEventCommand command = new CostEventCommand();
        command.setEventType(CostEventType.OUTBOUND);
        command.setOperationId(operationId);
        command.setCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        command.setTenantId(context.getTenantId());
        command.setOrgId(context.getOrgId());
        List<CostExpectedLine> expectedLines = new ArrayList<>(materials.size());
        List<CostBusinessAmountLine> amountLines = new ArrayList<>(materials.size());
        for (ProductionRequisitionMaterialDispatchContext material : materials) {
            CostExpectedLine expected = new CostExpectedLine();
            expected.setLineKey(String.valueOf(material.getMaterialId()));
            expected.setSourceLineId(material.getProductionMaterialId());
            expected.setExecutionLineId(material.getMaterialId());
            expected.setPdId(material.getPdId());
            expected.setSkuPdId(material.getSkuPdId());
            expected.setWarehouseType(1);
            expected.setExpectedQuantity(material.getMaterialQuantity());
            expectedLines.add(expected);
            CostBusinessAmountLine amount = new CostBusinessAmountLine();
            amount.setLineKey(expected.getLineKey());
            // 领料单出库成本是结转结果而非业务输入：登记时 outbound_cost 尚未回写必为空，
            // 无单据金额的出库按 0 参与结转，实际成本由库存成本层/成本池计算
            amount.setBusinessAmount(Objects.requireNonNullElse(material.getOutboundCost(), BigDecimal.ZERO));
            amountLines.add(amount);
        }
        command.setExpectedLines(expectedLines);
        command.setBusinessAmountLines(amountLines);
        return command;
    }

    /**
     * WMS 拣货出库成功后，按派发时快照校验响应并结转生产领料成本。
     *
     * @param context    登记时固化的完成上下文
     * @param operationId WMS 操作号
     * @param response   WMS 拣货出库响应
     */
    public void completePickAndOutbound(ProductionRequisitionDispatchContext context,
                                        String operationId, PickAndOutboundConfirmRespDto response) {
        List<ProductionRequisitionMaterialDispatchContext> materials = context.getMaterials();
        validateResponse(operationId, materials, response);
        settleProductionMaterialCost(context, materials, operationId);
    }

    /**
     * 按双账结转结果批量回写生产领料物料行成本。
     */
    private void updateMaterialCosts(List<ProductionRequisitionMaterialDispatchContext> materials,
                                     CostSettlementResult result) {
        Map<String, ProductionRequisitionMaterialDispatchContext> materialByLine = materials.stream()
                .collect(Collectors.toMap(item -> String.valueOf(item.getMaterialId()), item -> item));
        if (result == null || result.getLineCostResults() == null
                || result.getLineCostResults().size() != materialByLine.size()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        List<PmProductionRequisitionMaterial> updates = new ArrayList<>(materials.size());
        for (CostLineResult line : result.getLineCostResults()) {
            ProductionRequisitionMaterialDispatchContext material = materialByLine.get(line.getLineKey());
            if (material == null || line.getQuantity() == null || line.getQuantity().signum() <= 0) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            PmProductionRequisitionMaterial update = new PmProductionRequisitionMaterial();
            update.setMaterialId(material.getMaterialId());
            update.setCostFIFO(line.getFifoAmount());
            update.setCostMWAM(line.getMwamAmount());
            update.setUnitPriceFIFO(costUnitPrice(line.getFifoAmount(), line.getQuantity()));
            update.setUnitPriceMWAM(costUnitPrice(line.getMwamAmount(), line.getQuantity()));
            update.setOutboundCost(line.getSelectedAmount());
            update.setOutboundUnitPrice(costUnitPrice(line.getSelectedAmount(), line.getQuantity()));
            updates.add(update);
        }
        if (!materialService.updateCostBatch(updates)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
    }

    private BigDecimal costUnitPrice(BigDecimal amount, BigDecimal quantity) {
        if (amount == null || quantity == null || quantity.signum() <= 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        return amount.divide(quantity, 7, RoundingMode.HALF_UP);
    }

    private WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> buildRequest(
            PMProductionRequisitionRespVo requisition,
            List<PmProductionRequisitionMaterialRespVo> materials) {
        BizProductionOrderBase productionOrder = productionOrderBaseMapper.selectById(requisition.getSourceOrderId());
        if (productionOrder == null) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, requisition.getSourceOrderId());
        }
        if (!Objects.equals(productionOrder.getOrgId(), requisition.getOrgId())) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN,
                    requisition.getBillCode(), productionOrder.getOrderCode());
        }
        if (requisition.getUpdateTime() == null) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, requisition.getBillCode());
        }
        List<PickAndOutboundConfirmItemDto> items = buildItems(materials, requisition.getRequisitionId());
        if (items.isEmpty()) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, requisition.getBillCode());
        }

        long eventTime = requisition.getUpdateTime().getTime();
        PickAndOutboundConfirmReqDto data = new PickAndOutboundConfirmReqDto();
        // 占用与分配匹配按生产订单身份；拣货、出库流水的业务单据展示生产领料单自身。
        data.setSourceBill(sourceBill(productionOrder));
        data.setMovementBusinessBill(requisitionBill(requisition));
        // 原料与销售成品无需同 SKU，源头按真实下发关系解析。
        data.setOriginSourceBill(materialMovementOriginService.production(productionOrder));
        data.setExecutionBill(executionBill(requisition));
        // 生产订单动作 24 自动分配未绑定领料单，分配流水执行单据兜底为生产订单自身，
        // 分配查找必须显式按生产订单身份匹配，否则命中不到已自动分配的货源
        data.setAllocationExecutionBill(allocationExecutionBill(productionOrder));
        data.setPickAndOutboundBatchId(OPERATION_PREFIX + requisition.getRequisitionId() + "-" + eventTime);
        data.setItems(items);
        data.setCostContext(costContext(requisition.getOrgId()));

        WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(OPERATION_PREFIX + requisition.getRequisitionId() + "-" + eventTime);
        request.setOrgId(requisition.getOrgId());
        request.setEffectiveAt(LocalDateTime.ofInstant(requisition.getUpdateTime().toInstant(),
                java.time.ZoneId.of("Asia/Shanghai")));
        request.setData(data);
        return request;
    }

    private List<PickAndOutboundConfirmItemDto> buildItems(
            List<PmProductionRequisitionMaterialRespVo> materials, Long requisitionId) {
        List<PickAndOutboundConfirmItemDto> items = new ArrayList<>();
        Set<String> lineKeys = new HashSet<>();
        for (PmProductionRequisitionMaterialRespVo material : materials) {
            BigDecimal quantity = material.getMaterialQuantity();
            if (quantity == null || quantity.signum() <= 0) {
                continue;
            }
            String lineKey = String.valueOf(material.getMaterialId());
            if (material.getMaterialId() == null || material.getProductionMaterialId() == null
                    || material.getPdId() == null || material.getSkuPdId() == null) {
                // 领料明细行关联 id 缺失
                throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, requisitionId);
            }
            if (!lineKeys.add(lineKey)) {
                // 领料明细行键重复
                throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_DUPLICATED, requisitionId, lineKey);
            }
            SourceBillProductInfoDto sourceProduct = new SourceBillProductInfoDto();
            sourceProduct.setSourceBillPdId(material.getProductionMaterialId());
            sourceProduct.setLineKey(lineKey);
            ExecutionBillProductInfoDto executionProduct = new ExecutionBillProductInfoDto();
            executionProduct.setExecutionBillPdId(material.getMaterialId());
            executionProduct.setLineKey(lineKey);
            // 分配匹配按生产订单物料行；领料单自身物料行仅作执行单据展示
            ExecutionBillProductInfoDto allocationProduct = new ExecutionBillProductInfoDto();
            allocationProduct.setExecutionBillPdId(material.getProductionMaterialId());
            allocationProduct.setLineKey(String.valueOf(material.getProductionMaterialId()));

            PickAndOutboundConfirmItemDto item = new PickAndOutboundConfirmItemDto();
            item.setSourceBillProduct(sourceProduct);
            item.setExecutionBillProduct(executionProduct);
            item.setAllocationExecutionBillProduct(allocationProduct);
            item.setPdId(material.getPdId());
            item.setSkuPdId(material.getSkuPdId());
            item.setStockUpType(INVENTORY_STOCK_UP_TYPE);
            item.setPickAndOutboundQuantity(quantity);
            items.add(item);
        }
        return items;
    }

    private BusinessBillInfoDto sourceBill(BizProductionOrderBase productionOrder) {
        BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
        sourceBill.setBusinessBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        sourceBill.setBusinessBillId(productionOrder.getId());
        sourceBill.setBusinessBillCode(productionOrder.getOrderCode());
        sourceBill.setBusinessBillCreatorId(productionOrder.getPreparedBy());
        return sourceBill;
    }

    /**
     * 分配查找使用的执行单据身份：与占用单据同为生产订单。
     *
     * <p>生产订单动作 24 自动分配的分配流水执行单据按占用节点单据兜底为生产订单自身，
     * 领料单动作 14 查找分配时必须按该身份匹配，不能缺省沿用领料单自身。</p>
     *
     * @param productionOrder 生产订单
     * @return 分配查找执行单据身份（生产订单）
     */
    private ExecutionBillInfoDto allocationExecutionBill(BizProductionOrderBase productionOrder) {
        ExecutionBillInfoDto executionBill = new ExecutionBillInfoDto();
        executionBill.setExecutionBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        executionBill.setExecutionBillId(productionOrder.getId());
        executionBill.setExecutionBillCode(productionOrder.getOrderCode());
        executionBill.setExecutionBillCreatorId(productionOrder.getPreparedBy());
        return executionBill;
    }

    /**
     * 生产领料单自身的业务单据身份，作为拣货、出库流水的业务单据展示。
     *
     * @param requisition 领料单
     * @return 业务单据身份（生产领料单）
     */
    private BusinessBillInfoDto requisitionBill(PMProductionRequisitionRespVo requisition) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue());
        bill.setBusinessBillId(requisition.getRequisitionId());
        bill.setBusinessBillCode(requisition.getBillCode());
        bill.setBusinessBillCreatorId(requisition.getPreparedBy());
        return bill;
    }

    private ExecutionBillInfoDto executionBill(PMProductionRequisitionRespVo requisition) {
        ExecutionBillInfoDto executionBill = new ExecutionBillInfoDto();
        executionBill.setExecutionBillType(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue());
        executionBill.setExecutionBillId(requisition.getRequisitionId());
        executionBill.setExecutionBillCode(requisition.getBillCode());
        executionBill.setExecutionBillCreatorId(requisition.getPreparedBy());
        return executionBill;
    }

    /**
     * 按完成事务固化的领料单上下文组装成本同步单据，避免恢复时重新读取可变单据。
     */
    private ExecutionBillInfoDto executionBill(ProductionRequisitionDispatchContext context) {
        ExecutionBillInfoDto executionBill = new ExecutionBillInfoDto();
        executionBill.setExecutionBillType(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue());
        executionBill.setExecutionBillId(context.getRequisitionId());
        executionBill.setExecutionBillCode(context.getBillCode());
        executionBill.setExecutionBillCreatorId(context.getPreparedBy());
        return executionBill;
    }

    private CostContextDto costContext(Long orgId) {
        CostContextDto costContext = new CostContextDto();
        Boolean fifo = sysParamSettingService.getBooleanValue(SysParamKeyEnum.COST_CAL_TYPE, orgId);
        costContext.setCostMethod(Boolean.TRUE.equals(fifo) ? 1 : 0);
        costContext.setCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        return costContext;
    }

    private void validateResponse(String operationId,
                                  List<ProductionRequisitionMaterialDispatchContext> materials,
                                  PickAndOutboundConfirmRespDto response) {
        if (response == null) {
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        if (!Objects.equals(operationId, response.getOperationId())) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_OPERATION_MISMATCH,
                    operationId, response.getOperationId());
        }
        if (response.getItems() == null) {
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        if (response.getItems().size() != materials.size()) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH,
                    materials.size(), response.getItems().size());
        }
        Map<String, BigDecimal> expected = new HashMap<>();
        for (ProductionRequisitionMaterialDispatchContext material : materials) {
            expected.put(String.valueOf(material.getMaterialId()), material.getMaterialQuantity());
        }
        Set<String> returned = new HashSet<>();
        for (PickAndOutboundConfirmItemRespDto item : response.getItems()) {
            BigDecimal expectedQuantity = expected.get(item.getLineKey());
            if (expectedQuantity == null) {
                // 回执行键在请求明细中不存在
                throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, item.getLineKey());
            }
            if (!returned.add(item.getLineKey())) {
                // 回执行键重复返回
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, item.getLineKey());
            }
            if (!sameQuantity(expectedQuantity, item.getPickedQuantity())) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH,
                        item.getLineKey(), expectedQuantity, item.getPickedQuantity());
            }
            if (!sameQuantity(expectedQuantity, item.getOutboundQuantity())) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH,
                        item.getLineKey(), expectedQuantity, item.getOutboundQuantity());
            }
            if (!SUCCESS_STATUSES.contains(item.getStatus())) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_STATUS_INVALID,
                        item.getLineKey(), item.getStatus());
            }
        }
        if (returned.size() != expected.size()) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH,
                    expected.size(), returned.size());
        }
    }

    private boolean sameQuantity(BigDecimal expected, BigDecimal actual) {
        return actual != null && expected.compareTo(actual) == 0;
    }

    /**
     * 固化完成事务所需的单据状态和物料行数据。
     */
    private ProductionRequisitionDispatchContext buildCompletionContext(
            PMProductionRequisitionRespVo requisition,
            List<PmProductionRequisitionMaterialRespVo> materials) {
        ProductionRequisitionDispatchContext context = new ProductionRequisitionDispatchContext();
        context.setRequisitionId(requisition.getRequisitionId());
        context.setSourceOrderId(requisition.getSourceOrderId());
        context.setBillCode(requisition.getBillCode());
        context.setPreparedBy(requisition.getPreparedBy());
        context.setOrgId(requisition.getOrgId());
        context.setTenantId(requisition.getTenantId());
        context.setOperatorId(requisition.getUpdateBy());
        context.setFlowState(requisition.getFlowState());
        context.setTargetFlowState(BizCommonCheckUtils.stableApprovalStatus(requisition.getInstanceId()));
        context.setBillStatus(requisition.getBillStatus());
        context.setRequisitionStatus(requisition.getRequisitionStatus());
        context.setMaterials(materials.stream().map(this::materialContext).toList());
        return context;
    }

    /**
     * 复制物料行快照，避免完成事务引用查询结果对象。
     */
    private ProductionRequisitionMaterialDispatchContext materialContext(
            PmProductionRequisitionMaterialRespVo material) {
        ProductionRequisitionMaterialDispatchContext context =
                new ProductionRequisitionMaterialDispatchContext();
        context.setMaterialId(material.getMaterialId());
        context.setProductionMaterialId(material.getProductionMaterialId());
        context.setPdId(material.getPdId());
        context.setSkuPdId(material.getSkuPdId());
        context.setMaterialQuantity(material.getMaterialQuantity());
        context.setOutboundCost(material.getOutboundCost());
        return context;
    }
}
