package com.huake.erp.wms.service.wms;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.dao.BizSaleReturnOrderMapper;
import com.huake.erp.business.entity.BizSaleReturnOrder;
import com.huake.erp.business.service.BizSaleReturnBatchService;
import com.huake.erp.business.service.BizSaleReturnBatchService.SaleReturnSourceContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.ErrorCodeModel;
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
import com.huake.erp.wms.api.dto.ReturnInboundContextDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.enums.InboundBatchResolveMode;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.entity.WmsSaleReturnEntryPositionSel;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 销售退货入库的 WMS 请求组装与回执校验器。
 *
 * <p>销售退货使用实收类别 4，不形成或冲减在途；由 WMS 按销售订单及售后出运支线的
 * 实际出库明细执行先出先退，并继承原系统批次和外部批次。确认入库请求在审核事务内
 * 组装冻结后交 Saga 派发，本类不再直接调用 WMS。</p>
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Service
public class WmsSaleReturnEntryRemoteService {

    private static final int RETURN_RECEIPT_CATEGORY = 4;
    private static final int EXPIRY_NOT_APPLICABLE = 0;
    private static final int EXPIRY_KNOWN = 1;
    private static final int EXPIRY_UNKNOWN = 2;

    @Resource
    private InventorySkuSnapshotAssembler inventorySkuSnapshotAssembler;
    @Resource
    private BizSaleReturnOrderMapper saleReturnOrderMapper;
    @Resource
    private BizSaleReturnBatchService saleReturnBatchService;

