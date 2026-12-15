package com.huake.erp.pm.service.wms;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.service.wms.common.MaterialMovementOriginService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.pm.entity.PmProductionReturnEntry;
import com.huake.erp.pm.entity.PmProductionReturnEntryPositionSel;
import com.huake.erp.pm.entity.PmProductionReturnEntryProduct;
import com.huake.erp.product.service.wms.InventorySkuSnapshotAssembler;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.InboundBillInfoDto;
import com.huake.erp.wms.api.dto.InboundBillProductInfoDto;
import com.huake.erp.wms.api.dto.InboundExternalBatchItemDto;
import com.huake.erp.wms.api.dto.InboundPositionItemDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmItemRespDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmReqDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmRespDto;
import com.huake.erp.wms.api.dto.InboundReceiptItemDto;
import com.huake.erp.wms.api.dto.InboundReceiptReverseItemDto;
import com.huake.erp.wms.api.dto.InboundReceiptReverseReqDto;
import com.huake.erp.wms.api.dto.OperationGuardCancelReqDto;
import com.huake.erp.wms.api.dto.OperationGuardCancelRespDto;
import com.huake.erp.wms.api.dto.OperationGuardCommitReqDto;
import com.huake.erp.wms.api.dto.OperationGuardPrepareItemDto;
import com.huake.erp.wms.api.dto.OperationGuardPrepareReqDto;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.ProtectedBillInfoDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.enums.InboundBatchResolveMode;
import com.huake.erp.wms.api.feign.RemoteWmsOperateService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 生产、委外退料入库的 WMS 请求组装、同步门禁取消与回执校验器。
 *
 * <p>退料固定使用实收类别 4：不形成或冲减在途、不创建系统批次，且由 WMS 按来源实际出库批次复核。
 * 确认入库、冲销入库和动作 18/19/20 的请求均可在本地事务内组装冻结后交 Saga 派发；
 * 动作 20 的同步执行入口仅保留给历史冻结/解冻兼容路径。</p>
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Slf4j
@Service
public class PmProductionReturnEntryRemoteService {

    public static final int RETURN_RECEIPT_CATEGORY = 4;
    private static final int GUARD_REASON_CANCEL = 0;
    private static final int REVERSE_REASON_CANCEL = 0;
    private static final int EXPIRY_NOT_APPLICABLE = 0;
    private static final int EXPIRY_KNOWN = 1;
    private static final int EXPIRY_UNKNOWN = 2;

    @Resource
    private RemoteWmsOperateService remoteWmsOperateService;
    @Resource
    private InventorySkuSnapshotAssembler inventorySkuSnapshotAssembler;
    @Resource
    private MaterialMovementOriginService materialMovementOriginService;

    /**
     * 确认入库操作号：优先复用单据已登记值，缺失时按稳定前缀生成。
     *
     * @param entry 退料入库单
     * @return 确认入库操作号
     */
    public String inboundOperationId(PmProductionReturnEntry entry) {
        return operationId(entry.getWmsInboundOperationId(), "ERP-RETURN-INBOUND-", entry.getEntryId());
    }

    /**
     * 门禁预登记操作号：优先复用单据已登记值，缺失时按稳定前缀生成。
     *
     * @param entry 退料入库单
     * @return 门禁预登记操作号
     */
    public String guardPrepareOperationId(PmProductionReturnEntry entry) {
        return operationId(entry.getWmsGuardPrepareOperationId(), "ERP-RETURN-GUARD-", entry.getEntryId());
    }

    /**
     * 冲销入库操作号：优先复用单据已登记值，缺失时按稳定前缀生成。
     *
     * @param entry 退料入库单
     * @return 冲销入库操作号
     */
    public String reverseOperationId(PmProductionReturnEntry entry) {
        return operationId(entry.getWmsReverseOperationId(), "ERP-RETURN-REVERSE-", entry.getEntryId());
    }

