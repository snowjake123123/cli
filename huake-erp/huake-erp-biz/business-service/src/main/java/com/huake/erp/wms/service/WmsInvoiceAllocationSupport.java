package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSpu;
import com.huake.erp.business.enums.BizOrderRelateTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.BizAfterSalesOrderProductSpuService;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.resp.BizSaleOrderProductAmountVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.api.dto.AllocatedInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.api.dto.AllocationCancelItemDto;
import com.huake.erp.wms.api.dto.AllocationCancelReqDto;
import com.huake.erp.wms.api.dto.AllocationCancelRespDto;
import com.huake.erp.wms.api.dto.AllocationRecommendItemRespDto;
import com.huake.erp.wms.api.dto.AllocationRecommendRespDto;
import com.huake.erp.wms.api.dto.AllocationSaveItemRespDto;
import com.huake.erp.wms.api.dto.AllocationSaveRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.CostContextDto;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.DirectAllocatePickAndOutboundItemDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryQueryItemDto;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryRespDto;
import com.huake.erp.wms.api.dto.InventoryOwnershipChangeRespDto;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.api.dto.PickCancelItemDto;
import com.huake.erp.wms.api.dto.PickCancelItemRespDto;
import com.huake.erp.wms.api.dto.PickCancelReqDto;
import com.huake.erp.wms.api.dto.PickCancelRespDto;
import com.huake.erp.wms.api.dto.PickConfirmItemDto;
import com.huake.erp.wms.api.dto.PickConfirmReqDto;
import com.huake.erp.wms.api.dto.PickingOriginRespDto;
import com.huake.erp.wms.api.dto.RelatedOrderInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.dto.SalesInventoryRevokeRespDto;
import com.huake.erp.wms.api.dto.ShipmentConfirmItemDto;
import com.huake.erp.wms.api.dto.ShipmentConfirmReqDto;
import com.huake.erp.wms.api.dto.ShipmentReverseItemDto;
import com.huake.erp.wms.api.dto.ShipmentReverseItemRespDto;
import com.huake.erp.wms.api.dto.ShipmentReverseReqDto;
import com.huake.erp.wms.api.dto.ShipmentReverseRespDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.feign.RemoteWmsOperateService;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.entity.WmsPackingProductSkuInfo;
import com.huake.erp.wms.internal.model.InvoiceOutboundSagaContext;
import com.huake.erp.wms.internal.model.InvoiceOutboundShipmentPlan;
import com.huake.erp.wms.internal.model.InvoiceRevokeSagaContext;
import com.huake.erp.wms.internal.model.InvoiceStockUpBucket;
import com.huake.erp.wms.service.inv.WmsCostResultSyncService;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.service.inv.WmsInventoryCostOrchestrationService;
import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostEventCommand;
import com.huake.erp.wms.service.inv.model.CostEventType;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import com.huake.erp.wms.service.inv.model.CostLineResult;
import com.huake.erp.wms.service.inv.model.CostSettlementResult;
import com.huake.erp.wms.vo.resp.WmsPackingAllocationCheckRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 出运计划库存分配、成本和逆向操作支持组件。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Component
@Slf4j
public class WmsInvoiceAllocationSupport {

    private static final int CANCEL_REASON_CODE = 1;
    private static final String PROHIBIT_EXPIRED_INVENTORY_PARAM = "IS_ENABLED_PROHIBIT_EXPIRED_INVENTORY";

    @Resource
    private RemoteWmsOperateService remoteWmsOperateService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsInvoiceBaseMapper wmsInvoiceBaseMapper;
    @Resource
    private WmsPackingBaseService wmsPackingBaseService;
    @Resource
    private WmsPackingProductService wmsPackingProductService;
    @Resource
    private WmsPackingProductSkuService wmsPackingProductSkuService;
    @Resource
    private WmsOutboundDeliveryBaseService wmsOutboundDeliveryBaseService;
    @Resource
    private WmsOutboundDeliveryProductService wmsOutboundDeliveryProductService;
    @Resource
    private WmsOutboundDeliveryProductSkuService wmsOutboundDeliveryProductSkuService;
    @Resource
    private WmsInvoiceProductService wmsInvoiceProductService;
    @Resource
    private BizDomesticOrderProductService bizDomesticOrderProductService;
    @Resource
    private BizExportOrderProductService bizExportOrderProductService;
    @Resource
    private BizAfterSalesOrderProductSpuService bizAfterSalesOrderProductSpuService;
    @Resource
    private BizAfterSalesOrderService bizAfterSalesOrderService;
    @Resource
    private SysParamSettingService paramSettingService;
    @Resource
    private WmsInventoryCostOrchestrationService costOrchestrationService;
    @Resource
    private WmsCostResultSyncService costResultSyncService;
    @Resource
    private WmsTakeStockBillService takeStockBillService;
    @Resource
    private InvoicePickingRevokePlanner pickingRevokePlanner;

