package com.huake.erp.pm.service.wms;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.service.wms.common.MaterialMovementOriginService;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.pm.dao.PmOutsourcingPackingBaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingIssueMaterial;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.service.PmOutsourcingIssueMaterialService;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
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
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.PickConfirmItemDto;
import com.huake.erp.wms.api.dto.PickConfirmReqDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.wms.service.wms.WmsEntryRemoteService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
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

/**
 * 委外拣配单按数量确认拣货的 WMS 远程服务。
 *
 * @author 杨海生
 * @since 2026-08-12
 */
@Service
@Slf4j
public class OutsourcingPackingWmsService {

    private static final String OPERATION_PREFIX = "ERP-OUT-PACK-PICK-";
    private static final int STANDARD_WAREHOUSE_TYPE = WarehouseTypeEnum.STANDARD.getValue();
    private static final int INVENTORY_STOCK_UP_TYPE = 0;

    @Resource
    private PmOutsourcingOrderService outsourcingOrderService;
    @Resource
    private MaterialMovementOriginService materialMovementOriginService;
    @Resource
    private PmOutsourcingIssueMaterialService outsourcingIssueMaterialService;
    @Resource
    private PmOutsourcingPackingMaterialService outsourcingPackingMaterialService;
    @Resource
    private PmOutsourcingPackingBaseMapper packingBaseMapper;
    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor dispatchExecutor;