    /**
     * 构建退料确认入库请求；仅组装与校验，不调用 WMS。
     *
     * @param entry    退料入库单
     * @param products 本次退料产品行，仓位行取自各产品 freightSpaceList
     * @return 确认入库（动作 3）请求
     */
    public WarehouseOperationReqDto<InboundReceiptConfirmReqDto> prepareConfirm(
            PmProductionReturnEntry entry, List<PmProductionReturnEntryProduct> products) {
        String operationId = requiredText(entry.getWmsInboundOperationId(), PmErrorCode.RETURN_ENTRY_INBOUND_OPERATION_ID_MISSING);
        InboundReceiptConfirmReqDto data = new InboundReceiptConfirmReqDto();
        data.setInboundBill(inboundBill(entry));
        data.setSourceBill(sourceBill(entry));
        // 退料入库流水的业务单据展示退料入库单自身；来源订单仅用于先出先退匹配
        data.setMovementBusinessBill(returnEntryBill(entry));
        data.setOriginSourceBill(originSourceBill(entry));
        data.setReceiptItems(receiptItems(entry, products));
        data.setExternalBatchItems(externalBatchItems(products));
        data.setPositionItems(positionItems(entry, products));
        data.setSkuSnapshotItems(inventorySkuSnapshotAssembler.assemble(entry.getOrgId(),
                products.stream().map(PmProductionReturnEntryProduct::getSkuPdId).toList()));
        return operation(operationId, entry.getOrgId(), entry.getEntryDate(), data);
    }

    /**
     * 把 Saga 固化的确认回执还原为 WMS 响应对象。
     *
     * @param resultData 回执还原对象或原始 JSON 结构
     * @return 确认入库回执
     */
    public InboundReceiptConfirmRespDto toConfirmResult(Object resultData) {
        if (resultData instanceof InboundReceiptConfirmRespDto response) {
            return response;
        }
        return JSON.parseObject(JSON.toJSONString(resultData), InboundReceiptConfirmRespDto.class);
    }

    /**
     * 构建退料冲销入库（动作 4）请求；仅组装，不调用 WMS。
     *
     * @param entry    退料入库单
     * @param products 本次退料产品行
     * @return 冲销入库请求
     */
    public WarehouseOperationReqDto<InboundReceiptReverseReqDto> prepareReverse(
            PmProductionReturnEntry entry, List<PmProductionReturnEntryProduct> products) {
        String operationId = requiredText(entry.getWmsReverseOperationId(), PmErrorCode.RETURN_ENTRY_REVERSE_OPERATION_ID_MISSING);
        InboundReceiptReverseReqDto data = new InboundReceiptReverseReqDto();
        data.setInboundBill(inboundBill(entry));
        data.setSourceBill(sourceBill(entry));
        // 退料冲销流水的业务单据同样展示退料入库单自身
        data.setMovementBusinessBill(returnEntryBill(entry));
        // 退料冲销沿用确认入库时的源头单据身份
        data.setOriginSourceBill(originSourceBill(entry));
        data.setReverseItems(reverseItems(products));
        data.setPrepareOperationId(requiredText(entry.getWmsGuardPrepareOperationId(), PmErrorCode.RETURN_ENTRY_REVERSE_GUARD_REQUIRED));
        data.setReverseReasonCode(REVERSE_REASON_CANCEL);
        return operation(operationId, entry.getOrgId(), entry.getEntryDate(), data);
    }

    /**
     * 构建操作保护提交（动作 19）请求；仅组装，不调用 WMS。
     *
     * <p>操作号固定为 {@code ERP-RETURN-GUARD-COMMIT-{entryId}}，保证 Saga 重试按原键幂等。</p>
     *
     * @param entry 退料入库单
     * @return 门禁提交请求
     */
    public WarehouseOperationReqDto<OperationGuardCommitReqDto> prepareGuardCommit(PmProductionReturnEntry entry) {
        OperationGuardCommitReqDto data = new OperationGuardCommitReqDto();
        data.setProtectedBill(protectedBill(entry));
        data.setPrepareOperationId(requiredText(entry.getWmsGuardPrepareOperationId(), PmErrorCode.RETURN_ENTRY_GUARD_RECORD_MISSING));
        return operation("ERP-RETURN-GUARD-COMMIT-" + requiredId(entry.getEntryId(),
                PmErrorCode.RETURN_ENTRY_ENTRY_ID_REQUIRED), entry.getOrgId(), entry.getEntryDate(), data);
    }

    /**
     * 构建门禁预登记（动作 18）请求；仅组装，不调用 WMS。
     *
     * @param entry    退料入库单
     * @param products 本次退料产品行
     * @return 门禁预登记请求
     */
    public WarehouseOperationReqDto<OperationGuardPrepareReqDto> prepareGuardRequest(
            PmProductionReturnEntry entry, List<PmProductionReturnEntryProduct> products) {
        String operationId = requiredText(entry.getWmsGuardPrepareOperationId(),
                PmErrorCode.RETURN_ENTRY_GUARD_OPERATION_ID_MISSING);
        OperationGuardPrepareReqDto data = new OperationGuardPrepareReqDto();
        data.setProtectedBill(protectedBill(entry));
        data.setReasonCode(GUARD_REASON_CANCEL);
        data.setProducts(guardItems(products));
        return operation(operationId, entry.getOrgId(), entry.getEntryDate(), data);
    }