    /**
     * 构建销售退货确认入库请求；仅组装与校验，不调用 WMS。
     *
     * <p>操作号取入库单已保存的 {@code wmsInboundOperationId}，由 Saga 按该键冻结与重试。</p>
     *
     * @param entry    销售退货入库单
     * @param products 本次实际入库产品行
     * @return 确认入库（动作 3）请求
     */
    public WarehouseOperationReqDto<InboundReceiptConfirmReqDto> prepareConfirm(WmsSaleReturnEntry entry,
                                                                                List<WmsSaleReturnEntryProduct> products) {
        requireProducts(products);
        // 退货入库链路的源头单据=最初的销售订单（内销/出口），一次装载退货单后同时供源头身份与来源上下文使用
        BizSaleReturnOrder saleReturnOrder = saleReturnOrderMapper.selectById(entry.getSourceBillId());
        if (saleReturnOrder == null) {
            throw invalid("销售退货单不存在");
        }
        InboundReceiptConfirmReqDto data = new InboundReceiptConfirmReqDto();
        data.setInboundBill(inboundBill(entry));
        // 退货入库流水的业务单据展示销售退货单自身；先出先退匹配走 returnInboundContext
        data.setSourceBill(saleReturnBill(saleReturnOrder));
        // 源头单据可空附加字段：源头销售订单身份任何环节缺失时为 null，由 WMS 按空处理
        data.setOriginSourceBill(saleReturnBatchService.originSaleOrder(saleReturnOrder));
        data.setReceiptItems(receiptItems(entry, products));
        data.setExternalBatchItems(externalBatchItems(products));
        data.setPositionItems(positionItems(entry, products));
        data.setReturnInboundContext(returnContext(saleReturnOrder, products));
        data.setSkuSnapshotItems(inventorySkuSnapshotAssembler.assemble(entry.getOrgId(),
                products.stream().map(WmsSaleReturnEntryProduct::getSkuPdId).toList()));
        String operationId = requiredText(entry.getWmsInboundOperationId(), "销售退货确认入库操作号未保存");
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

    private List<InboundReceiptItemDto> receiptItems(WmsSaleReturnEntry entry,
                                                     List<WmsSaleReturnEntryProduct> products) {
        LocalDateTime businessTime = businessTime(entry);
        return products.stream().map(product -> {
            InboundReceiptItemDto item = new InboundReceiptItemDto();
            item.setInboundBillProduct(inboundLine(product));
            item.setSourceBillProduct(null);
            item.setPdId(product.getPdId());
            item.setSkuPdId(product.getSkuPdId());
            item.setReceivedQuantity(requiredPositive(product.getWarehouseEntryCount(), "退货入库数量必须大于0"));
            item.setReceiptCategory(RETURN_RECEIPT_CATEGORY);
            item.setBatchResolveMode(InboundBatchResolveMode.INHERIT_OUTBOUND_SHIPMENT.getCode());
            item.setInTransitOffsetQuantity(BigDecimal.ZERO);
            item.setBusinessTime(businessTime);
            return item;
        }).toList();
    }

    /**
     * 稳定业务时间：与请求生效时间同取退货入库单单据日期，重复组装报文摘要一致；
     * 单据日期缺失属于数据完整性异常，直接拒绝组装，不允许用当前时间兜底。
     *
     * @param entry 销售退货入库单
     * @return 冻结的业务时间
     */
    private LocalDateTime businessTime(WmsSaleReturnEntry entry) {
        if (entry.getEntryDate() == null) {
            throw invalid("销售退货入库单单据日期不能为空");
        }
        return LocalDateTime.ofInstant(entry.getEntryDate().toInstant(), ZoneId.systemDefault());
    }

    private List<InboundExternalBatchItemDto> externalBatchItems(List<WmsSaleReturnEntryProduct> products) {
        return positions(products).stream().map(context -> {
            WmsSaleReturnEntryProduct product = context.product();
            WmsSaleReturnEntryPositionSel position = context.position();
            InboundExternalBatchItemDto item = new InboundExternalBatchItemDto();
            item.setDetailKey(detailKey(position));
            item.setInboundBillProduct(inboundLine(product));
            item.setExternalBatchDraftKey(externalBatchDraftKey(position));
            item.setExternalBatchNo(Objects.toString(product.getSourceExternalBatchNo(), ""));
            item.setProductionDate(product.getSourceProductionDate());
            item.setExpiryDate(product.getSourceExpiryDate());
            item.setExpiryDataStatus(expiryDataStatus(product));
            item.setQuantity(requiredPositive(position.getCount(), "退货入库仓位数量必须大于0"));
            return item;
        }).toList();
    }

    private List<InboundPositionItemDto> positionItems(WmsSaleReturnEntry entry,
                                                        List<WmsSaleReturnEntryProduct> products) {
        return positions(products).stream().map(context -> {
            WmsSaleReturnEntryProduct product = context.product();
            WmsSaleReturnEntryPositionSel position = context.position();
            InboundPositionItemDto item = new InboundPositionItemDto();
            item.setDetailKey(detailKey(position));
            item.setWarehouseId(entry.getWarehouseId());
            item.setPositionId(position.getPositionId());
            item.setExternalBatchDraftKey(externalBatchDraftKey(position));
            item.setSystemBatchNo(requiredText(product.getSourceSystemBatchNo(), "销售退货来源系统批次不能为空"));
            item.setSystemBatchType(product.getSourceSystemBatchType());
            // 历史退货入库单（批次功能上线前创建）无 sourceReturnableBatchKey（新批次链路稳定键），
            // 该键在 WMS 侧仅作分组/透传（分摊按 systemBatchNo+SKU+外部批次解析），允许为空；
            // 非空校验保留给 sourceSystemBatchNo（分摊解析的真实过滤键）
            item.setSourceReturnableBatchKey(product.getSourceReturnableBatchKey());
            item.setExternalBatchNo(Objects.toString(product.getSourceExternalBatchNo(), ""));
            item.setQuantity(requiredPositive(position.getCount(), "退货入库仓位数量必须大于0"));
            return item;
        }).toList();
    }

    private ReturnInboundContextDto returnContext(BizSaleReturnOrder saleReturnOrder,
                                                  List<WmsSaleReturnEntryProduct> products) {
        Map<String, SaleReturnSourceContext> contexts = products.stream().collect(Collectors.toMap(
                product -> product.getPdId() + ":" + product.getSkuPdId(),
                product -> saleReturnBatchService.sourceContext(saleReturnOrder,
                        product.getPdId(), product.getSkuPdId()),
                (left, right) -> left));
        SaleReturnSourceContext first = contexts.values().stream().findFirst()
                .orElseThrow(() -> invalid("销售退货入库产品不能为空"));
        ReturnInboundContextDto context = new ReturnInboundContextDto();
        context.setSaleType(first.saleType());
        context.setSaleId(first.saleId());
        context.setCurrentSourceAfterSalesOrderId(first.excludedAfterSalesId());
        context.setSourceScopes(contexts.values().stream()
                .flatMap(item -> item.sourceScopes().stream())
                .collect(Collectors.toMap(scope -> scope.getBusinessBillType() + ":" + scope.getBusinessBillId()
                                + ":" + scope.getBusinessLineId() + ":" + scope.getPdId() + ":" + scope.getSkuPdId(),
                        Function.identity(), (left, right) -> left))
                .values().stream().toList());
        return context;
    }

    private List<PositionContext> positions(List<WmsSaleReturnEntryProduct> products) {
        if (CollUtil.isEmpty(products)) {
            throw invalid("销售退货入库产品不能为空");
        }
        List<PositionContext> result = products.stream().flatMap(product -> {
            if (CollUtil.isEmpty(product.getPositionSelList())) {
                throw invalid("销售退货产品缺少目标仓位明细");
            }
            return product.getPositionSelList().stream().map(position -> new PositionContext(product, position));
        }).toList();
        if (result.isEmpty()) {
            throw invalid("销售退货入库缺少目标仓位明细");
        }
        return result;
    }

    /**
     * 校验确认入库整单回执：回执行按原出库明细展开（行键带 #outbound 支线后缀），
     * 按仓位行汇总后数量必须与请求一致，且每行必须锚定原出库库存明细。
     *
     * @param operationId 期望操作号
     * @param response    WMS 确认回执
     * @param products    本次实际入库产品行
     */
    public void validateConfirmResponse(String operationId, InboundReceiptConfirmRespDto response,
                                         List<WmsSaleReturnEntryProduct> products) {
        validateOperationId(operationId, response.getOperationId());
        Map<String, BigDecimal> requestedByKey = new HashMap<>();
        for (PositionContext context : positions(products)) {
            requestedByKey.merge(detailKey(context.position()), context.position().getCount(), BigDecimal::add);
        }
        if (response.getItems() == null || response.getItems().isEmpty()) {
            throw invalid("WMS销售退货确认入库返回明细不完整");
        }
        Map<String, BigDecimal> receivedByKey = new HashMap<>();
        for (InboundReceiptConfirmItemRespDto item : response.getItems()) {
            if (!Integer.valueOf(RETURN_RECEIPT_CATEGORY).equals(item.getReceiptCategory())
                    || item.getInTransitOffsetQuantity() == null
                    || item.getInTransitOffsetQuantity().signum() != 0
                    || item.getOriginalOutboundInventoryDetailId() == null
                    || item.getOriginalOutboundInventoryDetailId() <= 0) {
                throw invalid("WMS销售退货确认入库返回结果与请求不一致");
            }
            String baseKey = baseDetailKey(item.getDetailKey());
            if (!requestedByKey.containsKey(baseKey)) {
                throw invalid("WMS销售退货确认入库返回了未知明细");
            }
            receivedByKey.merge(baseKey, item.getReceivedQuantity(), BigDecimal::add);
        }
        if (!receivedByKey.keySet().equals(requestedByKey.keySet())) {
            throw invalid("WMS销售退货确认入库返回明细与请求不一致");
        }
        for (Map.Entry<String, BigDecimal> entry : requestedByKey.entrySet()) {
            BigDecimal received = receivedByKey.get(entry.getKey());
            if (received == null || received.compareTo(entry.getValue()) != 0) {
                throw invalid("WMS销售退货确认入库数量与请求不一致");
            }
        }
    }

    private String baseDetailKey(String detailKey) {
        int index = detailKey.indexOf("#outbound:");
        return index < 0 ? detailKey : detailKey.substring(0, index);
    }

    private int expiryDataStatus(WmsSaleReturnEntryProduct product) {
        if (product.getSourceProductionDate() == null && product.getSourceExpiryDate() == null) {
            return EXPIRY_NOT_APPLICABLE;
        }
        return product.getSourceProductionDate() == null || product.getSourceExpiryDate() == null
                ? EXPIRY_UNKNOWN : EXPIRY_KNOWN;
    }

    private InboundBillInfoDto inboundBill(WmsSaleReturnEntry entry) {
        InboundBillInfoDto bill = new InboundBillInfoDto();
        bill.setInboundBillType(BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue());
        bill.setInboundBillId(entry.getEntryId());
        bill.setInboundBillCode(entry.getBillCode());
        bill.setInboundBillCreatorId(entry.getPreparedBy());
        return bill;
    }

    /**
     * 销售退货单自身的业务单据身份，作为退货入库流水的业务单据展示。
     *
     * @param saleReturnOrder 销售退货单
     * @return 业务单据身份（销售退货单）
     */
    private BusinessBillInfoDto saleReturnBill(BizSaleReturnOrder saleReturnOrder) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue());
        bill.setBusinessBillId(saleReturnOrder.getId());
        bill.setBusinessBillCode(saleReturnOrder.getBillCode());
        bill.setBusinessBillCreatorId(saleReturnOrder.getCreateBy());
        return bill;
    }

    private InboundBillProductInfoDto inboundLine(WmsSaleReturnEntryProduct product) {
        InboundBillProductInfoDto line = new InboundBillProductInfoDto();
        line.setInboundBillPdId(product.getId());
        line.setLineKey(String.valueOf(product.getId()));
        return line;
    }

    private String detailKey(WmsSaleReturnEntryPositionSel position) {
        return "SALE-RETURN-POS-" + requiredId(position.getPositionSelId(), "退货入库仓位明细ID不能为空");
    }

    private String externalBatchDraftKey(WmsSaleReturnEntryPositionSel position) {
        return "SALE-RETURN-BATCH-" + requiredId(position.getPositionSelId(), "退货入库仓位明细ID不能为空");
    }

    private <T> WarehouseOperationReqDto<T> operation(String operationId, Long orgId, java.util.Date businessDate,
                                                       T data) {
        if (businessDate == null) {
            // 生效时间与行业务时间同取单据日期，缺失即数据完整性异常，不允许当前时间兜底
            throw invalid("销售退货入库单单据日期不能为空");
        }
        WarehouseOperationReqDto<T> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId);
        request.setOrgId(orgId);
        request.setEffectiveAt(LocalDateTime.ofInstant(businessDate.toInstant(), ZoneId.systemDefault()));
        request.setData(data);
        return request;
    }

    private void validateOperationId(String expected, String actual) {
        if (!Objects.equals(expected, actual)) {
            throw invalid("WMS返回操作号不一致");
        }
    }

    private void requireProducts(List<WmsSaleReturnEntryProduct> products) {
        if (CollUtil.isEmpty(products)) {
            throw invalid("销售退货入库产品不能为空");
        }
    }

    private BigDecimal requiredPositive(BigDecimal value, String message) {
        if (value == null || value.signum() <= 0) {
            throw invalid(message);
        }
        return value;
    }

    private Long requiredId(Long value, String message) {
        if (value == null || value <= 0) {
            throw invalid(message);
        }
        return value;
    }

    private String requiredText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw invalid(message);
        }
        return value;
    }

    private ServiceException invalid(String message) {
        return new ServiceException(new ErrorCodeModel(500, message));
    }

    private record PositionContext(WmsSaleReturnEntryProduct product,
                                   WmsSaleReturnEntryPositionSel position) {
    }
}