    /**
     * 在委外拣配审核事务内登记整单确认拣货 Saga：动作 7 拣货和 ERP 状态完成。
     *
     * <p>动作 7 形成可撤销拣货事实（PICKED），失败进入人工收尾；回执一致性由 WMS 参与者
     * 适配器统一校验，本地只按登记快照完成状态 CAS。</p>
     *
     * @param packing 委外拣配单实体
     * @param operatorId 审核操作人 ID
     */
    public void registerConfirmPick(PmOutsourcingPackingBase packing, Long operatorId) {
        // 单据日期为日期粒度时补齐时分秒并回写，库存生效时间不再落在零点
        stampPackingEffectiveTime(packing);
        WarehouseOperationReqDto<PickConfirmReqDto> request = buildRequest(packing);
        OutsourcingPackingSagaContext context = buildSagaContext(packing, operatorId);
        String contextJson = JSON.toJSONString(context);
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.PICK.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue());
        command.setBusinessId(packing.getOrderId());
        command.setRootBusinessId(packing.getOutsourceOrderId());
        command.setBusinessCode(packing.getBillCode());
        command.setOldStateJson(contextJson);
        command.setSteps(List.of(pickStep(request), finishStep(contextJson)));
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
        log.info("委外拣配确认拣货 Saga 已登记，sagaId={}，orderId={}，operationId={}",
                saga.getId(), packing.getOrderId(), request.getOperationId());
    }

    /**
     * 构造整单动作 7 拣货步骤。
     */
    private SagaStepCommand pickStep(WarehouseOperationReqDto<PickConfirmReqDto> request) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(1);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        step.setFactLevel(SagaFactLevelEnum.PICKED.getValue());
        step.setExecutorKey(WmsSagaRouteEnum.PICK.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.MANUAL.getValue());
        // 动作 7 被 WMS 明确拒绝时按业务失败终态关闭并释放门禁键，拣配单保持待确认可重新确认
        step.setFailureHandlerKey(OutsourcingPackingFailureSagaHandler.HANDLER_KEY);
        step.setActionType(WmsActionTypeEnum.PICK.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 构造 ERP 本地完成步骤。
     */
    private SagaStepCommand finishStep(String contextJson) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(2);
        step.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        step.setDependsOnStepNo(1);
        step.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(OutsourcingPackingFinishSagaHandler.HANDLER_KEY);
        step.setHandlerPayload(contextJson);
        return step;
    }

    /**
     * 固化委外拣配完成上下文，完成事务不重新读取可变单据。
     */
    private OutsourcingPackingSagaContext buildSagaContext(PmOutsourcingPackingBase packing, Long operatorId) {
        OutsourcingPackingSagaContext context = new OutsourcingPackingSagaContext();
        context.setOrderId(packing.getOrderId());
        context.setBillCode(packing.getBillCode());
        context.setOperatorId(operatorId);
        context.setFlowStatus(packing.getFlowStatus());
        context.setTargetFlowStatus(BizCommonCheckUtils.stableApprovalStatus(packing.getInstanceId()));
        context.setBillStatus(packing.getBillStatus());
        return context;
    }

    /**
     * 委外拣配单单据日期补齐时分秒并回写：单据日期由前端按日期粒度提交，零点单据
     * 日期按“业务日期当天 + 当前时分秒”回写单据；拣配操作号按单据稳定，重复组装
     * 报文读取同一落库值，请求摘要保持一致。
     *
     * @param packing 委外拣配单
     */
    private void stampPackingEffectiveTime(PmOutsourcingPackingBase packing) {
        Date stamped = WmsEntryRemoteService.ensureTimeOfDay(packing.getBillDate());
        if (stamped == packing.getBillDate()) {
            return;
        }
        packing.setBillDate(stamped);
        packingBaseMapper.update(null, new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                .eq(PmOutsourcingPackingBase::getOrderId, packing.getOrderId())
                .set(PmOutsourcingPackingBase::getBillDate, stamped));
    }

    private WarehouseOperationReqDto<PickConfirmReqDto> buildRequest(PmOutsourcingPackingBase packing) {
        if (packing.getOutsourceOrderId() == null || packing.getOrderId() == null
                || packing.getSourceOrderId() == null || packing.getOrgId() == null) {
            throw invalidData(WmsErrorCode.E44408, packing.getBillCode());
        }
        PmOutsourcingOrder order = outsourcingOrderService.getById(packing.getOutsourceOrderId());
        if (order == null) {
            throw invalidData(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, packing.getOutsourceOrderId());
        }
        if (!Objects.equals(order.getOrgId(), packing.getOrgId())) {
            throw invalidData(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN,
                    packing.getBillCode(), order.getBillCode());
        }
        List<PmOutsourcingPackingMaterialDetailRespVo> packingMaterials = outsourcingPackingMaterialService
                .getPackingMaterialsDetailList(List.of(packing.getOrderId()));
        // pdId、skuPdId 是快照关联字段，必须走带快照 join 的查询，MyBatis-Plus 原生 list 查不出会恒为 null
        List<PmOutsourcingIssueMaterialRespVo> issueMaterials = outsourcingIssueMaterialService
                .listSnapshotMaterialByIssueId(packing.getSourceOrderId());
        List<PickConfirmItemDto> items = buildItems(packingMaterials, issueMaterials, packing.getBillCode());

        PickConfirmReqDto data = new PickConfirmReqDto();
        data.setReservationBill(reservationBill(order));
        data.setExecutionBill(executionBill(packing));
        data.setPickBatchId(OPERATION_PREFIX + packing.getOrderId());
        data.setPickItems(items);

        WarehouseOperationReqDto<PickConfirmReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(OPERATION_PREFIX + packing.getOrderId());
        request.setOrgId(packing.getOrgId());
        if (packing.getBillDate() == null) {
            throw invalidData(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, packing.getBillCode());
        }
        request.setEffectiveAt(LocalDateTime.ofInstant(packing.getBillDate().toInstant(),
                ZoneId.of("Asia/Shanghai")));
        request.setData(data);
        return request;
    }

    private List<PickConfirmItemDto> buildItems(
            List<PmOutsourcingPackingMaterialDetailRespVo> packingMaterials,
            List<PmOutsourcingIssueMaterialRespVo> issueMaterials, String packingBillCode) {
        Map<String, PmOutsourcingPackingMaterialDetailRespVo> packingBySku = packingBySku(packingMaterials,
                packingBillCode);
        Map<String, BigDecimal> requestedBySku = new HashMap<>();
        List<PickConfirmItemDto> items = new ArrayList<>();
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
            PmOutsourcingPackingMaterialDetailRespVo packingMaterial = packingBySku.get(skuKey);
            String lineKey = String.valueOf(material.getOutsourcingMaterialId());
            if (packingMaterial == null) {
                // 发料行无法匹配拣配料行
                throw invalidData(WmsErrorCode.WMS_BATCH_LINE_UNMATCHED, packingBillCode, lineKey);
            }
            if (material.getOutsourcingMaterialId() == null || packingMaterial.getMaterialId() == null) {
                // 明细行关联 id 缺失
                throw invalidData(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packingBillCode);
            }
            if (!lineKeys.add(lineKey)) {
                // 发料行键重复
                throw invalidData(WmsErrorCode.WMS_BILL_LINE_DUPLICATED, packingBillCode, lineKey);
            }
            items.add(pickItem(material, packingMaterial, lineKey, quantity));
            requestedBySku.merge(skuKey, quantity, BigDecimal::add);
        }
        if (items.isEmpty()) {
            throw invalidData(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packingBillCode);
        }
        if (requestedBySku.size() != packingBySku.size()) {
            throw invalidData(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packingBillCode);
        }
        for (Map.Entry<String, PmOutsourcingPackingMaterialDetailRespVo> entry : packingBySku.entrySet()) {
            PmOutsourcingPackingMaterialDetailRespVo material = entry.getValue();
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

    private Map<String, PmOutsourcingPackingMaterialDetailRespVo> packingBySku(
            List<PmOutsourcingPackingMaterialDetailRespVo> materials, String packingBillCode) {
        Map<String, PmOutsourcingPackingMaterialDetailRespVo> result = new HashMap<>();
        for (PmOutsourcingPackingMaterialDetailRespVo material : materials) {
            if (material.getMaterialId() == null || material.getPdId() == null || material.getSkuPdId() == null) {
                // 拣配料明细行关键字段缺失
                throw invalidData(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packingBillCode);
            }
            if (material.getSendNum() == null || material.getSendNum().signum() <= 0) {
                throw invalidData(WmsErrorCode.E44362, material.getSkuPdId());
            }
            if (result.putIfAbsent(skuKey(material.getPdId(), material.getSkuPdId()), material) != null) {
                // 按 SKU 组合重复的拣配料明细行
                throw invalidData(WmsErrorCode.WMS_BILL_LINE_DUPLICATED, packingBillCode, material.getSkuPdId());
            }
        }
        if (result.isEmpty()) {
            throw invalidData(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packingBillCode);
        }
        return result;
    }

    private PickConfirmItemDto pickItem(PmOutsourcingIssueMaterial material,
                                        PmOutsourcingPackingMaterialDetailRespVo packingMaterial,
                                        String lineKey, BigDecimal quantity) {
        ReservationBillProductInfoDto reservationProduct = new ReservationBillProductInfoDto();
        reservationProduct.setReservationBillPdId(material.getOutsourcingMaterialId());
        reservationProduct.setLineKey(lineKey);
        ExecutionBillProductInfoDto executionProduct = new ExecutionBillProductInfoDto();
        executionProduct.setExecutionBillPdId(packingMaterial.getMaterialId());
        executionProduct.setLineKey(lineKey);

        PickConfirmItemDto item = new PickConfirmItemDto();
        item.setReservationBillProduct(reservationProduct);
        item.setExecutionBillProduct(executionProduct);
        item.setPdId(material.getPdId());
        item.setSkuPdId(material.getSkuPdId());
        item.setWarehouseType(STANDARD_WAREHOUSE_TYPE);
        item.setStockUpType(INVENTORY_STOCK_UP_TYPE);
        item.setPickQuantity(quantity);
        return item;
    }

    private ReservationBillInfoDto reservationBill(PmOutsourcingOrder order) {
        if (order.getOrderId() == null || order.getBillCode() == null || order.getPreparedBy() == null) {
            throw invalidData(WmsErrorCode.E44408, order.getOrderId());
        }
        ReservationBillInfoDto bill = new ReservationBillInfoDto();
        bill.setReservationBillType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        bill.setReservationBillId(order.getOrderId());
        bill.setReservationBillCode(order.getBillCode());
        bill.setReservationBillCreatorId(order.getPreparedBy());
        // 仅提升流水源头，委外占用、分配及拣配行身份仍按原订单匹配。
        bill.setOriginSourceBill(materialMovementOriginService.outsourcing(order));
        return bill;
    }

    private ExecutionBillInfoDto executionBill(PmOutsourcingPackingBase packing) {
        if (packing.getBillCode() == null || packing.getPreparedBy() == null) {
            throw invalidData(WmsErrorCode.E44408, packing.getOrderId());
        }
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue());
        bill.setExecutionBillId(packing.getOrderId());
        bill.setExecutionBillCode(packing.getBillCode());
        bill.setExecutionBillCreatorId(packing.getPreparedBy());
        return bill;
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