    /**
     * 构建操作保护取消（动作 20）请求；仅组装，不调用 WMS。
     *
     * @param entry 退料入库单
     * @return 门禁取消请求
     */
    public WarehouseOperationReqDto<OperationGuardCancelReqDto> prepareGuardCancel(PmProductionReturnEntry entry) {
        String prepareOperationId = requiredText(entry.getWmsGuardPrepareOperationId(),
                PmErrorCode.RETURN_ENTRY_GUARD_RECORD_MISSING);
        OperationGuardCancelReqDto data = new OperationGuardCancelReqDto();
        data.setProtectedBill(protectedBill(entry));
        data.setPrepareOperationId(prepareOperationId);
        data.setCancelReasonCode(GUARD_REASON_CANCEL);
        return operation("ERP-RETURN-GUARD-CANCEL-" + entry.getEntryId(), entry.getOrgId(),
                entry.getEntryDate(), data);
    }

    /**
     * 同步取消门禁（动作 20）；仅历史冻结/解冻兼容路径使用。
     *
     * @param entry 退料入库单
     */
    public void cancelGuard(PmProductionReturnEntry entry) {
        OperationGuardCancelRespDto response = requireSuccess(
                remoteWmsOperateService.cancelGuard(prepareGuardCancel(entry)));
        if (response.getOperationId() == null || response.getOperationId().isBlank()) {
            throw invalid(PmErrorCode.RETURN_ENTRY_WMS_GUARD_CANCEL_NO_OPERATION_ID);
        }
    }

    private List<InboundReceiptItemDto> receiptItems(PmProductionReturnEntry entry,
                                                     List<PmProductionReturnEntryProduct> products) {
        LocalDateTime businessTime = businessTime(entry);
        return products.stream().map(product -> {
            InboundReceiptItemDto item = new InboundReceiptItemDto();
            item.setInboundBillProduct(inboundLine(product));
            item.setSourceBillProduct(sourceLine(product));
            item.setPdId(product.getPdId());
            item.setSkuPdId(product.getSkuPdId());
            item.setReceivedQuantity(requiredPositive(product.getEntryCount(), PmErrorCode.RETURN_ENTRY_QUANTITY_NOT_POSITIVE));
            item.setReceiptCategory(RETURN_RECEIPT_CATEGORY);
            item.setBatchResolveMode(InboundBatchResolveMode.INHERIT_OUTBOUND_SHIPMENT.getCode());
            item.setInTransitOffsetQuantity(BigDecimal.ZERO);
            item.setBusinessTime(businessTime);
            return item;
        }).toList();
    }