    public <T> T requireRemoteData(BaseResult<T> result) {
        if (result == null || !result.isSuccess()) {
            if (result != null) {
                throw new ServiceException(result.errorCode(), result.getArgs());
            }
            // 远程调用无响应（result 为 null），无法定位单据
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        if (result.getData() == null) {
            // 远程调用成功但响应体数据为空
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        return result.getData();
    }

    public <T> WarehouseOperationReqDto<T> operation(String operationId, Long orgId,
                                                     LocalDateTime effectiveAt, T data) {
        if (effectiveAt == null) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, operationId);
        }
        WarehouseOperationReqDto<T> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId);
        request.setOrgId(orgId);
        request.setEffectiveAt(effectiveAt);
        request.setData(data);
        return request;
    }

    /**
     * 毫秒时间戳转业务时间，空值时拒绝登记。
     *
     * @param epochMillis 毫秒时间戳
     * @param billRef     当前上下文单据编号或 ID，用于错误定位
     * @return 业务时间
     */
    private LocalDateTime effectiveAt(Long epochMillis, Object billRef) {
        if (epochMillis == null) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, billRef);
        }
        return LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(epochMillis),
                java.time.ZoneId.of("Asia/Shanghai"));
    }

    /**
     * 日期转业务时间，空值时拒绝登记。
     *
     * @param time    日期
     * @param billRef 当前上下文单据编号或 ID，用于错误定位
     * @return 业务时间
     */
    private LocalDateTime effectiveAt(java.util.Date time, Object billRef) {
        if (time == null) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, billRef);
        }
        return LocalDateTime.ofInstant(time.toInstant(), java.time.ZoneId.of("Asia/Shanghai"));
    }

    public ReservationBillInfoDto reservationBill(WmsInvoiceBase base) {
        ReservationBillInfoDto bill = new ReservationBillInfoDto();
        bill.setReservationBillType(base.getSourceOrderType());
        bill.setReservationBillId(base.getSourceOrderId());
        bill.setReservationBillCode(base.getSourceOrderCode());
        bill.setReservationBillCreatorId(base.getSourceCreateBy());
        // 源头单据随占用单据下发：售后链路穿透到源销售订单，WMS 流水 origin_source_bill 按此落库，
        // 未穿透场景（内销/出口自身、赠品）返回 null 由 WMS 按业务单据兜底，行为不变
        bill.setOriginSourceBill(toOriginSourceBill(base));
        return bill;
    }

    public ExecutionBillInfoDto executionBill(Integer type, Long id, String code, Long creatorId) {
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(type);
        bill.setExecutionBillId(id);
        bill.setExecutionBillCode(code);
        bill.setExecutionBillCreatorId(creatorId);
        return bill;
    }

    /**
     * 解析源单身份在销售订单域的归属键。
     *
     * <p>源单为内销/出口订单时键即 sourceOrderId，产品行携带的销售订单号与其一致；
     * 源单为售后服务单（补发链路）时，出运/拣配/出库产品行携带的销售订单号是转单
     * 穿透记录的原销售订单（出运计划单头 saleId），占用单据仍以售后单身份落 WMS。
     * 身份键切换为原销售订单，保证产品行按 saleOrderId 检索身份时命中；占用四元组
     * 不受影响，仍取 sourceBase 自身的 source* 字段。</p>
     *
     * @param sourceBase 子单源单（销售/售后订单）
     * @return 销售订单域身份键
     */
    public Long orderIdentityKey(WmsInvoiceBase sourceBase) {
        if (Objects.equals(sourceBase.getSourceOrderType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())
                && JHLongUtil.isNotNullOrZero(sourceBase.getSaleId())) {
            return sourceBase.getSaleId();
        }
        return sourceBase.getSourceOrderId();
    }

    /**
     * 解析销售订单所属的源单上下文：合并单返回该订单对应的子单（占用身份载体），普通单返回自身。
     *
     * @param invoice    出运计划单（合并场景为母单）
     * @param saleOrderId 产品行所属销售订单 ID
     * @return 对应子单；订单不属于本出运链路时返回 null
     */
    public WmsInvoiceBase sourceBaseOf(WmsInvoiceBase invoice, Long saleOrderId) {
        for (WmsInvoiceBase sourceBase : mergeSourceBases(invoice)) {
            if (Objects.equals(orderIdentityKey(sourceBase), saleOrderId)) {
                return sourceBase;
            }
        }
        return null;
    }

    /**
     * 构造出运计划单维度的分配执行单据（销售/售后线分配锚点统一口径）。
     */
    public ExecutionBillInfoDto invoiceExecutionBill(WmsInvoiceBase invoice) {
        return executionBill(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), invoice.getInvoiceId(),
                invoice.getBillCode(), invoice.getCreateBy());
    }

    public ReservationBillProductInfoDto reservationProduct(WmsInvoiceService.AllocationLine line) {
        ReservationBillProductInfoDto product = new ReservationBillProductInfoDto();
        product.setReservationBillPdId(line.sourceProductId());
        product.setLineKey(line.lineKey());
        return product;
    }

    public ExecutionBillProductInfoDto executionProduct(WmsInvoiceService.AllocationLine line) {
        ExecutionBillProductInfoDto product = new ExecutionBillProductInfoDto();
        product.setExecutionBillPdId(line.executionProductId());
        product.setLineKey(line.lineKey());
        return product;
    }

    public RelatedOrderInfoDto relatedOrder(WmsInvoiceBase base, WmsInvoiceService.AllocationLine line) {
        RelatedOrderInfoDto order = new RelatedOrderInfoDto();
        order.setRelatedOrderType(base.getSourceOrderType());
        order.setRelatedOrderId(base.getSourceOrderId());
        order.setRelatedOrderLineId(line.sourceProductId());
        order.setRelatedOrderCode(base.getSourceOrderCode());
        order.setRelatedOrderCreatorId(base.getSourceCreateBy());
        return order;
    }

    /**
     * 组装直发分配、拣货并出库的冻结明细。
     *
     * @param base 出运计划单
     * @param line 本次直发分配行
     * @return 动作 39 请求明细
     */
    public DirectAllocatePickAndOutboundItemDto directCompositeItem(
            WmsInvoiceBase base, WmsInvoiceService.AllocationLine line) {
        DirectAllocatePickAndOutboundItemDto item = new DirectAllocatePickAndOutboundItemDto();
        item.setReservationBillProduct(reservationProduct(line));
        ExecutionBillProductInfoDto execution = new ExecutionBillProductInfoDto();
        execution.setExecutionBillPdId(line.outboundProductId());
        execution.setLineKey(line.lineKey());
        item.setExecutionBillProduct(execution);
        item.setAllocationExecutionBillProduct(executionProduct(line));
        item.setRelatedOrder(relatedOrder(base, line));
        item.setPdId(line.pdId());
        item.setSkuPdId(line.skuPdId());
        item.setStockUpType(line.stockUpType());
        item.setQuantity(line.quantity());
        return item;
    }

    public Map<String, WmsInvoiceService.AllocationLine> lineMap(
            List<WmsInvoiceService.AllocationLine> lines) {
        Map<String, WmsInvoiceService.AllocationLine> result = new HashMap<>();
        for (WmsInvoiceService.AllocationLine line : lines) {
            if (result.put(line.lineKey(), line) != null) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, line.lineKey());
            }
        }
        return result;
    }

    public void validateRecommendation(AllocationRecommendRespDto result,
                                       List<WmsInvoiceService.AllocationLine> lines) {
        Map<String, WmsInvoiceService.AllocationLine> expected = lineMap(lines);
        if (result == null || result.getItems() == null) {
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        if (result.getItems().size() != expected.size()) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH, expected.size(),
                    result.getItems().size());
        }
        Set<String> returned = new HashSet<>();
        for (AllocationRecommendItemRespDto item : result.getItems()) {
            WmsInvoiceService.AllocationLine line = expected.get(item.getLineKey());
            if (line == null || !returned.add(item.getLineKey())) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, item.getLineKey());
            }
            if (item.getRecommendedQuantity() == null
                    || item.getRecommendedQuantity().compareTo(line.quantity()) != 0) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH, item.getLineKey(),
                        line.quantity(), item.getRecommendedQuantity());
            }
            if (CollUtil.isEmpty(item.getAllocationItems())) {
                throw new ServiceException(WmsErrorCode.WMS_COMMITMENT_SUMMARY_INVALID, item.getLineKey());
            }
        }
    }

    public void validateAllocationResult(AllocationSaveRespDto result, String operationId,
                                         List<WmsInvoiceService.AllocationLine> lines) {
        validateResult(result == null ? null : result.getOperationId(), result == null ? null : result.getItems(),
                operationId, lines);
        result.getItems().forEach(item -> {
            if (item.getAllocatedQuantity() == null
                    || item.getAllocatedQuantity().compareTo(find(lines, item.getLineKey()).quantity()) != 0) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH, item.getLineKey(),
                        find(lines, item.getLineKey()).quantity(), item.getAllocatedQuantity());
            }
            if (item.getUnallocatedQuantity() != null && item.getUnallocatedQuantity().signum() != 0) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH, item.getLineKey(),
                        BigDecimal.ZERO, item.getUnallocatedQuantity());
            }
        });
    }

    private WmsInvoiceService.AllocationLine find(List<WmsInvoiceService.AllocationLine> lines, String key) {
        WmsInvoiceService.AllocationLine line = lineMap(lines).get(key);
        if (line == null) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, key);
        }
        return line;
    }

    private void validateResult(String actualOperationId, List<AllocationSaveItemRespDto> items, String operationId,
                                List<WmsInvoiceService.AllocationLine> lines) {
        if (!Objects.equals(operationId, actualOperationId)) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_OPERATION_MISMATCH, operationId,
                    actualOperationId);
        }
        if (items == null || items.size() != lines.size()) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH, lines.size(),
                    items == null ? 0 : items.size());
        }
        Set<String> keys = new HashSet<>();
        Map<String, WmsInvoiceService.AllocationLine> expected = lineMap(lines);
        for (AllocationSaveItemRespDto item : items) {
            String key = item == null ? null : item.getLineKey();
            if (!keys.add(key) || !expected.containsKey(key)) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, key);
            }
        }
    }

    /**
     * 生成出运计划库存动作的稳定操作号。
     *
     * @param branch 业务动作分支
     * @param executionId 执行单据 ID
     * @return 稳定操作号
     */
    public String operationId(String branch, Long executionId) {
        return "ERP-WMS-INVOICE-" + branch + "-" + executionId;
    }

    /**
     * 读取登记动作 39 时使用的成本核算方法，固化到 WMS 请求中。
     *
     * @param orgId 组织 ID
     * @return 成本方法：0 移动加权，1 FIFO
     */
    public Integer costMethod(Long orgId) {
        Boolean fifo = paramSettingService.getBooleanValue(SysParamKeyEnum.COST_CAL_TYPE, orgId);
        return Boolean.TRUE.equals(fifo) ? 1 : 0;
    }

    /**
     * 出运产品 SKU 的分配身份键。
     *
     * @param pdId    产品id
     * @param skuPdId SKU产品id
     * @param saleId  销售订单id
     * @param saleType 销售订单类型
     * @return 产品SKU键
     */
    public String productSkuKey(Long pdId, Long skuPdId, Long saleId, Integer saleType) {
        return saleType + ":" + saleId + ":" + pdId + ":" + skuPdId;
    }

    /**
     * 收集出运单上有量的备货桶。
     *
     * <p>同一产品+SKU 允许同时存在库存、采购等不同备货方式；计划数量、直发和非直发均为 0 的行不参与分配。</p>
     *
     * @param products 出运计划产品
     * @param invoice 出运计划上下文
     * @return 产品SKU到有量备货桶
     */
    public Map<String, List<InvoiceStockUpBucket>> stockUpBucketsByProduct(
            WmsInvoiceBase invoice, List<WmsInvoiceProduct> products) {
        return stockUpBucketsByProduct(invoice, products, sourceProductsByOrder(invoice));
    }

    /**
     * 收集出运单上有量的备货桶，复用调用方已查询的源单产品映射。
     *
     * @param products 出运计划产品
     * @param invoice 出运计划上下文
     * @param sourceProductsByOrder 源单产品映射按销售订单隔离：订单 ID 到 pdId 与源单产品行 ID 的映射
     * @return 产品SKU到有量备货桶
     */
    public Map<String, List<InvoiceStockUpBucket>> stockUpBucketsByProduct(
            WmsInvoiceBase invoice, List<WmsInvoiceProduct> products,
            Map<Long, Map<Long, Long>> sourceProductsByOrder) {
        Map<String, LinkedHashMap<Integer, InvoiceStockUpBucket>> grouped = new LinkedHashMap<>();
        Map<String, Map<String, InventoryCommitmentSummaryRespDto>> mixedCommitments =
                mixedCommitmentSummaries(invoice, products, sourceProductsByOrder);
        for (WmsInvoiceProduct product : products) {
            if (CollUtil.isEmpty(product.getSkuList()) || product.getPdId() == null) {
                continue;
            }
            for (WmsInvoiceProductSku sku : product.getSkuList()) {
                if (sku.getSkuPdId() == null || !hasAllocationQuantity(sku)) {
                    continue;
                }
                String key = productSkuKey(product.getPdId(), sku.getSkuPdId(), product.getSaleId(),
                        product.getSaleType());
                addBuckets(grouped, key, sku, mixedCommitments.get(key));
            }
        }
        Map<String, List<InvoiceStockUpBucket>> result = new LinkedHashMap<>();
        grouped.forEach((key, buckets) -> result.put(key, List.copyOf(buckets.values())));
        return result;
    }

    public WmsPackingAllocationCheckRespVo checkPackingAllocation(Long packingId) {
        return allocationCheck(loadPackingAllocationContext(packingId));
    }

    /**
     * 出库通知提交前校验拣配来源分配仓库不存在活动盘点保护。
     *
     * <p>仅拣配包装单来源需要校验：分配仓库随拣配分配事实落在 WMS，按出库单反查
     * 拣配单→出运计划单后用与出库计划相同的分配查询锚取仓库集合。 </p>
     *
     * @param outbound 出库通知单
     */
    public void checkOutboundSourceStocktakeGuard(WmsOutboundDeliveryBase outbound) {
        if (!Objects.equals(outbound.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
            return;
        }
        WmsPackingBase packing = wmsPackingBaseService.getById(outbound.getSourceBillId());
        WmsInvoiceBase invoice = packing == null ? null
                : wmsInvoiceBaseMapper.selectById(packing.getSourceOrderId());
        if (packing == null || invoice == null) {
            return;
        }
        // 查询锚与出库计划一致：占用=各销售订单源单，执行=出运计划单
        List<WmsInvoiceProduct> invoiceProducts = wmsInvoiceProductService.queryByOrderId(invoice.getInvoiceId());
        AllocatedInventoryBatchQueryReqDto query = new AllocatedInventoryBatchQueryReqDto();
        query.setOrgId(outbound.getOrgId());
        query.setSourceBills(orderSourceIdentities(invoice, invoiceProducts).values().stream()
                .map(identity -> toSourceBill(identity.sourceBase())).collect(Collectors.toList()));
        query.setExecutionBill(executionBill(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(),
                invoice.getInvoiceId(), invoice.getBillCode(), invoice.getCreateBy()));
        takeStockBillService.checkWarehousesForOutbound(
                wmsInvRemoteQueryService.allocatedInventoryBatchQuery(query).stream()
                        .map(AllocatedInventoryRespDto::getWarehouseId).filter(Objects::nonNull)
                        .collect(Collectors.toSet()));
    }

    /**
     * 构造拣配包装单整单动作 7 请求。
     *
     * <p>本方法只校验并冻结全部产品、SKU 和分配行，不调用 WMS。一个拣配单只产生一个
     * operationId 和一个完整批量请求，避免按明细拆派发。</p>
     *
     * @param packingId 拣配包装单 ID
     * @return 已冻结的整单确认拣货请求
     */
    public List<WarehouseOperationReqDto<PickConfirmReqDto>> buildPackingPickRequests(Long packingId) {
        PackingAllocationContext context = loadPackingAllocationContext(packingId);
        validatePackingExpiredAllocations(context);
        WmsPackingAllocationCheckRespVo check = allocationCheck(context);
        if (!Boolean.TRUE.equals(check.getSufficient())) {
            String skuCodes = check.getShortageItems().stream()
                    .map(WmsPackingAllocationCheckRespVo.ShortageItem::getSkuPdCode)
                    .filter(Objects::nonNull).distinct().collect(Collectors.joining(","));
            throw new ServiceException(WmsErrorCode.PACKING_ALLOCATION_INSUFFICIENT, skuCodes);
        }
        List<PackingPickLine> pickLines = packingPickLines(context);
        if (pickLines.isEmpty()) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packingId);
        }
        // 按销售订单拆分确认拣货请求：合并单每单各自占用身份与幂等操作号，流水一张拣配单 N 条
        Map<Long, List<PackingPickLine>> linesByOrder = new LinkedHashMap<>();
        for (PackingPickLine line : pickLines) {
            linesByOrder.computeIfAbsent(line.demand().saleOrderId(), key -> new ArrayList<>()).add(line);
        }
        List<WarehouseOperationReqDto<PickConfirmReqDto>> requests = new ArrayList<>();
        for (Map.Entry<Long, List<PackingPickLine>> group : linesByOrder.entrySet()) {
            PickConfirmReqDto request = new PickConfirmReqDto();
            request.setReservationBill(reservationBill(
                    context.identitiesByOrder().get(group.getKey()).sourceBase()));
            request.setExecutionBill(executionBill(BizSourceBillTypeEnum.PACKING_SHEET.getValue(),
                    context.packing().getPackingId(), context.packing().getBillCode(),
                    context.packing().getPreparedBy()));
            // 分配锚点与拣货节点分离：分配执行单据=出运计划单（18），拣货流水节点=拣配包装单（19）。
            request.setAllocationExecutionBill(invoiceExecutionBill(context.invoice()));
            // 操作号按提交周期追加保存时间戳：撤回撤销拣货后同内容重提是合法新事件，
            // 需要新操作号才能绕开内容维度防重并避免同号不同摘要的载荷冲突；
            // 订单维度后缀保证合并单 N 个请求操作号互异，撤销拣货按同一规则成对回溯
            String cycle = "-" + context.packing().getUpdateTime();
            String operationId = operationId("PACKING-PICK", packingId) + "-" + group.getKey() + cycle;
            request.setPickBatchId(operationId("PACKING-PICK-BATCH", packingId) + "-" + group.getKey() + cycle);
            request.setPickItems(group.getValue().stream().map(this::packingPickItem).toList());
            requests.add(operation(operationId, context.packing().getOrgId(),
                    effectiveAt(context.packing().getUpdateTime(), context.packing().getBillCode()), request));
        }
        return requests;
    }

    /**
     * 构造拣配包装单整单撤销拣货（动作 8）请求。
     *
     * <p>按 WMS 当前已拣待发事实组装并冻结报文，用于拣配单自身撤回场景：只回退已拣待发量，
     * 不冲销出库、不取消未拣分配（撤回前置校验保证下游出库单均为未完成，无已出库事实）。
     * 操作号与同步逆向路径共用 {@code UNPICK-NORMAL} 分支，保证两条链路幂等互认。
     * 跨销售订单合并单按订单拆分请求：占用身份各自子单，拣货与撤销操作号按
     * (packingId, saleOrderId, 提交周期) 成对派生，与正向 {@code PACKING-PICK} 同规则。</p>
     *
     * @param packing 拣配包装单
     * @return 按订单拆分的撤销拣货请求；无已拣待发事实时返回空列表
     */
    public List<WarehouseOperationReqDto<PickCancelReqDto>> buildPackingPickCancelRequests(WmsPackingBase packing) {
        log.info("开始构造JP逐原记录撤拣请求，packingId={}", packing.getPackingId());
        // 1. 批量加载本JP产品、SKU和源单身份。
        WmsInvoiceBase invoice = wmsInvoiceBaseMapper.selectById(packing.getSourceOrderId());
        if (invoice == null) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, packing.getSourceOrderId());
        }
        List<WmsPackingProduct> products = wmsPackingProductService.getPackingProductInfos(packing.getPackingId());
        if (CollUtil.isEmpty(products)) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packing.getPackingId());
        }
        Set<Long> skuPdIds = wmsPackingProductSkuService.getSukInfosByPackingProductIds(
                        products.stream().map(WmsPackingProduct::getPackingProductId).toList()).stream()
                .map(WmsPackingProductSkuInfo::getSkuPdId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (skuPdIds.isEmpty()) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packing.getPackingId());
        }
        Map<Long, OrderSourceIdentity> identitiesByOrder = orderSourceIdentities(invoice,
                wmsInvoiceProductService.queryByOrderId(invoice.getInvoiceId()));
        Map<String, Long> invoiceProductByOrderPd = invoiceProductByOrderPd(identitiesByOrder);
        // 2. 查询仍按LI分配行收敛，原拣货则按真实JP表头及原记录ID收敛。
        OutboundExecutionInventoryBatchQueryReqDto query = new OutboundExecutionInventoryBatchQueryReqDto();
        query.setOrgId(packing.getOrgId());
        query.setSourceBills(identitiesByOrder.values().stream()
                .map(identity -> toSourceBill(identity.sourceBase())).toList());
        query.setExecutionBill(invoiceExecutionBill(invoice));
        query.setExecutionBillProductIds(products.stream()
                .map(product -> invoiceProductByOrderPd.get(product.getSaleOrderId() + ":" + product.getPdId()))
                .filter(Objects::nonNull).distinct().toList());
        query.setSkuPdIds(new ArrayList<>(skuPdIds));
        query.setIncludeClosed(Boolean.FALSE);
        List<OutboundExecutionInventoryRespDto> facts = pickingRevokePlanner.scopeToPacking(
                wmsInvRemoteQueryService.outboundExecutionInventoryBatchQuery(query), packing.getPackingId());
        Map<String, WmsInvoiceBase> sources = identitiesByOrder.values().stream()
                .map(OrderSourceIdentity::sourceBase).collect(Collectors.toMap(
                        base -> base.getSourceOrderType() + ":" + base.getSourceOrderId(), Function.identity()));
        List<PickCancelReqDto> cancellations = pickingRevokePlanner.build(facts, true,
                source -> reservationBill(sources.get(source.getBusinessBillType() + ":" + source.getBusinessBillId())));
        String cycle = packingPickCycleSuffix(packing);
        List<WarehouseOperationReqDto<PickCancelReqDto>> requests = new ArrayList<>();
        for (PickCancelReqDto data : cancellations) {
            ReservationBillInfoDto reservation = data.getReservationBill();
            WmsInvoiceBase source = sources.get(reservation.getReservationBillType() + ":" + reservation.getReservationBillId());
            Long orderId = orderIdentityKey(source);
            String operationId = orderUnpickOperationId(packing, orderId, cycle);
            if (cycle.isEmpty() && cancellations.size() > 1) {
                operationId += "-" + orderId;
            }
            requests.add(operation(operationId, invoice.getOrgId(),
                    effectiveAt(invoice.getUpdateTime(), invoice.getBillCode()), data));
        }
        log.info("JP逐原记录撤拣请求构造完成，packingId={}，requestCount={}", packing.getPackingId(), requests.size());
        return requests;
    }

    /**
     * 提取拣配单持久化拣货操作号携带的提交周期后缀（形如 {@code -{updateTime}}）。
     *
     * @param packing 拣配包装单
     * @return 本提交周期后缀；历史单据未持久化或键不匹配时返回空串（按旧确定性键成对）
     */
    private String packingPickCycleSuffix(WmsPackingBase packing) {
        String representative = packing.getPickOperationId();
        if (CharSequenceUtil.isBlank(representative)) {
            return "";
        }
        String prefix = operationId("PACKING-PICK", packing.getPackingId());
        // 代表号格式 prefix-{saleOrderId}-{updateTime}，取最后一个后缀段即提交周期；
        // 旧周期号 prefix-{updateTime} 同样命中
        return representative.startsWith(prefix)
                ? representative.substring(representative.lastIndexOf('-')) : "";
    }

    /**
     * 回溯指定销售订单本提交周期登记的拣货操作号，与正向提交规则成对。
     */
    private String orderPickOperationId(WmsPackingBase packing, Long saleOrderId, String cycle) {
        return cycle.isEmpty() ? operationId("PACKING-PICK", packing.getPackingId())
                : operationId("PACKING-PICK", packing.getPackingId()) + "-" + saleOrderId + cycle;
    }

    /**
     * 构造指定销售订单本提交周期的撤销拣货操作号，与拣货操作号成对携带同一周期与订单维度。
     */
    private String orderUnpickOperationId(WmsPackingBase packing, Long saleOrderId, String cycle) {
        return cycle.isEmpty() ? operationId("UNPICK-NORMAL", packing.getPackingId())
                : operationId("UNPICK-NORMAL", packing.getPackingId()) + "-" + saleOrderId + cycle;
    }

    /**
     * 在拣配包装单首张单据提交、自动拣货前校验已有分配明细的效期。
     *
     * @param context 拣配包装单分配上下文
     */
    private void validatePackingExpiredAllocations(PackingAllocationContext context) {
        var setting = paramSettingService.getParamValueByKeyAndOrg(
                PROHIBIT_EXPIRED_INVENTORY_PARAM, context.packing().getOrgId());
        if (setting == null || !Boolean.parseBoolean(setting.getParamValue())) {
            return;
        }
        boolean containsExpired = context.allocations().stream()
                .anyMatch(allocation -> allocation.getExpiryDate() != null
                        && allocation.getExpiryDate().isBefore(LocalDate.now())
                        && (defaultQuantity(allocation.getUnpickedQty()).signum() > 0
                        || defaultQuantity(allocation.getPickedPendingQty()).signum() > 0
                        || defaultQuantity(allocation.getEffectiveAllocationQty()).signum() > 0));
        if (containsExpired) {
            throw new ServiceException(WmsErrorCode.EXPIRED_INVENTORY_DISABLED);
        }
    }

    /**
     * 构造普通仓销售出库的整单动作 9 派发计划。
     *
     * <p>本方法只查询和固化整单报文、成本输入，不调用 WMS。全部产品和 SKU 共用一个
     * operationId，避免同一业务操作拆成多个明细派发。</p>
     *
     * @param outbound 普通销售出库单
     * @return 整单动作 9 请求和成本快照
     */
    public InvoiceOutboundShipmentPlan buildOutboundShipmentPlan(WmsOutboundDeliveryBase outbound) {
        log.info("开始构造普通仓销售整单出库计划，outboundBillId={}",
                outbound == null ? null : outbound.getBillId());
        OutboundShipmentContext context = loadOutboundShipmentContext(outbound);
        // 按销售订单拆分出库确认请求：合并单每单各自占用身份、源头单据与幂等操作号，
        // 流水一张出库单 N 条；操作号按订单派生，冲销出库按同一规则成对回溯
        Map<Long, List<OutboundShipmentLine>> linesByOrder = new LinkedHashMap<>();
        for (OutboundShipmentLine line : context.lines()) {
            linesByOrder.computeIfAbsent(line.saleOrderId(), key -> new ArrayList<>()).add(line);
        }
        List<WarehouseOperationReqDto<ShipmentConfirmReqDto>> operations = new ArrayList<>();
        for (Map.Entry<Long, List<OutboundShipmentLine>> group : linesByOrder.entrySet()) {
            WmsInvoiceBase orderBase = context.identitiesByOrder().get(group.getKey()).sourceBase();
            ShipmentConfirmReqDto request = new ShipmentConfirmReqDto();
            request.setSourceBill(toSourceBill(orderBase));
            // 源头单据=出运计划链路最初的销售订单（内销/出口）
            OriginSourceBillInfoDto originSourceBill = toOriginSourceBill(orderBase);
            request.setOriginSourceBill(originSourceBill);
            // 拣货归属沿出库单的真实上游拣配单传递，不能从分配所属出运单或记录新旧推断。
            request.setPickingExecutionBill(executionBill(BizSourceBillTypeEnum.PACKING_SHEET.getValue(),
                    context.packing().getPackingId(), context.packing().getBillCode(), context.packing().getPreparedBy()));
            // 分配锚点=出运计划单（18，与分配写入键一致）；出库流水节点=出库单（9）不变。
            request.setAllocationExecutionBill(executionBill(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(),
                    context.invoice().getInvoiceId(), context.invoice().getBillCode(),
                    context.invoice().getCreateBy()));
            request.setExecutionBill(executionBill(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(),
                    outbound.getBillId(), outbound.getBillCode(), outbound.getPreparedBy()));
            request.setShipmentItems(group.getValue().stream()
                    .map(line -> shipmentItem(line, originSourceBill)).toList());
            CostContextDto costContext = new CostContextDto();
            Boolean fifo = paramSettingService.getBooleanValue(SysParamKeyEnum.COST_CAL_TYPE, outbound.getOrgId());
            costContext.setCostMethod(Boolean.TRUE.equals(fifo) ? 1 : 0);
            costContext.setCurrency(context.invoice().getCurrencyName());
            request.setCostContext(costContext);
            String operationId = operationId("OUTBOUND", outbound.getBillId()) + "-" + group.getKey();
            operations.add(operation(operationId, outbound.getOrgId(),
                    effectiveAt(outbound.getUpdateTime(), outbound.getBillCode()), request));
        }
        InvoiceOutboundShipmentPlan plan = new InvoiceOutboundShipmentPlan(operations,
                buildStandardOutboundSagaContext(context.invoice(), outbound, context.lines()));
        log.info("普通仓销售整单出库计划已构造，outboundBillId={}，requestCount={}，lineCount={}",
                outbound.getBillId(), operations.size(), context.lines().size());
        return plan;
    }

    private OutboundShipmentContext loadOutboundShipmentContext(WmsOutboundDeliveryBase outbound) {
        if (outbound == null || outbound.getBillId() == null || outbound.getOrgId() == null) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND,
                    outbound == null ? "出库单" : outbound.getBillId());
        }
        if (!Objects.equals(outbound.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
            throw new ServiceException(WmsErrorCode.UNSUPPORT_ORDER_TYPE, outbound.getSourceBillType());
        }
        WmsPackingBase packing = wmsPackingBaseService.getById(outbound.getSourceBillId());
        WmsInvoiceBase invoice = packing == null ? null : wmsInvoiceBaseMapper.selectById(packing.getSourceOrderId());
        if (packing == null || invoice == null) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, outbound.getSourceBillId());
        }
        if (!Objects.equals(packing.getOrgId(), outbound.getOrgId())
                || !Objects.equals(invoice.getOrgId(), outbound.getOrgId())) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, outbound.getBillId(),
                    packing.getSourceOrderId());
        }
        if (CharSequenceUtil.isBlank(invoice.getCurrencyName())) {
            throw new ServiceException(WmsErrorCode.E44408, invoice.getInvoiceId());
        }
        // 按销售订单解析身份：合并单各组独立映射；拣配产品行按订单+产品对齐，同 pdId 跨订单不冲突
        List<WmsInvoiceProduct> invoiceProducts = wmsInvoiceProductService.queryByOrderId(invoice.getInvoiceId());
        Map<Long, OrderSourceIdentity> identitiesByOrder = orderSourceIdentities(invoice, invoiceProducts);
        Map<String, WmsPackingProduct> packingProducts = wmsPackingProductService
                .getPackingProductInfos(packing.getPackingId()).stream().collect(Collectors.toMap(
                        product -> product.getSaleOrderId() + ":" + product.getPdId(), Function.identity(),
                        (left, right) -> {
                            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_DUPLICATED,
                                    packing.getPackingId(), left.getPdId());
                        }));
        List<WmsOutboundDeliveryProduct> outboundProducts = wmsOutboundDeliveryProductService
                .listByBillId(outbound.getBillId());
        Map<Long, WmsOutboundDeliveryProduct> outboundProductById = outboundProducts.stream().collect(
                Collectors.toMap(WmsOutboundDeliveryProduct::getOutboundDeliveryProductId, Function.identity()));
        List<WmsOutboundDeliveryProductSku> skus = wmsOutboundDeliveryProductSkuService.selectSkuByProductIds(
                new ArrayList<>(outboundProductById.keySet()));
        List<OutboundShipmentLine> lines = new ArrayList<>();
        // 只读取本LI分配并核平本JP原片预算，出库与拣货行身份分别冻结。
        OutboundExecutionInventoryBatchQueryReqDto query = new OutboundExecutionInventoryBatchQueryReqDto();
        query.setOrgId(outbound.getOrgId());
        query.setSourceBills(identitiesByOrder.values().stream()
                .map(identity -> toSourceBill(identity.sourceBase())).toList());
        query.setExecutionBill(invoiceExecutionBill(invoice));
        query.setIncludeClosed(Boolean.FALSE);
        Map<String, List<OutboundExecutionInventoryRespDto>> allocationsByLine = pickingRevokePlanner.scopeToPacking(
                        wmsInvRemoteQueryService.outboundExecutionInventoryBatchQuery(query), packing.getPackingId()).stream()
                .collect(Collectors.groupingBy(fact -> fact.getSourceLineId() + ":" + fact.getSkuPdId()
                        + ":" + fact.getExecutionLineId()));
        for (WmsOutboundDeliveryProductSku sku : skus) {
            WmsOutboundDeliveryProduct product = outboundProductById.get(sku.getOutboundDeliveryProductId());
            OrderSourceIdentity identity = product == null ? null
                    : identitiesByOrder.get(product.getSaleOrderId());
            WmsPackingProduct packingProduct = product == null ? null
                    : packingProducts.get(product.getSaleOrderId() + ":" + product.getPdId());
            Long sourceProductId = identity == null ? null
                    : identity.sourceProductByPd().get(product.getPdId());
            Long invoiceProductId = identity == null ? null
                    : identity.invoiceProductByPd().get(product.getPdId());
            BigDecimal quantity = defaultQuantity(sku.getSendNum());
            if (product == null || packingProduct == null || sourceProductId == null || invoiceProductId == null
                    || sku.getSkuPdId() == null || quantity.signum() <= 0) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, outbound.getBillId(),
                        sku.getSkuPdId());
            }
            List<OutboundExecutionInventoryRespDto> allocations = allocationsByLine.getOrDefault(
                    sourceProductId + ":" + sku.getSkuPdId() + ":" + invoiceProductId, List.of());
            BigDecimal allocated = appendOutboundPickingLines(lines, product, packingProduct, quantity,
                    allocations, invoiceProductId);
            if (allocated.compareTo(quantity) != 0) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_QUANTITY_MISMATCH, outbound.getBillId(),
                        sku.getSkuPdId(), quantity, allocated);
            }
        }
        if (lines.isEmpty()) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, outbound.getBillId());
        }
        return new OutboundShipmentContext(invoice, packing, identitiesByOrder, lines);
    }

    /**
     * 按本JP真实原拣货拆分出库行，旧LI行只通过原记录身份消费，不修改历史流水。
     */
    private BigDecimal appendOutboundPickingLines(List<OutboundShipmentLine> lines,
                                                  WmsOutboundDeliveryProduct product,
                                                  WmsPackingProduct packingProduct, BigDecimal requested,
                                                  List<OutboundExecutionInventoryRespDto> facts, Long invoiceProductId) {
        BigDecimal total = BigDecimal.ZERO;
        Set<Long> seen = new HashSet<>();
        for (OutboundExecutionInventoryRespDto fact : facts) {
            if (!Objects.equals(fact.getPdId(), product.getPdId())) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, product.getBillId(), fact.getPdId());
            }
            for (PickingOriginRespDto origin : fact.getPickingOrigins()) {
                if (!seen.add(origin.getOriginalPickingRecordId())) {
                    throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN,
                            product.getBillId(), origin.getOriginalPickingRecordId());
                }
                // 部分出库仅冻结本次需求，不把同JP剩余待发量一并发走。
                BigDecimal quantity = origin.getPendingQuantity().min(requested.subtract(total));
                if (quantity.signum() <= 0) {
                    continue;
                }
                String key = fact.getSourceLineId() + ":" + fact.getSkuPdId() + ":PICK:" + origin.getOriginalPickingRecordId();
                lines.add(new OutboundShipmentLine(fact.getSourceLineId(), product.getOutboundDeliveryProductId(),
                        packingProduct.getPackingProductId(), product.getPdId(), fact.getSkuPdId(),
                        fact.getStockUpType(), quantity, key, product.getSaleOrderId(), invoiceProductId,
                        origin.getExecutionLineId(), origin.getOriginalPickingRecordId(), origin.getOperationId()));
                total = total.add(quantity);
            }
        }
        return total;
    }

    private ShipmentConfirmItemDto shipmentItem(OutboundShipmentLine line, OriginSourceBillInfoDto originSourceBill) {
        SourceBillProductInfoDto sourceProduct = new SourceBillProductInfoDto();
        sourceProduct.setSourceBillPdId(line.sourceProductId());
        sourceProduct.setLineKey(line.lineKey());
        ExecutionBillProductInfoDto executionProduct = new ExecutionBillProductInfoDto();
        executionProduct.setExecutionBillPdId(line.outboundProductId());
        executionProduct.setLineKey(line.lineKey());
        ExecutionBillProductInfoDto allocationProduct = new ExecutionBillProductInfoDto();
        // 分配加载行锚=出运计划单产品行，与分配写入键一致
        allocationProduct.setExecutionBillPdId(line.invoiceProductId());
        allocationProduct.setLineKey(line.lineKey());
        ShipmentConfirmItemDto item = new ShipmentConfirmItemDto();
        item.setSourceBillProduct(sourceProduct);
        item.setExecutionBillProduct(executionProduct);
        item.setPickingExecutionLineId(line.pickingExecutionLineId());
        item.setOriginalPickingRecordId(line.originalPickingRecordId());
        item.setOriginalPickOperationId(line.originalPickOperationId());
        item.setAllocationExecutionBillProduct(allocationProduct);
        item.setPdId(line.pdId());
        item.setSkuPdId(line.skuPdId());
        item.setStockUpType(line.stockUpType());
        item.setOutboundQuantity(line.quantity());
        item.setOriginSourceBill(originSourceBill);
        return item;
    }

    private PackingAllocationContext loadPackingAllocationContext(Long packingId) {
        WmsPackingBase packing = wmsPackingBaseService.getById(packingId);
        if (packing == null) {
            throw new ServiceException(WmsErrorCode.PACKING_NOT_EXIST);
        }
        WmsInvoiceBase invoice = wmsInvoiceBaseMapper.selectById(packing.getSourceOrderId());
        if (invoice == null) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, packing.getSourceOrderId());
        }
        List<WmsPackingProduct> products = wmsPackingProductService.getPackingProductInfos(packingId);
        Map<Long, WmsPackingProduct> productById = products.stream().collect(Collectors.toMap(
                WmsPackingProduct::getPackingProductId, Function.identity()));
        List<WmsPackingProductSkuInfo> skus = wmsPackingProductSkuService.getSukInfosByPackingProductIds(
                products.stream().map(WmsPackingProduct::getPackingProductId).toList());
        // 按销售订单解析身份：占用四元组、源单行与出运产品行映射各组独立，同 pdId 跨订单不串行
        List<WmsInvoiceProduct> invoiceProducts = wmsInvoiceProductService.queryByOrderId(invoice.getInvoiceId());
        Map<Long, OrderSourceIdentity> identitiesByOrder = orderSourceIdentities(invoice, invoiceProducts);
        List<PackingDemandLine> demands = new ArrayList<>();
        for (WmsPackingProductSkuInfo sku : skus) {
            WmsPackingProduct product = productById.get(sku.getPackingProductId());
            BigDecimal quantity = sku.getSendNum();
            // 销售变更后保留的零发运 SKU 行不形成库存分配需求。
            if (quantity != null && quantity.signum() == 0) {
                continue;
            }
            OrderSourceIdentity identity = product == null || sku.getSkuPdId() == null ? null
                    : identitiesByOrder.get(product.getSaleOrderId());
            Long sourceProductId = identity == null ? null
                    : identity.sourceProductByPd().get(product.getPdId());
            Long invoiceProductId = identity == null ? null
                    : identity.invoiceProductByPd().get(product.getPdId());
            if (product == null || sourceProductId == null || invoiceProductId == null
                    || sku.getSkuPdId() == null || quantity == null || quantity.signum() < 0) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, packingId, sku.getSkuPdId());
            }
            // 需求按整行聚合不拆备货桶：换配的桶间转移会改变专项/公共占比，
            // 桶结构以实际分配明细为准，静态桶占比不再参与提交校验与拣货行构造
            demands.add(new PackingDemandLine(sourceProductId, product.getPdId(), sku.getSkuPdId(),
                    sku.getSkuPdCode(), quantity,
                    product.getPackingProductId(), product.getSaleOrderId(), invoiceProductId));
        }
        if (demands.isEmpty()) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, packingId);
        }
        AllocatedInventoryBatchQueryReqDto query = new AllocatedInventoryBatchQueryReqDto();
        query.setOrgId(packing.getOrgId());
        // 合并单多占用单据一次查询：查询键与分配写入键一致——执行单据=出运计划单（18），
        // 执行行=出运计划单产品行（分配行锚），占用行按各自销售订单源单行过滤
        query.setSourceBills(identitiesByOrder.values().stream()
                .map(identity -> toSourceBill(identity.sourceBase())).collect(Collectors.toList()));
        query.setExecutionBill(executionBill(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), invoice.getInvoiceId(),
                invoice.getBillCode(), invoice.getCreateBy()));
        query.setSourceBillProductIds(demands.stream().map(PackingDemandLine::sourceProductId).distinct().toList());
        query.setExecutionBillProductIds(demands.stream().map(PackingDemandLine::invoiceProductId).distinct().toList());
        query.setSkuPdIds(demands.stream().map(PackingDemandLine::skuPdId).distinct().toList());
        List<AllocatedInventoryRespDto> allocations =
                wmsInvRemoteQueryService.allocatedInventoryBatchQuery(query);
        // 拣配预检/提交共用入口：按分配事实反查仓库，存在活动盘点（全盘与按商品盘点同口径整仓锁定）时直接拦截，
        // 避免拣货阶段转移在 WMS 侧被 51014 拒绝滞留执行中
        takeStockBillService.checkWarehousesForOutbound(allocations.stream()
                .map(AllocatedInventoryRespDto::getWarehouseId).filter(Objects::nonNull)
                .collect(Collectors.toSet()));
        return new PackingAllocationContext(packing, invoice, identitiesByOrder, demands, allocations);
    }

    /**
     * 构建按销售订单隔离的身份映射：占用四元组取各子单源单身份，
     * 出运行锚定出运计划单产品行；同订单同产品出现多个出运行视为脏数据直接拒绝。
     *
     * @param invoice         出运计划单（合并场景为母单）
     * @param invoiceProducts 出运计划单产品行
     * @return key 为销售订单 ID
     */
    private Map<Long, OrderSourceIdentity> orderSourceIdentities(WmsInvoiceBase invoice,
                                                                 List<WmsInvoiceProduct> invoiceProducts) {
        Map<Long, OrderSourceIdentity> identitiesByOrder = new LinkedHashMap<>();
        for (WmsInvoiceBase sourceBase : mergeSourceBases(invoice)) {
            // 身份键取销售订单域：售后补发链路产品行携带原销售订单号，键随产品行口径
            Long identityKey = orderIdentityKey(sourceBase);
            // 同键多源单（如同一销售订单的销售单与售后补发单合并发货）无法按订单拆分占用身份，直接拒绝
            if (identitiesByOrder.putIfAbsent(identityKey, new OrderSourceIdentity(sourceBase,
                    sourceProducts(sourceBase), new HashMap<>())) != null) {
                throw new ServiceException(WmsErrorCode.WMS_ORDER_IDENTITY_CONFLICT, identityKey);
            }
        }
        for (WmsInvoiceProduct product : invoiceProducts) {
            OrderSourceIdentity identity = identitiesByOrder.get(product.getSaleId());
            if (identity == null) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, invoice.getInvoiceId(),
                        product.getSaleId());
            }
            Long previous = identity.invoiceProductByPd()
                    .putIfAbsent(product.getPdId(), product.getInvoiceProductId());
            if (previous != null && !previous.equals(product.getInvoiceProductId())) {
                throw new ServiceException(WmsErrorCode.WMS_SOURCE_PRODUCT_AMBIGUOUS, invoice.getInvoiceId(),
                        product.getPdId());
            }
        }
        return identitiesByOrder;
    }

    private BusinessBillInfoDto toSourceBill(WmsInvoiceBase invoice) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(invoice.getSourceOrderType());
        bill.setBusinessBillId(invoice.getSourceOrderId());
        bill.setBusinessBillCode(invoice.getSourceOrderCode());
        bill.setBusinessBillCreatorId(invoice.getSourceCreateBy());
        return bill;
    }

    /**
     * 解析出运计划链路的源头单据身份，源头即销售订单（内销/出口）。
     *
     * <p>源单为销售订单时直接取源单身份四元组；源单为售后服务单（补发链路）时穿透取售后单
     * 记录的源销售订单；赠品等其余链路无内销/出口销售订单源头，返回 null 由 WMS 按空处理。</p>
     *
     * @param invoice 出运计划单
     * @return 源头销售订单身份，无法解析时返回 null
     */
    private OriginSourceBillInfoDto toOriginSourceBill(WmsInvoiceBase invoice) {
        if (Objects.equals(invoice.getSourceOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())
                || Objects.equals(invoice.getSourceOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            return originSourceBill(invoice.getSourceOrderType(), invoice.getSourceOrderId(),
                    invoice.getSourceOrderCode(), invoice.getSourceCreateBy());
        }
        if (Objects.equals(invoice.getSourceOrderType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            BizAfterSalesOrder afterSales = bizAfterSalesOrderService.getById(invoice.getSourceOrderId());
            if (afterSales == null) {
                return null;
            }
            return originSourceBill(afterSales.getSourceBillType(), afterSales.getSourceBillId(),
                    afterSales.getSourceBillCode(), afterSales.getSourceCreateBy());
        }
        return null;
    }

    /**
     * 按源头单据四元组构建源头单据身份。
     *
     * @param type      源头单据类型
     * @param id        源头单据 ID
     * @param code      源头单据编号快照
     * @param creatorId 源头单据制单人 ID 快照
     * @return 源头单据身份
     */
    private OriginSourceBillInfoDto originSourceBill(Integer type, Long id, String code, Long creatorId) {
        OriginSourceBillInfoDto originSourceBill = new OriginSourceBillInfoDto();
        originSourceBill.setOriginSourceBillType(type);
        originSourceBill.setOriginSourceBillId(id);
        originSourceBill.setOriginSourceBillCode(code);
        originSourceBill.setOriginSourceBillCreatorId(creatorId);
        return originSourceBill;
    }

    private WmsPackingAllocationCheckRespVo allocationCheck(PackingAllocationContext context) {
        Map<String, List<AllocatedInventoryRespDto>> allocationsByLine = context.allocations().stream()
                .collect(Collectors.groupingBy(this::packingAllocationKey));
        List<WmsPackingAllocationCheckRespVo.ShortageItem> shortages = new ArrayList<>();
        for (PackingDemandLine demand : context.demands()) {
            BigDecimal allocated = allocationsByLine.getOrDefault(demand.key(), List.of()).stream()
                    .map(item -> defaultQuantity(item.getUnpickedQty()).add(defaultQuantity(item.getPickedPendingQty())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (allocated.compareTo(demand.quantity()) < 0) {
                WmsPackingAllocationCheckRespVo.ShortageItem item =
                        new WmsPackingAllocationCheckRespVo.ShortageItem();
                item.setPackingProductId(demand.packingProductId());
                item.setSkuPdId(demand.skuPdId());
                item.setSkuPdCode(demand.skuPdCode());
                item.setRequiredQuantity(demand.quantity());
                item.setAllocatedQuantity(allocated);
                item.setShortageQuantity(demand.quantity().subtract(allocated));
                shortages.add(item);
            }
        }
        WmsPackingAllocationCheckRespVo response = new WmsPackingAllocationCheckRespVo();
        response.setPackingId(context.packing().getPackingId());
        response.setSufficient(shortages.isEmpty());
        response.setShortageItems(shortages);
        return response;
    }

    private List<PackingPickLine> packingPickLines(PackingAllocationContext context) {
        Map<String, List<AllocatedInventoryRespDto>> allocationsByLine = context.allocations().stream()
                .collect(Collectors.groupingBy(this::packingAllocationKey));
        List<PackingPickLine> lines = new ArrayList<>();
        for (PackingDemandLine demand : context.demands()) {
            List<AllocatedInventoryRespDto> allocations = allocationsByLine
                    .getOrDefault(demand.key(), List.of());
            BigDecimal remaining = demand.quantity().subtract(allocations.stream()
                    .map(AllocatedInventoryRespDto::getPickedPendingQty)
                    .map(this::defaultQuantity).reduce(BigDecimal.ZERO, BigDecimal::add));
            // 拣货行身份跟随实际分配的桶与仓库：换配的桶间转移、跨仓换源后，
            // 行的 stockUpType/warehouseType 以分配明细为准，与 WMS 按桶找分配的口径一致
            Map<String, List<AllocatedInventoryRespDto>> byBucketAndWarehouse = allocations.stream()
                    .collect(Collectors.groupingBy(
                            item -> item.getStockUpType() + ":" + item.getWarehouseType(),
                            LinkedHashMap::new, Collectors.toList()));
            for (List<AllocatedInventoryRespDto> group : byBucketAndWarehouse.values()) {
                if (remaining.signum() <= 0) {
                    break;
                }
                BigDecimal unpicked = group.stream().map(AllocatedInventoryRespDto::getUnpickedQty)
                        .map(this::defaultQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal quantity = unpicked.min(remaining);
                if (quantity.signum() <= 0) {
                    continue;
                }
                lines.add(new PackingPickLine(demand, group.get(0).getStockUpType(),
                        group.get(0).getWarehouseType(), quantity));
                remaining = remaining.subtract(quantity);
            }
            if (remaining.signum() > 0) {
                throw new ServiceException(WmsErrorCode.PACKING_ALLOCATION_INSUFFICIENT, demand.skuPdCode());
            }
        }
        return lines;
    }

    private PickConfirmItemDto packingPickItem(PackingPickLine line) {
        PickConfirmItemDto item = new PickConfirmItemDto();
        ReservationBillProductInfoDto reservationProduct = new ReservationBillProductInfoDto();
        reservationProduct.setReservationBillPdId(line.demand().sourceProductId());
        reservationProduct.setLineKey(line.lineKey());
        item.setReservationBillProduct(reservationProduct);
        ExecutionBillProductInfoDto executionProduct = new ExecutionBillProductInfoDto();
        // 拣货流水记录实际JP产品行；分配查询另用LI产品行，避免两种身份相互覆盖。
        executionProduct.setExecutionBillPdId(line.demand().packingProductId());
        executionProduct.setLineKey(line.lineKey());
        item.setExecutionBillProduct(executionProduct);
        ExecutionBillProductInfoDto allocationProduct = new ExecutionBillProductInfoDto();
        allocationProduct.setExecutionBillPdId(line.demand().invoiceProductId());
        allocationProduct.setLineKey(line.lineKey());
        item.setAllocationExecutionBillProduct(allocationProduct);
        item.setPdId(line.demand().pdId());
        item.setSkuPdId(line.demand().skuPdId());
        item.setWarehouseType(line.warehouseType());
        item.setStockUpType(line.stockUpType());
        item.setPickQuantity(line.quantity());
        return item;
    }

    private String packingAllocationKey(AllocatedInventoryRespDto allocation) {
        return allocation.getReservationBillLineId() + ":" + allocation.getSkuPdId()
                + ":" + allocation.getExecutionLineId();
    }

    private BigDecimal defaultQuantity(BigDecimal quantity) {
        return quantity == null ? BigDecimal.ZERO : quantity;
    }

    /**
     * 固化普通仓整单动作 9 的成本结转上下文。
     */
    private InvoiceOutboundSagaContext buildStandardOutboundSagaContext(
            WmsInvoiceBase invoice, WmsOutboundDeliveryBase execution, List<OutboundShipmentLine> lines) {
        // 原拣货引用可以拆成多条请求，但成本预期仍按源行、CK行、SKU及成本范围汇总一次。
        Map<String, CostExpectedLine> expectedByKey = new LinkedHashMap<>();
        for (OutboundShipmentLine line : lines) {
            String key = line.sourceProductId() + ":" + line.skuPdId() + ":" + line.stockUpType()
                    + ":" + line.outboundProductId() + ":NORMAL";
            CostExpectedLine expected = expectedByKey.get(key);
            if (expected == null) {
                expected = outboundExpectedLine(line, WarehouseTypeEnum.STANDARD.getValue());
                expected.setLineKey(key);
                expectedByKey.put(key, expected);
            } else {
                expected.setExpectedQuantity(expected.getExpectedQuantity().add(line.quantity()));
            }
        }
        List<CostExpectedLine> expectedLines = new ArrayList<>();
        List<CostBusinessAmountLine> amountLines = new ArrayList<>();
        expectedByKey.values().forEach(expected ->
                appendOutboundCostLine(expectedLines, amountLines, expected, BigDecimal.ZERO));
        return outboundSagaContext(invoice, execution, expectedLines, amountLines);
    }

    /**
     * 固化普通直发成本结转所需的业务快照。
     *
     * <p>该方法只在登记动作 39 前调用一次。后续 Saga 步骤使用快照，避免重试时重新读取可变
     * 单据或重新组装成本输入。</p>
     *
     * @param invoice 出运计划单
     * @param execution 普通销售出库单
     * @param lines 本次直发明细
     * @return 成本与状态完成上下文
     */
    public InvoiceOutboundSagaContext buildDirectOutboundSagaContext(
            WmsInvoiceBase invoice, WmsOutboundDeliveryBase execution,
            List<WmsInvoiceService.AllocationLine> lines) {
        validateDirectLines(invoice.getInvoiceId(), invoice.getBillCode(), lines);
        List<CostExpectedLine> expectedLines = new ArrayList<>();
        List<CostBusinessAmountLine> amountLines = new ArrayList<>();
        for (WmsInvoiceService.AllocationLine line : lines) {
            // 直发出库同样没有独立业务成本字段，业务金额按 0 固化，实际成本以出库事实结转后回写。
            addOutboundCostLine(expectedLines, amountLines, line, BigDecimal.ZERO);
        }
        return outboundSagaContext(invoice, execution, expectedLines, amountLines);
    }

    /**
     * 构造普通仓和直发共用的销售出库固化上下文。
     */
    private InvoiceOutboundSagaContext outboundSagaContext(
            WmsInvoiceBase invoice, WmsOutboundDeliveryBase execution,
            List<CostExpectedLine> expectedLines, List<CostBusinessAmountLine> amountLines) {
        InvoiceOutboundSagaContext context = new InvoiceOutboundSagaContext();
        context.setRootInvoiceId(invoice.getInvoiceId());
        context.setOutboundBillId(execution.getBillId());
        context.setExpectedBillStatus(execution.getBillStatus());
        context.setStableApprovalStatus(BizCommonCheckUtils.stableApprovalStatus(execution.getInstanceId()));
        context.setCurrency(invoice.getCurrencyName());
        context.setTenantId(invoice.getTenantId());
        context.setOrgId(invoice.getOrgId());
        context.setExpectedLines(expectedLines);
        context.setBusinessAmountLines(amountLines);
        context.setExecutionBill(executionBill(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(),
                execution.getBillId(), execution.getBillCode(), execution.getPreparedBy()));
        return context;
    }

    /**
     * 在普通销售出库 Saga 本地步骤中结转成本并生成动作 21 固化请求。
     *
     * @param context 登记时固化的成本上下文
     * @param operationIds 全部已成功出库操作号（合并单按订单拆分多个；首个为代表操作号，
     *                     动作 21 的操作号按各出库操作号派生）
     * @return 按出库操作排序的成本同步请求列表，与 Saga 动作 21 步骤一一对应
     */
    @Transactional(rollbackFor = Exception.class)
    public List<WarehouseOperationReqDto<CostResultSyncReqDto>> settleOutboundCostForSaga(
            InvoiceOutboundSagaContext context, List<String> operationIds) {
        if (context == null || context.getExpectedLines() == null || context.getBusinessAmountLines() == null
                || context.getExpectedLines().isEmpty() || context.getExecutionBill() == null
                || operationIds == null || operationIds.isEmpty()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        CostEventCommand command = new CostEventCommand();
        command.setEventType(CostEventType.OUTBOUND);
        command.setOperationId(operationIds.get(0));
        command.setFactOperationIds(operationIds);
        command.setCurrency(context.getCurrency());
        command.setTenantId(context.getTenantId());
        command.setOrgId(context.getOrgId());
        command.setExpectedLines(context.getExpectedLines());
        command.setBusinessAmountLines(context.getBusinessAmountLines());
        CostSettlementResult result = costOrchestrationService.settleOutbound(command);
        updateOutboundSkuCosts(outboundSkuMapByExpectedLines(context.getExpectedLines()), result);
        List<WarehouseOperationReqDto<CostResultSyncReqDto>> requests = costResultSyncService
                .buildRequests(command, result, context.getExecutionBill());
        log.info("普通销售出库成本结转 Saga 步骤完成，outboundId={}，operationId={}，factOperationCount={}，syncRequestCount={}",
                context.getOutboundBillId(), operationIds.get(0), operationIds.size(), requests.size());
        return requests;
    }

    /**
     * 按动作 40 的固化成本行一次完成全部出库冲销成本，并处理专项库存归属转公共。
     *
     * @param context 撤回时冻结的成本上下文
     * @param operationId 动作 40 稳定操作号
     * @param response 动作 40 成功响应
     */
    @Transactional(rollbackFor = Exception.class)
    public void settleInvoiceRevokeCost(InvoiceRevokeSagaContext context, String operationId,
                                        SalesInventoryRevokeRespDto response) {
        if (context == null || context.getReverseCostExpectedLines() == null
                || context.getReverseCostExpectedLines().isEmpty()) {
            settleInvoiceRevokeOwnership(operationId, response);
            return;
        }
        CostEventCommand command = new CostEventCommand();
        command.setEventType(CostEventType.REVERSE_OUTBOUND);
        command.setOperationId(operationId);
        command.setExpectedLines(context.getReverseCostExpectedLines());
        command.setBusinessAmountLines(context.getReverseCostBusinessAmountLines());
        command.setCurrency(context.getCurrency());
        command.setTenantId(context.getTenantId());
        command.setOrgId(context.getOrgId());
        command.setBusinessSourceType(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue());
        // 同一撤回请求可能同时包含普通仓和直发，不能固化单一业务子类型。
        costOrchestrationService.settleReverse(command);
        settleInvoiceRevokeOwnership(operationId, response);
        log.info("普通销售出运计划撤回成本逆向完成，operationId={}，lineCount={}", operationId,
                context.getReverseCostExpectedLines().size());
    }

    private void settleInvoiceRevokeOwnership(String operationId, SalesInventoryRevokeRespDto response) {
        if (response == null || response.getCommitmentAdjustments() == null) {
            return;
        }
        List<InventoryOwnershipChangeRespDto> changes = response.getCommitmentAdjustments().stream()
                .filter(Objects::nonNull)
                .flatMap(item -> item.getOwnershipChanges() == null ? java.util.stream.Stream.empty()
                        : item.getOwnershipChanges().stream())
                .toList();
        if (!changes.isEmpty()) {
            costOrchestrationService.settleOwnershipTransfers(operationId, changes);
        }
    }

    /**
     * 按固化成本行批量加载出库 SKU，保证重试使用相同业务行映射。
     *
     * <p>SKU 回写锚取 {@code outboundLineId}（销售出库单产品行）；存量固化上下文无该
     * 字段时回落 {@code executionLineId}，普通仓执行行即出库单产品行，行为不变。</p>
     */
    private Map<String, WmsOutboundDeliveryProductSku> outboundSkuMapByExpectedLines(
            List<CostExpectedLine> expectedLines) {
        List<Long> productIds = expectedLines.stream().map(this::expectedSkuWriteLineId)
                .filter(Objects::nonNull).distinct().toList();
        List<WmsOutboundDeliveryProductSku> skus = wmsOutboundDeliveryProductSkuService
                .selectSkuByProductIds(productIds);
        Map<String, WmsOutboundDeliveryProductSku> skuByLine = skus.stream()
                .collect(Collectors.toMap(item -> skuKey(item.getOutboundDeliveryProductId(), item.getSkuPdId()),
                        Function.identity(), (left, right) -> {
                            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
                        }));
        Map<String, WmsOutboundDeliveryProductSku> result = new HashMap<>();
        for (CostExpectedLine expected : expectedLines) {
            String key = expected.getLineKey();
            WmsOutboundDeliveryProductSku sku = skuByLine.get(
                    skuKey(expectedSkuWriteLineId(expected), expected.getSkuPdId()));
            if (sku == null || result.put(key, sku) != null) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
        }
        return result;
    }

    /**
     * 出库 SKU 成本回写的行锚：优先出库单产品行，回落执行行（兼容存量固化上下文）。
     */
    private Long expectedSkuWriteLineId(CostExpectedLine expected) {
        return expected.getOutboundLineId() != null ? expected.getOutboundLineId() : expected.getExecutionLineId();
    }

    private String skuKey(Long productId, Long skuPdId) {
        return productId + ":" + skuPdId;
    }

    private void addOutboundCostLine(List<CostExpectedLine> expectedLines,
                                     List<CostBusinessAmountLine> amountLines,
                                     WmsInvoiceService.AllocationLine line, BigDecimal businessAmount) {
        CostExpectedLine expected = outboundExpectedLine(line);
        appendOutboundCostLine(expectedLines, amountLines, expected, businessAmount);
    }

    private CostExpectedLine outboundExpectedLine(OutboundShipmentLine line, Integer warehouseType) {
        CostExpectedLine expected = new CostExpectedLine();
        expected.setLineKey(line.lineKey());
        expected.setSourceLineId(line.sourceProductId());
        expected.setExecutionLineId(line.outboundProductId());
        // 出库 SKU 成本回写按出库单产品行定位，与执行行锚解耦
        expected.setOutboundLineId(line.outboundProductId());
        expected.setPdId(line.pdId());
        expected.setSkuPdId(line.skuPdId());
        expected.setWarehouseType(warehouseType);
        // 同一出库产品行按实际分配拆成专项与公共多条预期行，必须携带成本范围区分行身份
        expected.setCostScopeType(CostExpectedLine.costScopeOfStockUpType(line.stockUpType()));
        expected.setExpectedQuantity(line.quantity());
        return expected;
    }

    private CostExpectedLine outboundExpectedLine(WmsInvoiceService.AllocationLine line) {
        CostExpectedLine expected = new CostExpectedLine();
        expected.setLineKey(line.lineKey());
        expected.setSourceLineId(line.sourceProductId());
        // 新直发拣货与出库均记录CK产品行；旧冻结成本上下文继续按原事实重试。
        expected.setExecutionLineId(line.outboundProductId());
        expected.setOutboundLineId(line.outboundProductId());
        expected.setPdId(line.pdId());
        expected.setSkuPdId(line.skuPdId());
        expected.setWarehouseType(WarehouseTypeEnum.FACTORY_DIRECT.getValue());
        expected.setExpectedQuantity(line.quantity());
        return expected;
    }

    private void appendOutboundCostLine(List<CostExpectedLine> expectedLines,
                                        List<CostBusinessAmountLine> amountLines,
                                        CostExpectedLine expected, BigDecimal businessAmount) {
        if (businessAmount == null || businessAmount.signum() < 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        expectedLines.add(expected);
        CostBusinessAmountLine amount = new CostBusinessAmountLine();
        amount.setLineKey(expected.getLineKey());
        amount.setBusinessAmount(businessAmount);
        amountLines.add(amount);
    }

    private void updateOutboundSkuCosts(Map<String, WmsOutboundDeliveryProductSku> skuByLine,
                                        CostSettlementResult result) {
        if (result == null || result.getLineCostResults() == null
                || result.getLineCostResults().isEmpty()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        // 同一 SKU 行按来源拆分的结转结果先按 SKU 聚合（数量与 FIFO/MWAM/选中方法金额累加），
        // 再映射回 SKU 行回写：避免同一条 SKU 行被多条来源级结果依次覆盖、只保留最后一条来源的成本
        // （缺陷：混合专项+公共出库的 SKU 行成本被公共部分覆盖，专项部分丢失）。
        Map<WmsOutboundDeliveryProductSku, CostLineResult> aggregated = new LinkedHashMap<>();
        for (CostLineResult line : result.getLineCostResults()) {
            WmsOutboundDeliveryProductSku sku = skuByLine.get(line.getLineKey());
            if (sku == null || sku.getOutboundDeliveryProductSkuId() == null
                    || line.getQuantity() == null || line.getQuantity().signum() <= 0) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            CostLineResult merged = aggregated.computeIfAbsent(sku, ignored -> new CostLineResult());
            merged.setQuantity(Objects.requireNonNullElse(merged.getQuantity(), BigDecimal.ZERO)
                    .add(line.getQuantity()));
            merged.setFifoAmount(Objects.requireNonNullElse(merged.getFifoAmount(), BigDecimal.ZERO)
                    .add(line.getFifoAmount()));
            merged.setMwamAmount(Objects.requireNonNullElse(merged.getMwamAmount(), BigDecimal.ZERO)
                    .add(line.getMwamAmount()));
            merged.setSelectedAmount(Objects.requireNonNullElse(merged.getSelectedAmount(), BigDecimal.ZERO)
                    .add(line.getSelectedAmount()));
        }
        // 聚合后的结果行数必须等于去重后的 SKU 行数，防止结转结果与固化行错位
        if (aggregated.size() != new HashSet<>(skuByLine.values()).size()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        List<WmsOutboundDeliveryProductSku> updates = new ArrayList<>(aggregated.size());
        for (Map.Entry<WmsOutboundDeliveryProductSku, CostLineResult> entry : aggregated.entrySet()) {
            WmsOutboundDeliveryProductSku sku = entry.getKey();
            CostLineResult line = entry.getValue();
            sku.setCostFIFO(line.getFifoAmount());
            sku.setCostMWAM(line.getMwamAmount());
            sku.setUnitPriceFIFO(costUnitPrice(line.getFifoAmount(), line.getQuantity()));
            sku.setUnitPriceMWAM(costUnitPrice(line.getMwamAmount(), line.getQuantity()));
            sku.setOutboundCost(line.getSelectedAmount());
            sku.setOutboundUnitPrice(costUnitPrice(line.getSelectedAmount(), line.getQuantity()));
            updates.add(sku);
        }
        applyOutboundPriceFallback(skuByLine);
        if (!wmsOutboundDeliveryProductSkuService.updateBatchById(updates)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
    }

    /**
     * 成本结转成功后，按产品要求处理合法零成本的展示兜底，不覆盖双账成本结果。
     *
     * @param skuByLine 本次实际出库的 SKU
     */
    private void applyOutboundPriceFallback(Map<String, WmsOutboundDeliveryProductSku> skuByLine) {
        List<WmsOutboundDeliveryProductSku> zeroSkus = skuByLine.values().stream()
                .filter(this::needOutboundPriceFallback)
                .toList();
        if (CollUtil.isEmpty(zeroSkus)) {
            return;
        }
        List<Long> productIds = zeroSkus.stream()
                .map(WmsOutboundDeliveryProductSku::getOutboundDeliveryProductId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, WmsOutboundDeliveryProduct> productMap =
                wmsOutboundDeliveryProductService.listByIds(productIds).stream()
                        .collect(Collectors.toMap(WmsOutboundDeliveryProduct::getOutboundDeliveryProductId,
                                Function.identity(), (left, right) -> left));
        List<WmsOutboundDeliveryProduct> zeroProducts = zeroSkus.stream()
                .map(item -> productMap.get(item.getOutboundDeliveryProductId()))
                .filter(Objects::nonNull).toList();
        Map<String, BizSaleOrderProductAmountVo> salePrices =
                wmsOutboundDeliveryBaseService.getSaleProductUnitPrice(zeroProducts);
        Map<String, BigDecimal> historyPrices = wmsOutboundDeliveryProductSkuService
                .getHistorySkuByPdSkuId(zeroSkus).stream()
                .filter(item -> item.getSkuPdCode() != null && item.getOutboundUnitPrice() != null)
                .collect(Collectors.toMap(WmsOutboundDeliveryProductSku::getSkuPdCode,
                        WmsOutboundDeliveryProductSku::getOutboundUnitPrice, (left, right) -> left));
        for (WmsOutboundDeliveryProductSku sku : zeroSkus) {
            WmsOutboundDeliveryProduct product = productMap.get(sku.getOutboundDeliveryProductId());
            if (product != null) {
                BizSaleOrderProductAmountVo salePrice = salePrices.get(product.getSaleOrderId() + ":" + product.getPdId());
                if (salePrice != null && salePrice.getUnitPrice() != null) {
                    BigDecimal giveawayCount = Objects.requireNonNullElse(sku.getGiveawayOutboundCount(), BigDecimal.ZERO);
                    BigDecimal giveawayPrice = settingAmountFormat(AmountUtil.multiplySevenPlaces(
                            salePrice.getUnitPrice(), BigDecimal.valueOf(0.8)));
                    sku.setGiveawayUnitPrice(giveawayPrice);
                    sku.setGiveawayOutboundCost(settingAmountFormat(AmountUtil.multiplySevenPlaces(
                            giveawayPrice, giveawayCount)));
                }
            }
            BigDecimal historyPrice = historyPrices.get(sku.getSkuPdCode());
            if (historyPrice != null) {
                BigDecimal giveawayCount = Objects.requireNonNullElse(sku.getGiveawayOutboundCount(), BigDecimal.ZERO);
                sku.setOutboundUnitPrice(settingAmountFormat(historyPrice));
                sku.setOutboundCost(settingAmountFormat(AmountUtil.multiplySevenPlaces(
                        sku.getOutboundUnitPrice(), sku.getSendNum().subtract(giveawayCount))));
            }
        }
    }

    private boolean needOutboundPriceFallback(WmsOutboundDeliveryProductSku sku) {
        return sku != null && (sku.getOutboundUnitPrice() == null
                || sku.getOutboundUnitPrice().compareTo(BigDecimal.ZERO) == 0);
    }

    private BigDecimal costUnitPrice(BigDecimal amount, BigDecimal quantity) {
        if (amount == null || quantity == null || quantity.signum() <= 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        return amount.divide(quantity, 7, RoundingMode.HALF_UP);
    }

    /**
     * 校验直发分配行：备货方式必须合法且数量为正。
     *
     * @param billId   出运计划单 ID，用于错误定位
     * @param billCode 出运计划单编号，用于错误定位
     * @param lines    直发分配行
     */
    private void validateDirectLines(Long billId, String billCode, List<WmsInvoiceService.AllocationLine> lines) {
        if (CollUtil.isEmpty(lines)) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING,
                    billId == null ? billCode : billId);
        }
        for (WmsInvoiceService.AllocationLine line : lines) {
            if (!Set.of(1, 2, 5).contains(line.stockUpType()) || line.quantity() == null
                    || line.quantity().signum() <= 0) {
                throw new ServiceException(WmsErrorCode.WMS_DIRECT_LINE_INVALID, line.lineKey());
            }
        }
        lineMap(lines);
    }

    public void reverseOutboundAndPacking(WmsInvoiceBase invoice, boolean reverseOutbound) {
        reversePackingInventory(invoice, reverseOutbound);
        reverseDirectInventory(invoice, reverseOutbound);
    }

    /**
     * 冲销普通仓链路库存事实：跨销售订单合并单先按全部子单身份一次查询，
     * 再按订单分组冲销出库、撤销拣货、取消分配，各自占用身份与幂等操作号。
     */
    private void reversePackingInventory(WmsInvoiceBase invoice, boolean reverseOutbound) {
        Map<Long, OrderSourceIdentity> identitiesByOrder = orderSourceIdentities(invoice,
                wmsInvoiceProductService.queryByOrderId(invoice.getInvoiceId()));
        Map<String, Long> invoiceProductByOrderPd = invoiceProductByOrderPd(identitiesByOrder);
        List<WmsPackingBase> packings = wmsPackingBaseService.list(new LambdaQueryWrapper<WmsPackingBase>()
                .eq(WmsPackingBase::getSourceOrderId, invoice.getInvoiceId())
                .ne(WmsPackingBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        for (WmsPackingBase packing : packings) {
            List<WmsPackingProduct> products = wmsPackingProductService.getPackingProductInfos(packing.getPackingId());
            // 逆向查询行锚与分配写入键同口径：执行行=出运计划单产品行
            Set<Long> executionLineIds = products.stream()
                    .map(product -> invoiceProductByOrderPd.get(product.getSaleOrderId() + ":" + product.getPdId()))
                    .filter(Objects::nonNull).collect(Collectors.toSet());
            ExecutionBillInfoDto execution = executionBill(BizSourceBillTypeEnum.PACKING_SHEET.getValue(),
                    packing.getPackingId(), packing.getBillCode(), packing.getPreparedBy());
            List<ReverseStageLine> stages = executionStages(invoice, execution, executionLineIds,
                    null, Boolean.TRUE, identitiesByOrder);
            if (stages.isEmpty()) {
                continue;
            }
            Map<Long, List<ReverseStageLine>> stagesByOrder = stagesByOrder(stages, identitiesByOrder);
            if (reverseOutbound) {
                List<WmsOutboundDeliveryBase> outbounds = wmsOutboundDeliveryBaseService.list(
                        new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                                .eq(WmsOutboundDeliveryBase::getSourceBillType,
                                        BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                                .eq(WmsOutboundDeliveryBase::getSourceBillId, packing.getPackingId()));
                for (WmsOutboundDeliveryBase outbound : outbounds) {
                    // 出库产品按订单+产品对齐：同产品跨订单是不同行，单一 pdId 键会互相覆盖
                    Map<String, WmsOutboundDeliveryProduct> outboundByOrderPd =
                            wmsOutboundDeliveryProductService.listByBillId(outbound.getBillId()).stream()
                                    .collect(Collectors.toMap(
                                            product -> product.getSaleOrderId() + ":" + product.getPdId(),
                                            Function.identity(), (left, right) -> {
                                                throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_DUPLICATED,
                                                        outbound.getBillId(), left.getPdId());
                                            }));
                    for (Map.Entry<Long, List<ReverseStageLine>> group : stagesByOrder.entrySet()) {
                        reversePackingShipment(invoice, identitiesByOrder.get(group.getKey()).sourceBase(),
                                group.getKey(), outbound, group.getValue(), outboundByOrderPd);
                    }
                }
            }
            String cycle = packingPickCycleSuffix(packing);
            for (Map.Entry<Long, List<ReverseStageLine>> group : stagesByOrder.entrySet()) {
                Long saleOrderId = group.getKey();
                // 撤销拣货流水节点=拣配包装单；分配加载锚点=出运计划单（与分配写入键一致）。
                cancelPickedStages(invoice, new PickCancelStageContext(
                        identitiesByOrder.get(saleOrderId).sourceBase(), execution, invoiceExecutionBill(invoice),
                        orderPickOperationId(packing, saleOrderId, cycle),
                        orderUnpickOperationId(packing, saleOrderId, cycle)), group.getValue(), reverseOutbound);
                // 取消分配的查询键与取消流水节点=分配执行单据（出运计划单 18），与写入键一致。
                cancelUnpickedStages(invoice, identitiesByOrder.get(saleOrderId).sourceBase(),
                        invoiceExecutionBill(invoice), group.getValue(), "CANCEL-NORMAL", packing.getPackingId(),
                        saleOrderId, reverseOutbound);
            }
        }
    }

    /**
     * 冲销直发链路库存事实：直发分配、拣货、出库的执行单据=出库单（9）、执行行=出运计划单产品行，
     * 正向动作 39 三段共用同一操作号（DIRECT-{billId}-{saleOrderId}），冲销与撤销拣货按该规则成对回溯。
     */
    private void reverseDirectInventory(WmsInvoiceBase invoice, boolean reverseOutbound) {
        Map<Long, OrderSourceIdentity> identitiesByOrder = orderSourceIdentities(invoice,
                wmsInvoiceProductService.queryByOrderId(invoice.getInvoiceId()));
        Map<String, Long> invoiceProductByOrderPd = invoiceProductByOrderPd(identitiesByOrder);
        List<WmsOutboundDeliveryBase> outbounds = wmsOutboundDeliveryBaseService.list(
                new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                        .eq(WmsOutboundDeliveryBase::getSourceBillId, invoice.getInvoiceId())
                        .eq(WmsOutboundDeliveryBase::getSourceBillType,
                                BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())
                        .eq(WmsOutboundDeliveryBase::getIsFactoryDirect, Boolean.TRUE));
        for (WmsOutboundDeliveryBase outbound : outbounds) {
            List<WmsOutboundDeliveryProduct> products = wmsOutboundDeliveryProductService
                    .listByBillId(outbound.getBillId());
            // 逆向查询行锚与分配写入键同口径：执行行=出运计划单产品行
            Set<Long> executionLineIds = products.stream()
                    .map(product -> invoiceProductByOrderPd.get(product.getSaleOrderId() + ":" + product.getPdId()))
                    .filter(Objects::nonNull).collect(Collectors.toSet());
            // 直发出库单由系统代生成，createBy 为系统标识；冲销流水制单人与正向一致取单据制单人
            ExecutionBillInfoDto execution = executionBill(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(),
                    outbound.getBillId(), outbound.getBillCode(), outbound.getPreparedBy());
            List<ReverseStageLine> stages = executionStages(invoice, execution, executionLineIds,
                    null, Boolean.TRUE, identitiesByOrder);
            if (stages.isEmpty()) {
                continue;
            }
            for (Map.Entry<Long, List<ReverseStageLine>> group
                    : stagesByOrder(stages, identitiesByOrder).entrySet()) {
                Long saleOrderId = group.getKey();
                WmsInvoiceBase orderBase = identitiesByOrder.get(saleOrderId).sourceBase();
                if (reverseOutbound) {
                    // 冲销行锚与正向 39 流水行锚一致：出运计划单产品行
                    List<ReverseLine> lines = group.getValue().stream()
                            .filter(stage -> stage.outboundQty().signum() > 0)
                            .map(stage -> new ReverseLine(stage.sourceProductId(), stage.executionProductId(),
                                    stage.pdId(), stage.skuPdId(), stage.stockUpType(), stage.outboundQty(),
                                    stage.lineKey())).toList();
                    reverseShipment(invoice, orderBase, execution, lines,
                            operationId("DIRECT", outbound.getBillId()) + "-" + saleOrderId,
                            "REVERSE-DIRECT", outbound.getBillId(), saleOrderId);
                }
                // 直发线分配执行单据=出库单（9），与撤销拣货节点一致，锚点传 null 走回退；
                // 拣货流水挂在动作 39 操作号下，回溯键与其共用
                cancelPickedStages(invoice, new PickCancelStageContext(orderBase, execution, null,
                        operationId("DIRECT", outbound.getBillId()) + "-" + saleOrderId,
                        operationId("UNPICK-DIRECT", outbound.getBillId()) + "-" + saleOrderId),
                        group.getValue(), reverseOutbound);
                cancelUnpickedStages(invoice, orderBase, execution, group.getValue(), "CANCEL-DIRECT",
                        outbound.getBillId(), saleOrderId, reverseOutbound);
            }
        }
    }

    /**
     * 查询逆向阶段行。
     *
     * <p>出库冲销场景（includeClosed=true）走物理出库视图，只看已出库事实；撤销拣货等未出库
     * 场景（includeClosed=false）走分配层视图，且必须同时携带执行行与 SKU 才能命中
     * “按执行行收敛”分支（执行单据锚点传空），查到锚定出运计划单（18）的分配；
     * 缺 SKU 时回退按执行单据锚点查询。跨销售订单合并单一次按全部子单身份查询，
     * 事实自带占用单据身份，按其解析行归属订单。</p>
     *
     * @param identitiesByOrder 按销售订单隔离的占用身份（查询键复数 sourceBills）
     * @param skuPdIds          SKU 产品 ID 集合，与执行行同时非空才按执行行收敛
     * @param includeClosed     true 走物理出库视图，false 走分配层视图
     */
    private List<ReverseStageLine> executionStages(WmsInvoiceBase invoice, ExecutionBillInfoDto execution,
                                                   Set<Long> executionLineIds, Set<Long> skuPdIds,
                                                   Boolean includeClosed,
                                                   Map<Long, OrderSourceIdentity> identitiesByOrder) {
        if (executionLineIds.isEmpty()) {
            return List.of();
        }
        OutboundExecutionInventoryBatchQueryReqDto query =
                new OutboundExecutionInventoryBatchQueryReqDto();
        query.setOrgId(invoice.getOrgId());
        // 合并单多占用单据一次查询：与分配写入键同口径，普通单等价于单数 sourceBill
        query.setSourceBills(identitiesByOrder.values().stream()
                .map(identity -> toSourceBill(identity.sourceBase())).collect(Collectors.toList()));
        query.setExecutionBill(execution);
        query.setExecutionBillProductIds(new ArrayList<>(executionLineIds));
        if (skuPdIds != null && !skuPdIds.isEmpty()) {
            query.setSkuPdIds(new ArrayList<>(skuPdIds));
        }
        query.setIncludeClosed(includeClosed);
        // WMS 返回的占用单据是源单身份（售后补发链路=售后单），身份键在销售订单域（产品行 saleOrderId），
        // 事实行归属订单翻译到身份键后再进入分组与幂等操作号派生，与正向提交保持同一键域
        Map<Long, Long> identityKeyBySourceOrderId = new HashMap<>();
        identitiesByOrder.forEach((identityKey, identity) -> identityKeyBySourceOrderId
                .put(identity.sourceBase().getSourceOrderId(), identityKey));
        Map<String, ReverseStageLine> stages = new HashMap<>();
        for (OutboundExecutionInventoryRespDto item :
                wmsInvRemoteQueryService.outboundExecutionInventoryBatchQuery(query)) {
            if (!executionLineIds.contains(item.getExecutionLineId())) {
                continue;
            }
            // 未知占用单据保持原值，由 stagesByOrder 的已知订单集合校验拒绝
            Long saleOrderKey = item.getSourceBill() == null ? null : identityKeyBySourceOrderId
                    .getOrDefault(item.getSourceBill().getBusinessBillId(), item.getSourceBill().getBusinessBillId());
            ReverseStageLine line = new ReverseStageLine(
                    saleOrderKey,
                    item.getSourceLineId(), item.getExecutionLineId(),
                    item.getPdId(), item.getSkuPdId(), item.getStockUpType(), defaultQuantity(item.getUnpickedQty()),
                    defaultQuantity(item.getPickedPendingQty()), defaultQuantity(item.getOutboundQty()));
            stages.merge(line.lineKey(), line, ReverseStageLine::merge);
        }
        return new ArrayList<>(stages.values());
    }

    /**
     * 把逆向阶段行按占用身份归属的销售订单分组；事实身份不在已知订单集合内视为脏数据。
     */
    private Map<Long, List<ReverseStageLine>> stagesByOrder(List<ReverseStageLine> stages,
                                                            Map<Long, OrderSourceIdentity> identitiesByOrder) {
        Map<Long, List<ReverseStageLine>> result = new LinkedHashMap<>();
        for (ReverseStageLine stage : stages) {
            if (stage.saleOrderId() == null || !identitiesByOrder.containsKey(stage.saleOrderId())) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, stage.lineKey(),
                        stage.saleOrderId());
            }
            result.computeIfAbsent(stage.saleOrderId(), key -> new ArrayList<>()).add(stage);
        }
        return result;
    }

    /**
     * 构建（销售订单, 产品 ID）到出运计划单产品行 ID 的映射，逆向查询行锚与正向分配写入键同口径。
     */
    private Map<String, Long> invoiceProductByOrderPd(Map<Long, OrderSourceIdentity> identitiesByOrder) {
        Map<String, Long> result = new HashMap<>();
        identitiesByOrder.forEach((saleOrderId, identity) ->
                identity.invoiceProductByPd().forEach((pdId, invoiceProductId) ->
                        result.put(saleOrderId + ":" + pdId, invoiceProductId)));
        return result;
    }

    private void reversePackingShipment(WmsInvoiceBase invoice, WmsInvoiceBase orderBase, Long saleOrderId,
                                        WmsOutboundDeliveryBase outbound, List<ReverseStageLine> stages,
                                        Map<String, WmsOutboundDeliveryProduct> outboundByOrderPd) {
        List<ReverseLine> lines = new ArrayList<>();
        for (ReverseStageLine stage : stages) {
            if (stage.outboundQty().signum() <= 0) {
                continue;
            }
            WmsOutboundDeliveryProduct outboundProduct = outboundByOrderPd.get(
                    stage.saleOrderId() + ":" + stage.pdId());
            if (outboundProduct == null) {
                throw new ServiceException(WmsErrorCode.WMS_BATCH_LINE_UNMATCHED, outbound.getBillId(),
                        stage.lineKey());
            }
            // 冲销行锚=出库单产品行（出库流水写入键），与查询行锚（出运计划单产品行）分离
            lines.add(new ReverseLine(stage.sourceProductId(), outboundProduct.getOutboundDeliveryProductId(),
                    stage.pdId(), stage.skuPdId(), stage.stockUpType(), stage.outboundQty(), stage.lineKey()));
        }
        // 正向出库操作号按订单派生（OUTBOUND-{billId}-{saleOrderId}），冲销按同一规则成对回溯
        reverseShipment(invoice, orderBase, executionBill(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(),
                        outbound.getBillId(), outbound.getBillCode(), outbound.getPreparedBy()), lines,
                operationId("OUTBOUND", outbound.getBillId()) + "-" + saleOrderId,
                "REVERSE-OUTBOUND", outbound.getBillId(), saleOrderId);
    }

    private void reverseShipment(WmsInvoiceBase invoice, WmsInvoiceBase orderBase,
                                 ExecutionBillInfoDto execution, List<ReverseLine> lines,
                                 String originalOperationId, String branch, Long executionId, Long saleOrderId) {
        if (lines.isEmpty()) {
            return;
        }
        ShipmentReverseReqDto data = new ShipmentReverseReqDto();
        data.setSourceBill(toSourceBill(orderBase));
        // 源头单据=该订单链路最初的销售订单（内销/出口），冲销流水沿用同一源头
        data.setOriginSourceBill(toOriginSourceBill(orderBase));
        data.setExecutionBill(execution);
        data.setOriginalOutboundOperationId(originalOperationId);
        data.setReverseReasonCode(CANCEL_REASON_CODE);
        data.setReverseItems(lines.stream().map(this::reverseItem).toList());
        String operationId = operationId(branch, executionId) + "-" + saleOrderId;
        ShipmentReverseRespDto result = requireRemoteData(remoteWmsOperateService.reverseShipment(
                operation(operationId, invoice.getOrgId(), effectiveAt(invoice.getUpdateTime(), invoice.getBillCode()), data)));
        validateReverseResult(result.getOperationId(), result.getItems().stream().collect(Collectors.toMap(
                        ShipmentReverseItemRespDto::getLineKey, ShipmentReverseItemRespDto::getReversedQuantity)),
                operationId, lines.stream().collect(Collectors.toMap(ReverseLine::lineKey, ReverseLine::quantity)));
        settleReverseOutboundCost(invoice, lines, operationId, branch, executionId);
    }

    private void settleReverseOutboundCost(WmsInvoiceBase invoice, List<ReverseLine> lines,
                                           String operationId, String branch, Long executionId) {
        Integer warehouseType = "REVERSE-DIRECT".equals(branch)
                ? WarehouseTypeEnum.FACTORY_DIRECT.getValue() : WarehouseTypeEnum.STANDARD.getValue();
        List<CostExpectedLine> expectedLines = new ArrayList<>();
        List<CostBusinessAmountLine> amountLines = new ArrayList<>();
        for (ReverseLine line : lines) {
            CostExpectedLine expected = new CostExpectedLine();
            expected.setLineKey(line.lineKey());
            expected.setSourceLineId(line.sourceProductId());
            expected.setExecutionLineId(line.executionProductId());
            expected.setPdId(line.pdId());
            expected.setSkuPdId(line.skuPdId());
            expected.setWarehouseType(warehouseType);
            // 冲销行同样按备货方式拆分，与原出库事实的成本范围对齐以区分行身份
            expected.setCostScopeType(CostExpectedLine.costScopeOfStockUpType(line.stockUpType()));
            expected.setExpectedQuantity(line.quantity());
            expectedLines.add(expected);
            CostBusinessAmountLine amount = new CostBusinessAmountLine();
            amount.setLineKey(line.lineKey());
            amount.setBusinessAmount(BigDecimal.ZERO);
            amountLines.add(amount);
        }
        CostEventCommand command = new CostEventCommand();
        command.setEventType(CostEventType.REVERSE_OUTBOUND);
        command.setOperationId(operationId);
        command.setExpectedLines(expectedLines);
        command.setBusinessAmountLines(amountLines);
        command.setCurrency(invoice.getCurrencyName());
        command.setTenantId(invoice.getTenantId());
        command.setOrgId(invoice.getOrgId());
        command.setBusinessSourceType(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue());
        command.setBusinessSubType(warehouseType);
        costOrchestrationService.settleReverse(command);
        log.info("销售{}出库成本逆向完成，invoiceId={}，executionId={}，operationId={}",
                warehouseType.equals(WarehouseTypeEnum.FACTORY_DIRECT.getValue()) ? "直发" : "普通",
                invoice.getInvoiceId(), executionId, operationId);
    }

    private ShipmentReverseItemDto reverseItem(ReverseLine line) {
        ShipmentReverseItemDto item = new ShipmentReverseItemDto();
        SourceBillProductInfoDto source = new SourceBillProductInfoDto();
        source.setSourceBillPdId(line.sourceProductId());
        source.setLineKey(line.lineKey());
        ExecutionBillProductInfoDto execution = new ExecutionBillProductInfoDto();
        execution.setExecutionBillPdId(line.executionProductId());
        execution.setLineKey(line.lineKey());
        item.setSourceBillProduct(source);
        item.setExecutionBillProduct(execution);
        item.setPdId(line.pdId());
        item.setSkuPdId(line.skuPdId());
        item.setReverseQuantity(line.quantity());
        return item;
    }

    /**
     * 撤销拣货执行上下文：占用身份、执行单据身份、分配锚点与本提交周期成对的操作号。
     *
     * @param sourceBase 行所属销售订单的占用身份载体（合并单为对应子单，普通单为出运计划自身）
     * @param execution 撤销拣货流水节点对应的执行单据身份（拣配包装单）
     * @param allocationExecutionBill 分配加载锚点对应的执行单据身份（出运计划单，与分配写入键一致）
     * @param originalPickOperationId 本提交周期内原拣货操作号，供 WMS 校验流水成对关系
     * @param cancelOperationId 本次撤销拣货操作号
     */
    private record PickCancelStageContext(WmsInvoiceBase sourceBase,
                                          ExecutionBillInfoDto execution,
                                          ExecutionBillInfoDto allocationExecutionBill,
                                          String originalPickOperationId, String cancelOperationId) {
    }

    private void cancelPickedStages(WmsInvoiceBase invoice, PickCancelStageContext cancelContext,
                                    List<ReverseStageLine> stages, boolean reversedOutbound) {
        List<ReverseLine> lines = stages.stream().map(stage -> new ReverseLine(stage.sourceProductId(),
                        stage.executionProductId(), stage.pdId(), stage.skuPdId(), stage.stockUpType(),
                        stage.pickedPendingQty().add(reversedOutbound ? stage.outboundQty() : BigDecimal.ZERO),
                        stage.lineKey()))
                .filter(line -> line.quantity().signum() > 0).toList();
        if (lines.isEmpty()) {
            return;
        }
        PickCancelReqDto data = new PickCancelReqDto();
        data.setReservationBill(reservationBill(cancelContext.sourceBase()));
        data.setExecutionBill(cancelContext.execution());
        // 撤销拣货流水节点=拣配包装单；分配加载锚点=出运计划单（与分配写入键一致）。
        data.setAllocationExecutionBill(cancelContext.allocationExecutionBill());
        data.setOriginalPickOperationId(cancelContext.originalPickOperationId());
        data.setCancelReasonCode(CANCEL_REASON_CODE);
        data.setCancelItems(lines.stream().map(this::pickCancelItem).toList());
        PickCancelRespDto result = requireRemoteData(remoteWmsOperateService.cancelPick(
                operation(cancelContext.cancelOperationId(), invoice.getOrgId(),
                        effectiveAt(invoice.getUpdateTime(), invoice.getBillCode()), data)));
        validateReverseResult(result.getOperationId(), result.getItems().stream().collect(Collectors.toMap(
                        PickCancelItemRespDto::getLineKey, PickCancelItemRespDto::getCanceledQuantity)),
                cancelContext.cancelOperationId(),
                lines.stream().collect(Collectors.toMap(ReverseLine::lineKey, ReverseLine::quantity)));
    }

    private PickCancelItemDto pickCancelItem(ReverseLine line) {
        PickCancelItemDto item = new PickCancelItemDto();
        ReservationBillProductInfoDto reservation = new ReservationBillProductInfoDto();
        reservation.setReservationBillPdId(line.sourceProductId());
        reservation.setLineKey(line.lineKey());
        ExecutionBillProductInfoDto execution = new ExecutionBillProductInfoDto();
        execution.setExecutionBillPdId(line.executionProductId());
        execution.setLineKey(line.lineKey());
        item.setReservationBillProduct(reservation);
        item.setExecutionBillProduct(execution);
        item.setPdId(line.pdId());
        item.setSkuPdId(line.skuPdId());
        item.setStockUpType(line.stockUpType());
        item.setCancelQuantity(line.quantity());
        return item;
    }

    private void cancelUnpickedStages(WmsInvoiceBase invoice, WmsInvoiceBase orderBase,
                                      ExecutionBillInfoDto execution, List<ReverseStageLine> stages,
                                      String branch, Long executionId, Long saleOrderId,
                                      boolean reversedOutbound) {
        List<CancelLine> lines = stages.stream().map(stage -> new CancelLine(stage.sourceProductId(),
                        stage.pdId(), stage.skuPdId(), stage.unpickedQty().add(stage.pickedPendingQty())
                        .add(reversedOutbound ? stage.outboundQty() : BigDecimal.ZERO),
                        stage.executionProductId(), stage.stockUpType(), stage.lineKey()))
                .filter(line -> line.quantity().signum() > 0).toList();
        cancel(invoice, orderBase, execution, lines, operationId(branch, executionId) + "-" + saleOrderId);
    }

    private void validateReverseResult(String actualOperationId, Map<String, BigDecimal> actual,
                                       String expectedOperationId, Map<String, BigDecimal> expected) {
        if (!Objects.equals(actualOperationId, expectedOperationId)) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_OPERATION_MISMATCH, expectedOperationId,
                    actualOperationId);
        }
        if (actual == null || actual.size() != expected.size()) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH, expected.size(),
                    actual == null ? 0 : actual.size());
        }
        expected.forEach((key, quantity) -> {
            if (actual.get(key) == null) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, key);
            }
            if (actual.get(key).compareTo(quantity) != 0) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH, key, quantity,
                        actual.get(key));
            }
        });
    }

    /**
     * 按 WMS 已登记分配事实取消未拣分配（合并单按订单拆分请求，操作号带订单后缀）。
     */
    private void cancel(WmsInvoiceBase invoice, WmsInvoiceBase orderBase, ExecutionBillInfoDto executionBill,
                        List<CancelLine> lines, String operationId) {
        if (lines.isEmpty()) {
            return;
        }
        AllocationCancelReqDto data = new AllocationCancelReqDto();
        data.setReservationBill(reservationBill(orderBase));
        data.setExecutionBill(executionBill);
        data.setCancelReasonCode(CANCEL_REASON_CODE);
        data.setCancelItems(lines.stream().map(this::cancelItem).toList());
        AllocationCancelRespDto result = requireRemoteData(remoteWmsOperateService.cancelAllocation(
                operation(operationId, invoice.getOrgId(), effectiveAt(invoice.getUpdateTime(), invoice.getBillCode()), data)));
        validateCancel(result, operationId, lines);
    }

    private AllocationCancelItemDto cancelItem(CancelLine line) {
        AllocationCancelItemDto item = new AllocationCancelItemDto();
        ReservationBillProductInfoDto reservationProduct = new ReservationBillProductInfoDto();
        reservationProduct.setReservationBillPdId(line.sourceProductId());
        reservationProduct.setLineKey(line.lineKey());
        ExecutionBillProductInfoDto executionProduct = new ExecutionBillProductInfoDto();
        executionProduct.setExecutionBillPdId(line.executionProductId());
        executionProduct.setLineKey(line.lineKey());
        item.setReservationBillProduct(reservationProduct);
        item.setExecutionBillProduct(executionProduct);
        item.setPdId(line.pdId());
        item.setSkuPdId(line.skuPdId());
        item.setStockUpType(line.stockUpType());
        item.setCancelQuantity(line.quantity());
        return item;
    }

    private void validateCancel(AllocationCancelRespDto result, String operationId, List<CancelLine> lines) {
        if (result == null) {
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        if (!Objects.equals(operationId, result.getOperationId())) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_OPERATION_MISMATCH, operationId,
                    result.getOperationId());
        }
        if (result.getItems() == null || result.getItems().size() != lines.size()) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH, lines.size(),
                    result.getItems() == null ? 0 : result.getItems().size());
        }
        Map<String, CancelLine> expected = lines.stream().collect(Collectors.toMap(CancelLine::lineKey,
                Function.identity()));
        Set<String> returned = new HashSet<>();
        result.getItems().forEach(item -> {
            CancelLine line = expected.get(item.getLineKey());
            if (line == null || !returned.add(item.getLineKey())) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, item.getLineKey());
            }
            if (item.getCanceledQuantity() == null
                    || item.getCanceledQuantity().compareTo(line.quantity()) != 0) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH, item.getLineKey(),
                        line.quantity(), item.getCanceledQuantity());
            }
        });
    }

    /**
     * 加载单张源单的产品行映射：源单 SPU 产品 ID 到源单产品行 ID。
     *
     * <p>仅加载传入源单自身的产品行；合并场景由 {@link #sourceProductsByOrder(WmsInvoiceBase)}
     * 按子单逐张加载，同一产品跨源销售订单时各订单映射独立、互不撞键。</p>
     *
     * @param sourceBase 单张出运计划源单（合并场景为子单）
     * @return 源单 SPU 产品 ID 到源单产品行 ID 的映射
     */
    public Map<Long, Long> sourceProducts(WmsInvoiceBase sourceBase) {
        Map<Long, Long> result = new HashMap<>();
        loadOneSourceProducts(sourceBase, result);
        return result;
    }

    /**
     * 按销售订单加载源单产品行映射：合并单每个子单各自持有自己的映射，
     * 同一产品出现在多张源销售订单时按订单独立解析；普通单等价于单订单。
     *
     * @param invoice 出运计划单（合并场景为母单）
     * @return key 为销售订单 ID，value 为该订单 pdId 到源单产品行 ID 的映射
     */
    public Map<Long, Map<Long, Long>> sourceProductsByOrder(WmsInvoiceBase invoice) {
        Map<Long, Map<Long, Long>> result = new LinkedHashMap<>();
        for (WmsInvoiceBase sourceBase : mergeSourceBases(invoice)) {
            // 键取销售订单域身份键，与产品行 saleId 检索口径一致（售后补发链路）
            result.put(orderIdentityKey(sourceBase), sourceProducts(sourceBase));
        }
        return result;
    }

    /**
     * 加载单张源单的产品行映射。
     *
     * @param invoice 单张出运计划单（合并场景为子单）
     * @param result  汇总结果
     */
    private void loadOneSourceProducts(WmsInvoiceBase invoice, Map<Long, Long> result) {
        if (Objects.equals(invoice.getSourceOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            bizDomesticOrderProductService.getProductDetailListByOrderId(invoice.getSourceOrderId())
                    .forEach(product -> putSourceProduct(result, invoice.getSourceOrderId(), product.getPdId(),
                            product.getId()));
        } else if (Objects.equals(invoice.getSourceOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            bizExportOrderProductService.getProductDetailListByOrderId(invoice.getSourceOrderId())
                    .forEach(product -> putSourceProduct(result, invoice.getSourceOrderId(), product.getPdId(),
                            product.getId()));
        } else if (Objects.equals(invoice.getSourceOrderType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            bizAfterSalesOrderProductSpuService.list(new LambdaQueryWrapper<BizAfterSalesOrderProductSpu>()
                            .eq(BizAfterSalesOrderProductSpu::getBillId, invoice.getSourceOrderId()))
                    .forEach(product -> putSourceProduct(result, invoice.getSourceOrderId(), product.getPdId(),
                            product.getId()));
        }
    }

    /**
     * 获取源单产品行的加载范围：合并单返回全部子单，普通单返回自身。
     *
     * @param invoice 出运计划单
     * @return 参与加载源单产品行的单据集合
     */
    private List<WmsInvoiceBase> mergeSourceBases(WmsInvoiceBase invoice) {
        if (!Objects.equals(invoice.getInvoiceType(), BizOrderRelateTypeEnum.MERGE.getValue())) {
            return List.of(invoice);
        }
        List<WmsInvoiceBase> children = Optional.ofNullable(invoice.getChildren()).orElseGet(List::of);
        if (CollUtil.isEmpty(children)) {
            children = wmsInvoiceBaseMapper.selectList(new LambdaQueryWrapper<WmsInvoiceBase>()
                    .eq(WmsInvoiceBase::getParentId, invoice.getInvoiceId()));
        }
        if (CollUtil.isEmpty(children)) {
            throw new ServiceException(WmsErrorCode.WMS_MERGE_CHILDREN_MISSING, invoice.getInvoiceId());
        }
        return children;
    }

    /**
     * 写入源单产品行映射，同一产品出现多个产品行时无法唯一映射。
     *
     * @param products      源单产品行映射
     * @param sourceOrderId 源单订单 ID，用于错误定位
     * @param pdId          SPU 产品 ID
     * @param productId     源单产品行 ID
     */
    private void putSourceProduct(Map<Long, Long> products, Long sourceOrderId, Long pdId, Long productId) {
        if (products.putIfAbsent(pdId, productId) != null) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_PRODUCT_AMBIGUOUS, sourceOrderId, pdId);
        }
    }

    /**
     * 计划数量、直发或非直发任一大于 0 才参与分配。
     *
     * @param sku 出运SKU
     * @return 是否有分配数量
     */
    private boolean hasAllocationQuantity(WmsInvoiceProductSku sku) {
        return defaultQuantity(sku.getSkuPlannedShipmentCount()).signum() > 0
                || defaultQuantity(sku.getDirectDeliveryNum()).signum() > 0
                || defaultQuantity(sku.getNonDirectDeliveryNum()).signum() > 0;
    }

    /**
     * 出运SKU备货方式，空值按库存处理。
     *
     * @param sku 出运SKU
     * @return 备货方式
     */
    private Integer stockUpType(WmsInvoiceProductSku sku) {
        return sku.getStockUp() == null ? BizPdStockUpEnum.REPERTORY.getStockUp() : sku.getStockUp();
    }

    /**
     * 将出运 SKU 写入精确备货桶；混合备货按 WMS 当前承诺数量拆分，禁止把同一数量复制到多个桶。
     */
    private void addBuckets(Map<String, LinkedHashMap<Integer, InvoiceStockUpBucket>> grouped,
                            String key, WmsInvoiceProductSku sku,
                            Map<String, InventoryCommitmentSummaryRespDto> commitments) {
        Integer stockUp = stockUpType(sku);
        if (!List.of(BizPdStockUpEnum.REPERTORY_PURCHASE.getStockUp(),
                BizPdStockUpEnum.REPERTORY_PRODUCTION.getStockUp(),
                BizPdStockUpEnum.REPERTORY_OUTSOURCING.getStockUp()).contains(stockUp)) {
            addBucket(grouped, key, stockUp, sku.getSkuPlannedShipmentCount(), sku.getDirectDeliveryNum(),
                    sku.getNonDirectDeliveryNum());
            return;
        }
        if (commitments == null || commitments.isEmpty()) {
            throw new ServiceException(WmsErrorCode.WMS_COMMITMENT_SUMMARY_INVALID, sku.getSkuPdId());
        }
        Integer dedicatedType = stockUp == 3 ? 1 : stockUp == 4 ? 2 : 5;
        BigDecimal remainingDirect = defaultQuantity(sku.getDirectDeliveryNum());
        BigDecimal remainingNonDirect = defaultQuantity(sku.getNonDirectDeliveryNum());
        BigDecimal dedicatedDirect = commitmentQuantity(commitments, dedicatedType,
                WarehouseTypeEnum.FACTORY_DIRECT.getValue());
        BigDecimal dedicatedNonDirect = commitmentQuantity(commitments, dedicatedType,
                WarehouseTypeEnum.STANDARD.getValue());
        BigDecimal publicNonDirect = commitmentQuantity(commitments, BizPdStockUpEnum.REPERTORY.getStockUp(),
                WarehouseTypeEnum.STANDARD.getValue());
        BigDecimal direct = remainingDirect.min(dedicatedDirect);
        // 组合备货遵循 WMS 的既有优先级：先消费本单专项，再回退公共库存。
        BigDecimal nonDirectDedicated = remainingNonDirect.min(dedicatedNonDirect);
        BigDecimal nonDirectPublic = remainingNonDirect.subtract(nonDirectDedicated).min(publicNonDirect);
        if (direct.compareTo(remainingDirect) != 0
                || nonDirectPublic.add(nonDirectDedicated).compareTo(remainingNonDirect) != 0) {
            throw new ServiceException(WmsErrorCode.WMS_COMMITMENT_SUMMARY_INVALID, sku.getSkuPdId());
        }
        addBucket(grouped, key, BizPdStockUpEnum.REPERTORY.getStockUp(), nonDirectPublic, BigDecimal.ZERO,
                nonDirectPublic);
        addBucket(grouped, key, dedicatedType, direct.add(nonDirectDedicated), direct, nonDirectDedicated);
    }

    private void addBucket(Map<String, LinkedHashMap<Integer, InvoiceStockUpBucket>> grouped, String key,
                           Integer stockUpType, BigDecimal planned, BigDecimal direct, BigDecimal nonDirect) {
        if (defaultQuantity(planned).signum() <= 0 && defaultQuantity(direct).signum() <= 0
                && defaultQuantity(nonDirect).signum() <= 0) {
            return;
        }
        InvoiceStockUpBucket bucket = grouped.computeIfAbsent(key, ignored -> new LinkedHashMap<>())
                .computeIfAbsent(stockUpType, InvoiceStockUpBucket::new);
        bucket.add(planned, direct, nonDirect);
    }

    private BigDecimal commitmentQuantity(Map<String, InventoryCommitmentSummaryRespDto> commitments,
                                          Integer stockUpType, Integer warehouseType) {
        InventoryCommitmentSummaryRespDto summary = commitments.get(stockUpType + ":" + warehouseType);
        return summary == null ? BigDecimal.ZERO : defaultQuantity(summary.getCurrentOccupiedQty());
    }

    private Map<String, Map<String, InventoryCommitmentSummaryRespDto>> mixedCommitmentSummaries(
            WmsInvoiceBase invoice, List<WmsInvoiceProduct> products,
            Map<Long, Map<Long, Long>> sourceProductsByOrder) {
        List<WmsInvoiceProduct> refProducts = new ArrayList<>();
        List<WmsInvoiceProductSku> refSkus = new ArrayList<>();
        List<Long> refSourceProductIds = new ArrayList<>();
        if (invoice == null) {
            if (products.stream().filter(product -> !CollUtil.isEmpty(product.getSkuList()))
                    .flatMap(product -> product.getSkuList().stream())
                    .anyMatch(sku -> List.of(3, 4, 6).contains(stockUpType(sku)))) {
                // 无出运计划上下文却存在混合备货 SKU，行级 SKU 标识在 lambda 外不可得，按业务名词定位
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, "invoice", "混合备货SKU");
            }
            return Map.of();
        }
        ReservationBillInfoDto bill = reservationBill(invoice);
        for (WmsInvoiceProduct product : products) {
            if (CollUtil.isEmpty(product.getSkuList())) {
                continue;
            }
            // 合并单同一产品可跨订单各占一行，源单行必须按产品行所属销售订单解析
            Map<Long, Long> sourceProductByPd = sourceProductsByOrder.get(product.getSaleId());
            Long sourceProductId = sourceProductByPd == null ? null : sourceProductByPd.get(product.getPdId());
            for (WmsInvoiceProductSku sku : product.getSkuList()) {
                if (sourceProductId == null || !List.of(3, 4, 6).contains(stockUpType(sku))) {
                    continue;
                }
                refProducts.add(product);
                refSkus.add(sku);
                refSourceProductIds.add(sourceProductId);
            }
        }
        if (refSkus.isEmpty()) {
            return Map.of();
        }
        List<InventoryCommitmentSummaryQueryItemDto> items = new ArrayList<>();
        for (int index = 0; index < refSkus.size(); index++) {
            WmsInvoiceProduct product = refProducts.get(index);
            WmsInvoiceProductSku sku = refSkus.get(index);
            Long sourceProductId = refSourceProductIds.get(index);
            Integer mixed = stockUpType(sku);
            Integer dedicated = mixed == 3 ? 1 : mixed == 4 ? 2 : 5;
            for (Integer exact : List.of(0, dedicated)) {
                for (Integer warehouse : exact == 0 ? List.of(WarehouseTypeEnum.STANDARD.getValue())
                        : List.of(WarehouseTypeEnum.STANDARD.getValue(), WarehouseTypeEnum.FACTORY_DIRECT.getValue())) {
                    InventoryCommitmentSummaryQueryItemDto item = new InventoryCommitmentSummaryQueryItemDto();
                    item.setRequestKey(sourceProductId + ":" + sku.getSkuPdId() + ":" + exact + ":" + warehouse);
                    item.setReservationBill(bill);
                    item.setReservationBillProduct(reservationProduct(sourceProductId, sku, exact));
                    item.setPdId(product.getPdId());
                    item.setSkuPdId(sku.getSkuPdId());
                    item.setStockUpType(exact);
                    item.setWarehouseType(warehouse);
                    items.add(item);
                }
            }
        }
        InventoryCommitmentSummaryBatchQueryReqDto request = new InventoryCommitmentSummaryBatchQueryReqDto();
        request.setOrgId(invoice.getOrgId());
        request.setItems(items);
        List<InventoryCommitmentSummaryRespDto> responses = wmsInvRemoteQueryService
                .inventoryCommitmentSummaryBatchQuery(request);
        if (responses == null || responses.size() != items.size()) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH, items.size(),
                    responses == null ? 0 : responses.size());
        }
        for (InventoryCommitmentSummaryRespDto item : responses) {
            if (item == null || !"NORMAL".equals(item.getDataStatus())) {
                throw new ServiceException(WmsErrorCode.WMS_COMMITMENT_SUMMARY_INVALID,
                        item == null ? "空响应行" : item.getRequestKey());
            }
        }
        Map<String, InventoryCommitmentSummaryRespDto> responseByRequestKey = responses.stream()
                .collect(Collectors.toMap(InventoryCommitmentSummaryRespDto::getRequestKey, Function.identity(),
                        (left, right) -> {
                            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID,
                                    left.getRequestKey());
                        }));
        Map<String, Map<String, InventoryCommitmentSummaryRespDto>> result = new HashMap<>();
        for (int index = 0; index < refSkus.size(); index++) {
            WmsInvoiceProduct product = refProducts.get(index);
            WmsInvoiceProductSku sku = refSkus.get(index);
            Map<String, InventoryCommitmentSummaryRespDto> current = new HashMap<>();
            Integer dedicated = stockUpType(sku) == 3 ? 1 : stockUpType(sku) == 4 ? 2 : 5;
            for (Integer exact : List.of(0, dedicated)) {
                for (Integer warehouse : exact == 0 ? List.of(WarehouseTypeEnum.STANDARD.getValue())
                        : List.of(WarehouseTypeEnum.STANDARD.getValue(), WarehouseTypeEnum.FACTORY_DIRECT.getValue())) {
                    String requestKey = refSourceProductIds.get(index) + ":" + sku.getSkuPdId() + ":"
                            + exact + ":" + warehouse;
                    InventoryCommitmentSummaryRespDto response = responseByRequestKey.get(requestKey);
                    if (response == null) {
                        throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, requestKey);
                    }
                    current.put(exact + ":" + warehouse, response);
                }
            }
            result.put(productSkuKey(product.getPdId(), sku.getSkuPdId(), product.getSaleId(),
                    product.getSaleType()), current);
        }
        return result;
    }

    private ReservationBillProductInfoDto reservationProduct(Long sourceProductId, WmsInvoiceProductSku sku,
                                                             Integer stockUpType) {
        ReservationBillProductInfoDto product = new ReservationBillProductInfoDto();
        product.setReservationBillPdId(sourceProductId);
        product.setLineKey(sourceProductId + ":" + sku.getSkuPdId() + ":" + stockUpType);
        return product;
    }

    /**
     * 按产品SKU取出有量备货桶，数量必须等于下游执行行数量。
     *
     * @param bucketsByProduct 有量备货桶
     * @param productKey       产品 SKU 来源身份键
     * @param quantity         下游执行数量
     * @param quantityOf       从备货桶取本次数量
     * @return 有量备货桶
     */
    public List<InvoiceStockUpBucket> matchStockUpBuckets(
            Map<String, List<InvoiceStockUpBucket>> bucketsByProduct, String productKey, BigDecimal quantity,
            Function<InvoiceStockUpBucket, BigDecimal> quantityOf) {
        List<InvoiceStockUpBucket> buckets = bucketsByProduct.getOrDefault(
                productKey, List.of()).stream()
                .filter(bucket -> defaultQuantity(quantityOf.apply(bucket)).signum() > 0)
                .toList();
        BigDecimal expected = defaultQuantity(quantity);
        BigDecimal actual = buckets.stream().map(quantityOf).map(this::defaultQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (buckets.isEmpty()) {
            throw new ServiceException(WmsErrorCode.WMS_COMMITMENT_SUMMARY_INVALID, productKey);
        }
        if (actual.compareTo(expected) != 0) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_QUANTITY_MISMATCH, productKey, "备货桶合计",
                    expected, actual);
        }
        return buckets;
    }

    private record PackingAllocationContext(WmsPackingBase packing, WmsInvoiceBase invoice,
                                            Map<Long, OrderSourceIdentity> identitiesByOrder,
                                            List<PackingDemandLine> demands,
                                            List<AllocatedInventoryRespDto> allocations) {
    }

    /**
     * 按销售订单隔离的占用与执行行身份：合并单每个子单各自持有占用四元组、
     * 源单行映射与出运产品行映射；普通单等价于单个子单。
     *
     * @param sourceBase          子单源单（销售/售后订单）
     * @param sourceProductByPd   源单 SPU 产品行映射（pdId → 源单产品行 ID）
     * @param invoiceProductByPd  出运计划产品行映射（pdId → 出运产品行 ID）
     */
    private record OrderSourceIdentity(WmsInvoiceBase sourceBase,
                                       Map<Long, Long> sourceProductByPd,
                                       Map<Long, Long> invoiceProductByPd) {
    }

    private record PackingDemandLine(Long sourceProductId, Long pdId, Long skuPdId, String skuPdCode,
                                     BigDecimal quantity, Long packingProductId,
                                     Long saleOrderId, Long invoiceProductId) {
        String key() {
            return sourceProductId + ":" + skuPdId + ":" + invoiceProductId;
        }
    }

    private record PackingPickLine(PackingDemandLine demand, Integer stockUpType, Integer warehouseType,
                                   BigDecimal quantity) {
        String lineKey() {
            return demand.sourceProductId() + ":" + demand.skuPdId() + ":" + stockUpType
                    + ":" + demand.packingProductId() + ":NORMAL:" + warehouseType;
        }
    }

    private record OutboundShipmentContext(WmsInvoiceBase invoice, WmsPackingBase packing,
                                           Map<Long, OrderSourceIdentity> identitiesByOrder,
                                           List<OutboundShipmentLine> lines) {
    }

    private record OutboundShipmentLine(Long sourceProductId, Long outboundProductId, Long packingProductId,
                                        Long pdId, Long skuPdId, Integer stockUpType, BigDecimal quantity,
                                        String lineKey, Long saleOrderId, Long invoiceProductId,
                                        Long pickingExecutionLineId, Long originalPickingRecordId,
                                        String originalPickOperationId) {
    }

    private record CancelLine(Long sourceProductId, Long pdId, Long skuPdId, BigDecimal quantity,
                              Long executionProductId, Integer stockUpType, String lineKey) {
    }

    private record ReverseStageLine(Long saleOrderId, Long sourceProductId, Long executionProductId,
                                    Long pdId, Long skuPdId, Integer stockUpType,
                                    BigDecimal unpickedQty, BigDecimal pickedPendingQty, BigDecimal outboundQty) {
        String lineKey() {
            return sourceProductId + ":" + skuPdId + ":" + stockUpType + ":" + executionProductId;
        }

        ReverseStageLine merge(ReverseStageLine other) {
            if (!Objects.equals(saleOrderId, other.saleOrderId)
                    || !Objects.equals(sourceProductId, other.sourceProductId)
                    || !Objects.equals(executionProductId, other.executionProductId)
                    || !Objects.equals(pdId, other.pdId) || !Objects.equals(skuPdId, other.skuPdId)
                    || !Objects.equals(stockUpType, other.stockUpType)) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, lineKey());
            }
            return new ReverseStageLine(saleOrderId, sourceProductId, executionProductId, pdId, skuPdId,
                    stockUpType, unpickedQty.add(other.unpickedQty), pickedPendingQty.add(other.pickedPendingQty),
                    outboundQty.add(other.outboundQty));
        }
    }

    private record ReverseLine(Long sourceProductId, Long executionProductId, Long pdId, Long skuPdId,
                               Integer stockUpType, BigDecimal quantity, String lineKey) {
    }
}