    /**
     * 稳定业务时间：与请求生效时间同取退料单单据日期，重复组装报文摘要一致；
     * 单据日期缺失属于数据完整性异常，直接拒绝组装，不允许用当前时间兜底。
     *
     * @param entry 退料入库单
     * @return 冻结的业务时间
     */
    private LocalDateTime businessTime(PmProductionReturnEntry entry) {
        if (entry.getEntryDate() == null) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, entry.getBillCode());
        }
        return LocalDateTime.ofInstant(entry.getEntryDate().toInstant(), ZoneId.systemDefault());
    }

    private List<InboundExternalBatchItemDto> externalBatchItems(List<PmProductionReturnEntryProduct> products) {
        return positions(products).stream().map(context -> {
            PmProductionReturnEntryPositionSel position = context.position();
            InboundExternalBatchItemDto item = new InboundExternalBatchItemDto();
            item.setDetailKey(detailKey(position));
            item.setInboundBillProduct(inboundLine(context.product()));
            item.setExternalBatchDraftKey(externalBatchDraftKey(position));
            item.setExternalBatchNo(Objects.toString(position.getSourceExternalBatchNo(), ""));
            item.setProductionDate(position.getSourceProductionDate());
            item.setExpiryDate(position.getSourceExpiryDate());
            item.setExpiryDataStatus(expiryDataStatus(position));
            item.setQuantity(requiredPositive(position.getCount(), PmErrorCode.RETURN_ENTRY_POSITION_QUANTITY_NOT_POSITIVE));
            return item;
        }).toList();
    }

    private List<InboundPositionItemDto> positionItems(PmProductionReturnEntry entry,
                                                        List<PmProductionReturnEntryProduct> products) {
        return positions(products).stream().map(context -> {
            PmProductionReturnEntryPositionSel position = context.position();
            InboundPositionItemDto item = new InboundPositionItemDto();
            item.setDetailKey(detailKey(position));
            item.setWarehouseId(entry.getWarehouseId());
            item.setPositionId(position.getPositionId());
            item.setExternalBatchDraftKey(externalBatchDraftKey(position));
            item.setSystemBatchNo(requiredText(position.getSourceSystemBatchNo(), PmErrorCode.RETURN_ENTRY_SOURCE_SYSTEM_BATCH_NO_REQUIRED));
            item.setSystemBatchType(position.getSourceSystemBatchType());
            item.setSourceReturnableBatchKey(requiredText(position.getSourceReturnableBatchKey(), PmErrorCode.RETURN_ENTRY_SOURCE_BATCH_KEY_REQUIRED));
            item.setSourceWarehouseType(position.getSourceWarehouseType());
            item.setExternalBatchNo(Objects.toString(position.getSourceExternalBatchNo(), ""));
            item.setQuantity(requiredPositive(position.getCount(), PmErrorCode.RETURN_ENTRY_POSITION_QUANTITY_NOT_POSITIVE));
            return item;
        }).toList();
    }

    private List<InboundReceiptReverseItemDto> reverseItems(List<PmProductionReturnEntryProduct> products) {
        return products.stream().map(product -> {
            InboundReceiptReverseItemDto item = new InboundReceiptReverseItemDto();
            item.setInboundBillProduct(inboundLine(product));
            item.setSourceBillProduct(sourceLine(product));
            item.setPdId(product.getPdId());
            item.setSkuPdId(product.getSkuPdId());
            item.setReverseQuantity(requiredPositive(product.getEntryCount(), PmErrorCode.RETURN_ENTRY_REVERSE_QUANTITY_NOT_POSITIVE));
            return item;
        }).toList();
    }

    private List<OperationGuardPrepareItemDto> guardItems(List<PmProductionReturnEntryProduct> products) {
        return products.stream().map(product -> {
            OperationGuardPrepareItemDto item = new OperationGuardPrepareItemDto();
            item.setProtectedBillProduct(protectedLine(product));
            item.setPdId(product.getPdId());
            item.setSkuPdId(product.getSkuPdId());
            item.setGuardedQuantity(requiredPositive(product.getEntryCount(), PmErrorCode.RETURN_ENTRY_GUARD_QUANTITY_NOT_POSITIVE));
            return item;
        }).toList();
    }

    private InboundBillInfoDto inboundBill(PmProductionReturnEntry entry) {
        InboundBillInfoDto bill = new InboundBillInfoDto();
        bill.setInboundBillType(BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue());
        bill.setInboundBillId(entry.getEntryId());
        bill.setInboundBillCode(entry.getBillCode());
        bill.setInboundBillCreatorId(entry.getPreparedBy());
        return bill;
    }

    /**
     * 退料入库单自身的业务单据身份，作为入库与冲销流水的业务单据展示。
     *
     * @param entry 退料入库单
     * @return 业务单据身份（退料入库单）
     */
    private BusinessBillInfoDto returnEntryBill(PmProductionReturnEntry entry) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue());
        bill.setBusinessBillId(entry.getEntryId());
        bill.setBusinessBillCode(entry.getBillCode());
        bill.setBusinessBillCreatorId(entry.getPreparedBy());
        return bill;
    }

    private BusinessBillInfoDto sourceBill(PmProductionReturnEntry entry) {
        BusinessBillInfoDto source = new BusinessBillInfoDto();
        source.setBusinessBillType(entry.getSourceBillType());
        source.setBusinessBillId(entry.getSourceBillId());
        source.setBusinessBillCode(entry.getSourceBillCode());
        source.setBusinessBillCreatorId(entry.getSourceBillPreparedId());
        return source;
    }

    /**
     * 按实际生产、委外责任订单及其供货计划解析销售根；冲销由 WMS 优先继承原流水源头。
     *
     * @param entry 退料入库单
     * @return 源头单据身份
     */
    private OriginSourceBillInfoDto originSourceBill(PmProductionReturnEntry entry) {
        return materialMovementOriginService.responsibility(originSourceBill(sourceBill(entry)), entry.getOrgId());
    }

    /**
     * 按来源业务单据身份复用为源头单据。
     *
     * @param sourceBill 来源业务单据（生产/委外订单身份）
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

    private ProtectedBillInfoDto protectedBill(PmProductionReturnEntry entry) {
        ProtectedBillInfoDto bill = new ProtectedBillInfoDto();
        bill.setProtectedBillType(BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue());
        bill.setProtectedBillId(entry.getEntryId());
        bill.setProtectedBillCode(entry.getBillCode());
        bill.setProtectedBillCreatorId(entry.getPreparedBy());
        return bill;
    }

    private InboundBillProductInfoDto inboundLine(PmProductionReturnEntryProduct product) {
        InboundBillProductInfoDto line = new InboundBillProductInfoDto();
        line.setInboundBillPdId(product.getId());
        line.setLineKey(String.valueOf(product.getId()));
        return line;
    }

    private SourceBillProductInfoDto sourceLine(PmProductionReturnEntryProduct product) {
        SourceBillProductInfoDto line = new SourceBillProductInfoDto();
        line.setSourceBillPdId(product.getSourceMaterialLineId());
        line.setLineKey(String.valueOf(product.getSourceMaterialLineId()));
        return line;
    }

    /**
     * 操作保护接口使用被保护单据行身份，不能把入库行 DTO 直接强转为来源行 DTO。
     */
    private SourceBillProductInfoDto protectedLine(PmProductionReturnEntryProduct product) {
        SourceBillProductInfoDto line = new SourceBillProductInfoDto();
        line.setSourceBillPdId(product.getId());
        line.setLineKey(String.valueOf(product.getId()));
        return line;
    }

    /**
     * 展开产品行与仓位行为确认载荷上下文；仓位行来自服务端加载或刷新后的工作结构。
     */
    private List<PositionContext> positions(List<PmProductionReturnEntryProduct> products) {
        if (CollUtil.isEmpty(products)) {
            throw invalid(PmErrorCode.RETURN_ENTRY_PRODUCTS_EMPTY);
        }
        List<PositionContext> result = products.stream().flatMap(product -> {
            if (CollUtil.isEmpty(product.getFreightSpaceList())) {
                throw invalid(PmErrorCode.RETURN_ENTRY_WMS_POSITION_EMPTY);
            }
            return product.getFreightSpaceList().stream().map(position -> new PositionContext(product, position));
        }).toList();
        if (result.isEmpty()) {
            throw invalid(PmErrorCode.RETURN_ENTRY_WMS_POSITION_EMPTY);
        }
        return result;
    }

    /**
     * 校验确认入库整单回执：回执行按原出库明细展开（行键带 #outbound 支线后缀），
     * 按仓位行汇总后数量必须与请求一致，且每行必须锚定原出库库存明细。
     *
     * @param operationId 期望操作号
     * @param response    WMS 确认回执
     * @param products    本次退料产品行，仓位行取自各产品 freightSpaceList
     */
    public void validateConfirmResponse(String operationId, InboundReceiptConfirmRespDto response,
                                         List<PmProductionReturnEntryProduct> products) {
        validateOperationId(operationId, response.getOperationId());
        Map<String, BigDecimal> requestedByKey = new HashMap<>();
        for (PositionContext context : positions(products)) {
            requestedByKey.merge(detailKey(context.position()), context.position().getCount(), BigDecimal::add);
        }
        if (response.getItems() == null || response.getItems().isEmpty()) {
            throw invalid(PmErrorCode.RETURN_ENTRY_WMS_CONFIRM_ITEMS_INCOMPLETE);
        }
        Map<String, BigDecimal> receivedByKey = new HashMap<>();
        for (InboundReceiptConfirmItemRespDto item : response.getItems()) {
            if (!Integer.valueOf(RETURN_RECEIPT_CATEGORY).equals(item.getReceiptCategory())
                    || item.getInTransitOffsetQuantity() == null
                    || item.getInTransitOffsetQuantity().signum() != 0) {
                throw invalid(PmErrorCode.RETURN_ENTRY_WMS_CONFIRM_RESULT_MISMATCH);
            }
            String baseKey = baseDetailKey(item.getDetailKey());
            if (!requestedByKey.containsKey(baseKey)) {
                throw invalid(PmErrorCode.RETURN_ENTRY_WMS_CONFIRM_UNKNOWN_ITEM);
            }
            if (item.getOriginalOutboundInventoryDetailId() == null
                    || item.getOriginalOutboundInventoryDetailId() <= 0) {
                throw invalid(PmErrorCode.RETURN_ENTRY_WMS_CONFIRM_NO_OUTBOUND_DETAIL);
            }
            receivedByKey.merge(baseKey, item.getReceivedQuantity(), BigDecimal::add);
        }
        if (!receivedByKey.keySet().equals(requestedByKey.keySet())) {
            throw invalid(PmErrorCode.RETURN_ENTRY_WMS_CONFIRM_RESULT_MISMATCH);
        }
        for (Map.Entry<String, BigDecimal> entry : requestedByKey.entrySet()) {
            BigDecimal received = receivedByKey.get(entry.getKey());
            if (received == null || received.compareTo(entry.getValue()) != 0) {
                throw invalid(PmErrorCode.RETURN_ENTRY_WMS_CONFIRM_QUANTITY_MISMATCH);
            }
        }
    }

    private String baseDetailKey(String detailKey) {
        int index = detailKey.indexOf("#outbound:");
        return index < 0 ? detailKey : detailKey.substring(0, index);
    }

    private int expiryDataStatus(PmProductionReturnEntryPositionSel position) {
        if (position.getSourceProductionDate() == null && position.getSourceExpiryDate() == null) {
            return EXPIRY_NOT_APPLICABLE;
        }
        return position.getSourceProductionDate() == null || position.getSourceExpiryDate() == null
                ? EXPIRY_UNKNOWN : EXPIRY_KNOWN;
    }

    private String detailKey(PmProductionReturnEntryPositionSel position) {
        return "RETURN-POS-" + requiredId(position.getPositionSelId(), PmErrorCode.RETURN_ENTRY_POSITION_SEL_ID_REQUIRED);
    }

    private String externalBatchDraftKey(PmProductionReturnEntryPositionSel position) {
        return "RETURN-BATCH-" + requiredId(position.getPositionSelId(), PmErrorCode.RETURN_ENTRY_POSITION_SEL_ID_REQUIRED);
    }

    private <T> WarehouseOperationReqDto<T> operation(String operationId, Long orgId, java.util.Date businessDate,
                                                       T data) {
        if (businessDate == null) {
            // 生效时间与行业务时间同取单据日期，缺失即数据完整性异常，不允许当前时间兜底
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, operationId);
        }
        WarehouseOperationReqDto<T> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId);
        request.setOrgId(orgId);
        request.setEffectiveAt(LocalDateTime.ofInstant(businessDate.toInstant(), ZoneId.systemDefault()));
        request.setData(data);
        return request;
    }

    private String operationId(String existing, String prefix, Long entryId) {
        return existing == null || existing.isBlank() ? prefix + requiredId(entryId, PmErrorCode.RETURN_ENTRY_ENTRY_ID_REQUIRED) : existing;
    }

    private void validateOperationId(String expected, String actual) {
        if (!Objects.equals(expected, actual)) {
            throw invalid(PmErrorCode.RETURN_ENTRY_WMS_OPERATION_ID_MISMATCH);
        }
    }

    private <T> T requireSuccess(BaseResult<T> result) {
        if (result == null) {
            throw invalid(PmErrorCode.RETURN_ENTRY_WMS_RESULT_EMPTY);
        }
        if (!result.isSuccess() || result.getData() == null) {
            throw new ServiceException(new ErrorCodeModel(result.getCode(), result.getMsg()));
        }
        return result.getData();
    }

    private BigDecimal requiredPositive(BigDecimal value, ErrorCodeModel errorCode) {
        if (value == null || value.signum() <= 0) {
            throw invalid(errorCode);
        }
        return value;
    }

    private Long requiredId(Long value, ErrorCodeModel errorCode) {
        if (value == null || value <= 0) {
            throw invalid(errorCode);
        }
        return value;
    }

    private String requiredText(String value, ErrorCodeModel errorCode) {
        if (value == null || value.isBlank()) {
            throw invalid(errorCode);
        }
        return value;
    }

    private ServiceException invalid(ErrorCodeModel errorCode) {
        return new ServiceException(errorCode);
    }

    private record PositionContext(PmProductionReturnEntryProduct product,
                                   PmProductionReturnEntryPositionSel position) {
    }
}
