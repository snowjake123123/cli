package com.huake.erp.business.service.trace;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizOrderChangeRecord;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.enums.BizOrderStageEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.enums.BizInvoicedStatusEnum;
import com.huake.erp.business.enums.BizReceiptStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizDomesticOrderProcessService;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizOrderChangeRecordService;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.business.vo.resp.AfterSalesProductForSaleOrderRespVo;
import com.huake.erp.business.vo.resp.trace.BizCollectionRecordTraceVo;
import com.huake.erp.business.vo.resp.trace.BizPaymentRecordTraceVo;
import com.huake.erp.business.vo.resp.trace.BizProductEntryTraceCardVo;
import com.huake.erp.business.vo.resp.trace.BizProductEntryTraceVo;
import com.huake.erp.business.vo.resp.trace.BizStockingEntryTraceVo;
import com.huake.erp.business.vo.resp.trace.BizProductInvoiceOutboundVo;
import com.huake.erp.business.vo.resp.trace.BizProductOutboundTraceVo;
import com.huake.erp.business.vo.resp.trace.BizProductionEntryTraceVo;
import com.huake.erp.business.vo.resp.trace.BizPurchaseEntryTraceVo;
import com.huake.erp.business.vo.resp.trace.BizProductEntryTraceCommonVo;
import com.huake.erp.business.vo.resp.trace.BizRefundInfoForSaleAfterTraceVo;
import com.huake.erp.business.vo.resp.trace.BizReturnInfoForSaleAfterTraceVo;
import com.huake.erp.business.vo.resp.trace.BizSaleAfterTraceVo;
import com.huake.erp.business.vo.resp.trace.BizSalesOrderTraceStageVo;
import com.huake.erp.business.vo.resp.trace.PmOutsourcingEntryTraceVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.entity.FmsInvoiceStubWriteOffDetail;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.fms.service.FmsCollectionClaimService;
import com.huake.erp.fms.service.FmsInvoiceStubService;
import com.huake.erp.fms.service.FmsInvoiceStubWriteOffDetailService;
import com.huake.erp.fms.service.FmsInvoicingApplicationService;
import com.huake.erp.fms.service.FmsOutputInvoiceService;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceStubViewVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.pm.service.PmOutsourcingOrderQueryService;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdInfoInventoryService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import com.huake.erp.wms.service.WmsInvoiceProductService;
import com.huake.erp.wms.service.WmsInvoiceQueryService;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.wms.service.WmsSaleReturnEntryService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 内销订单跟踪 service
 *
 * @author xiaokang
 * @since 2025-03-05
 */
@Service
@Slf4j
public class BizDomesticOrderTraceService {
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;

    @Resource
    private BizDomesticOrderProcessService domesticOrderProcessService;

    @Resource
    private SysParamSettingService sysParamSettingService;

    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;

    @Resource
    private PdInfoSpuService pdInfoSpuService;

    @Resource
    private PdInfoDetailService pdInfoDetailService;

    @Resource
    private PdInfoInventoryService pdInfoInventoryService;

    @Resource
    private BizPurchaseOrderService purchaseOrderService;

    @Resource
    private BizProductionOrderBaseService productionOrderBaseService;

    @Resource
    private BizSupplyPlanProductService supplyPlanProductService;

    @Resource
    private BizOrderChangeRecordService orderChangeRecordService;

    @Resource
    private WmsInvoiceQueryService wmsInvoiceQueryService;

    @Resource
    private WmsInvoiceProductService wmsInvoiceProductService;

    @Resource
    private FmsCollectionClaimService collectionClaimService;

    @Resource
    private FmsInvoicingApplicationService invoicingApplicationService;

    @Resource
    private FmsOutputInvoiceService fmsOutputInvoiceService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;

    @Resource
    private WmsSaleReturnEntryService saleReturnEntryService;

    @Resource
    private WmsOutboundDeliveryBaseService outboundDeliveryBaseService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private BizSupplyPlanService supplyPlanService;
    @Resource
    private PmOutsourcingOrderQueryService pmOutsourcingOrderQueryService;

    @Resource
    private FmsInvoiceStubService fmsInvoiceStubService;

    @Resource
    private FmsInvoiceStubWriteOffDetailService fmsInvoiceStubWriteOffDetailService;

    /**
     * 内销订单各阶段状态跟踪
     *
     * @param orderId 内销订单id
     * @return {@link BaseResult }<{@link BizSalesOrderTraceStageVo }>
     */
    public BaseResult<BizSalesOrderTraceStageVo> traceStage(Long orderId) {
        BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.checkAndGetOrder(orderId);
        domesticOrderProcessService.setEntryStatusAndShipmentShatus(domesticOrderBase,
                domesticOrderProductService.getProductDetailListByOrderId(orderId));
        BizSalesOrderTraceStageVo traceStageVo = new BizSalesOrderTraceStageVo();
        // 销售订单状态
        traceStageVo.setOrderStatus(domesticOrderBase.getOrderStatus());
        traceStageVo.setOrderStageStatus(BizOrderStageEnum.convert(BizOrderStatusEnum.getEnumByValue(domesticOrderBase.getOrderStatus())).getStageStatus());
        // 备货阶段状态
        traceStageVo.setWarehousingStatus(domesticOrderBase.getWarehousingStatus());
        // 发货阶段状态
        traceStageVo.setShipmentStatus(domesticOrderBase.getShipmentStatus());
        // 查询供货方式
        Boolean hasSupplyPlan = supplyPlanService.validSaleOrderHasSupplyPlan(orderId);
        Set<Integer> stockUps;
        if (hasSupplyPlan) {
            stockUps = supplyPlanProductService.getStockUpBySaleId(orderId);
        } else {
            List<BizDomesticOrderProduct> domesticOrderProducts = domesticOrderProductService.getProductBaseListByOrderId(orderId);
            stockUps = domesticOrderProducts.stream().map(BizDomesticOrderProduct::getStockUp).collect(Collectors.toSet());
        }
        // 如果供货方式中存在非库存备货方式，则显示备货状态
        boolean anyMatch = true;
        if (CollUtil.isNotEmpty(stockUps)) {
            anyMatch = stockUps.stream().anyMatch(v -> !BizPdStockUpEnum.repertoryStockUp().contains(v));
        }
        traceStageVo.setShowWarehousingStatus(anyMatch);
        // todo 制单阶段状态
        // 收款状态
        List<BizCollectionRecordTraceVo.CollectionTraceVo> collectionOrders = collectionClaimService
                .getCollectionOrderTraceVoBySaleOrderId(orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        BigDecimal receiptAmount = collectionOrders.stream()
                .filter(item -> BizOrderStatusEnum.COMPLETED.getValue().equals(item.getOrderStatus())
                        && BizOrderIsCancelEnum.NORMAL.getValue().equals(item.getIsCancel()))
                .map(BizCollectionRecordTraceVo.CollectionTraceVo::getRealIncomeAmount)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal receiptThreshold = sysParamSettingService.getBigDecimalValue(
                SysParamKeyEnum.SALES_ORDER_RECEIPT_STATUS, domesticOrderBase.getOrgId());
        BigDecimal totalOrderAmount = ObjectUtil.defaultIfNull(domesticOrderBase.getTotalOrderAmount(), BigDecimal.ZERO);
        if (receiptAmount.compareTo(totalOrderAmount.multiply(receiptThreshold)) >= 0) {
            traceStageVo.setReceiptStatus(BizReceiptStatusEnum.RECEIPTED.getValue());
        } else if (receiptAmount.compareTo(BigDecimal.ZERO) == 0) {
            traceStageVo.setReceiptStatus(BizReceiptStatusEnum.UN_RECEIPT.getValue());
        } else {
            traceStageVo.setReceiptStatus(BizReceiptStatusEnum.PART_RECEIPT.getValue());
        }
        // 开票状态
        traceStageVo.setInvoicedStatus(getInvoicedStatus(
                domesticOrderBase.getBaseCurrencyTotalOrderAmount(), orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()));
        // 售后状态
        // 查询销售订单对应的售后服务单及其状态
        List<BizAfterSalesOrder> afterSalesOrders = afterSalesOrderService.getBizAfterSalesOrderBySaleId(orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        List<Long> afterSalesOrderIds = afterSalesOrders.stream().filter(item -> !BizOrderStatusEnum.UN_COMPLETED.getValue().equals(item.getBillStatus())).map(BizAfterSalesOrder::getId).toList();
        if (CollUtil.isEmpty(afterSalesOrderIds)) {
            // 都是未完成的售后服务单，则申请退货数量、实际退货数量、申请退款金额、实际退款金额，申请补发数量、实际补发数量，都为零
            traceStageVo.setAfterSalesStatus(1);
        } else {
            // 通过id查询下游单据中的申请退货数量、实际退货数量
            List<BizReturnInfoForSaleAfterTraceVo> returnInfos = afterSalesOrderService.getReturnInfoByAfterSalesOrderIds(afterSalesOrderIds);
            long count = returnInfos.stream().filter(item -> Boolean.FALSE.equals(item.getIsValid())).count();
            List<BizReturnInfoForSaleAfterTraceVo> allReturnCount = returnInfos.stream().filter(item -> Boolean.TRUE.equals(item.getIsValid())).toList();
            if (count > 0) {
                // 存在申请退货数量 > 实际退货数量 的情况， 则可以确定为 售后中
                traceStageVo.setAfterSalesStatus(2);
            } else {
                // 通过id查询下游单据中的供货计划单
                List<BizSupplyPlanBase> supplyTraceVoByAfterSalesOrderIds = afterSalesOrderService.getSupplyTraceVoByAfterSalesOrderIds(afterSalesOrderIds);
                if (CollUtil.isNotEmpty(supplyTraceVoByAfterSalesOrderIds)) {
                    // 存在供货计划单，则一定是售后中，剩余状态交由出运计划单判断
                    traceStageVo.setAfterSalesStatus(2);
                }

                // 通过id查询下游单据中的出运计划单的出运状态：0 未出运，1 部分出运，2 已出运
                List<WmsInvoiceBase> reissueInfo = afterSalesOrderService.getReissueInfoByAfterSalesOrderIds(afterSalesOrderIds);
                long partCount = reissueInfo.stream()
                        .filter(item -> WmsShipmentStatusEnum.NO_OUTBOUND.getStatus().equals(item.getShipmentStatus())
                                || WmsShipmentStatusEnum.PART_OUTBOUND.getStatus().equals(item.getShipmentStatus()))
                        .count();
                List<WmsInvoiceBase> endCount = reissueInfo.stream()
                        .filter(item -> WmsShipmentStatusEnum.IS_OUTBOUND.getStatus().equals(item.getShipmentStatus())).toList();
                if (partCount > 0) {
                    // 存在出运状态 为未出运或者部分出运 的情况， 则可以确定为 售后中
                    traceStageVo.setAfterSalesStatus(2);
                } else {
                    // 通过id查询下游单据中的申请退款金额、实际退款金额
                    List<BizRefundInfoForSaleAfterTraceVo> refundInfos = afterSalesOrderService.getRefundInfoByAfterSalesOrderIds(afterSalesOrderIds);
                    long partRefundCount = refundInfos.stream().filter(item -> Boolean.FALSE.equals(item.getIsValid())).count();
                    List<BizRefundInfoForSaleAfterTraceVo> allRefundCount = refundInfos.stream().filter(item -> Boolean.TRUE.equals(item.getIsValid())).toList();
                    if (partRefundCount > 0) {
                        traceStageVo.setAfterSalesStatus(2);
                    } else {
                        if (CollUtil.isEmpty(supplyTraceVoByAfterSalesOrderIds) && allReturnCount.isEmpty() && reissueInfo.isEmpty() && refundInfos.isEmpty()) {
                            if (CollUtil.isEmpty(supplyTraceVoByAfterSalesOrderIds)) {
                                traceStageVo.setAfterSalesStatus(1);
                            }
                        } else if (ObjectUtil.equals(returnInfos.size(), allReturnCount.size())
                                && ObjectUtil.equals(reissueInfo.size(), endCount.size())
                                && ObjectUtil.equals(refundInfos.size(), allRefundCount.size())) {
                            traceStageVo.setAfterSalesStatus(3);
                        }
                    }
                }
            }
        }
        return BaseResult.ofSuccess(traceStageVo);
    }

    /**
     * 内销订单跟踪记录
     *
     * @param orderId 内销订单id
     * @return {@link BaseResult }<{@link BizOrderChangeRecord }>
     */
    public BaseResult<List<BizOrderChangeRecord>> traceRecord(Long orderId) {
        BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.checkAndGetOrder(orderId);
        List<BizOrderChangeRecord> orderChangeRecords = orderChangeRecordService.getTraceRecord(orderId);
        if (domesticOrderBase.getOrderStatus().equals(BizOrderStatusEnum.COMPLETED.getValue()) && CollUtil.isEmpty(orderChangeRecords)) {
            // 如果是已完成，且没有操作记录，则虚拟操作记录
            orderChangeRecords = virtualOrderChangeRecord(domesticOrderBase);
        }
        if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(domesticOrderBase.getOrderStatus())) {
            // 如果是未完成，移除提交操作
            orderChangeRecords = orderChangeRecords.stream().filter(item -> !BizOrderOperateTypeEnum.SUBMIT.getValue().equals(item.getOperateEnum())).toList();
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        for (BizOrderChangeRecord changeRecord : orderChangeRecords) {
            changeRecord.setOperateType(i18nConverter.convertConstant(BizOrderStageEnum.convert(BizOrderOperateTypeEnum.getEnumByValue(changeRecord.getOperateEnum())).getI18nKey(), locale));
        }
        return BaseResult.ofSuccess(orderChangeRecords);
    }

    /**
     * 内销订单虚拟操作记录
     *
     * @param domesticOrderBase 内销订单
     * @return {@link List}<{@link BizOrderChangeRecord }>
     */
    private List<BizOrderChangeRecord> virtualOrderChangeRecord(BizDomesticOrderBase domesticOrderBase) {
        List<BizOrderChangeRecord> orderChangeRecords = new ArrayList<>();
        // 添加虚拟的添加记录
        BizOrderChangeRecord addRecord = new BizOrderChangeRecord(domesticOrderBase.getOrderId(), domesticOrderBase.getOrderCode());
        addRecord.setOperateType(BizOrderOperateTypeEnum.INSERT.getOperateType());
        addRecord.setOperateEnum(BizOrderOperateTypeEnum.INSERT.getValue());
        addRecord.setOperateTime(domesticOrderBase.getCreateTime());
        addRecord.setOperateBy(domesticOrderBase.getCreateBy());
        orderChangeRecords.add(addRecord);

        // 添加虚拟的提交记录
        BizOrderChangeRecord approvalRecord = new BizOrderChangeRecord(domesticOrderBase.getOrderId(), domesticOrderBase.getOrderCode());
        approvalRecord.setOperateType(BizOrderOperateTypeEnum.SUBMIT.getOperateType());
        approvalRecord.setOperateEnum(BizOrderOperateTypeEnum.SUBMIT.getValue());
        approvalRecord.setOperateTime(domesticOrderBase.getSubmitDate());
        approvalRecord.setOperateBy(domesticOrderBase.getCreateBy());
        orderChangeRecords.add(approvalRecord);

        // 添加虚拟的审核通过记录
        BizOrderChangeRecord completeRecord = new BizOrderChangeRecord(domesticOrderBase.getOrderId(), domesticOrderBase.getOrderCode());
        completeRecord.setOperateType(BizOrderOperateTypeEnum.COMPLETE_ORDER.getOperateType());
        completeRecord.setOperateEnum(BizOrderOperateTypeEnum.COMPLETE_ORDER.getValue());
        completeRecord.setOperateTime(domesticOrderBase.getUpdateTime());
        completeRecord.setOperateBy(domesticOrderBase.getUpdateBy());
        orderChangeRecords.add(completeRecord);
        return orderChangeRecords;
    }

    /**
     * 内销订单备货记录
     *
     * @param orderId 内销订单id
     * @return 产品卡片及其SKU备货记录
     */
    public List<BizProductEntryTraceCardVo> warehousingRecord(Long orderId) {
        log.debug("查询内销订单备货跟踪，orderId={}", orderId);
        BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.checkAndGetOrder(orderId);
        // 1. 查询销售订单 SKU，并排除纯库存记录。
        // 判断单据是否存在供货计划单
        Boolean hasSupplyPlan = supplyPlanService.validSaleOrderHasSupplyPlan(orderId);
        List<BizProductEntryTraceVo> traceProductVos;
        if (hasSupplyPlan) {
            traceProductVos = domesticOrderProductService.getWarehousingRecordWithSupply(domesticOrderBase.getOrderId());
        } else {
            traceProductVos = domesticOrderProductService.getWarehousingRecordWithOutSupply(domesticOrderBase.getOrderId());
        }
        if (CollUtil.isEmpty(traceProductVos)) {
            return new ArrayList<>();
        }
        traceProductVos.removeIf(traceProductVo -> traceProductVo.getStockUp() == null
                || BizPdStockUpEnum.REPERTORY.getStockUp().equals(traceProductVo.getStockUp()));
        if (CollUtil.isEmpty(traceProductVos)) {
            return new ArrayList<>();
        }
        // 2. 批量查询全部供货计划的下游单据，按产品和 SKU 汇总。
        List<Long> sourceOrderIds = getWarehousingSourceOrderIds(orderId, hasSupplyPlan, traceProductVos);
        // 来源单据已提取，SKU 的 orderId 从此只表示下游备货单据，未生成时保持为空。
        traceProductVos.forEach(traceProductVo -> {
            traceProductVo.setOrderId(null);
            traceProductVo.setBillType(getStockUpBillType(traceProductVo.getStockUp()));
        });
        if (traceProductVos.stream().anyMatch(p -> BizPdStockUpEnum.purchaseStockUp().contains(p.getStockUp()))) {
            // 含采购单
            // 根据供货计划单查询对应采购订单和入库单信息
            List<BizPurchaseEntryTraceVo> purchaseEntries = purchaseOrderService.getPurchaseEntriesBySourceOrderIds(sourceOrderIds);
            Map<String, List<BizPurchaseEntryTraceVo>> pdMap = purchaseEntries.stream()
                    .collect(Collectors.groupingBy(BizPurchaseEntryTraceVo::getPdKey));
            for (BizProductEntryTraceVo traceProductVo : traceProductVos) {
                if (BizPdStockUpEnum.purchaseStockUp().contains(traceProductVo.getStockUp()) && pdMap.containsKey(traceProductVo.getPdKey())) {
                    List<BizPurchaseEntryTraceVo> purchaseTraces = pdMap.get(traceProductVo.getPdKey());
                    BizPurchaseEntryTraceVo purchaseTrace = purchaseTraces.get(0);
                    BeanUtils.copyProperties(purchaseTrace, traceProductVo);
                    if (purchaseTrace.getOrderStatus() != null) {
                        traceProductVo.setOrderStatus(Integer.valueOf(purchaseTrace.getOrderStatus()));
                    }
                    traceProductVo.setEntryTraces(toEntryTraces(purchaseTraces));
                }
            }
        }
        // 含生产单
        if (traceProductVos.stream().anyMatch(p -> BizPdStockUpEnum.productionStockUp().contains(p.getStockUp()))) {
            // 根据供货计划单查询对应生产任务单和入库单信息
            List<BizProductionEntryTraceVo> productionEntries = productionOrderBaseService.getProductionEntriesBySourceOrderIds(sourceOrderIds);
            Map<String, List<BizProductionEntryTraceVo>> pdMap = productionEntries.stream()
                    .collect(Collectors.groupingBy(BizProductionEntryTraceVo::getPdKey));
            for (BizProductEntryTraceVo traceProductVo : traceProductVos) {
                if (BizPdStockUpEnum.productionStockUp().contains(traceProductVo.getStockUp()) && pdMap.containsKey(traceProductVo.getPdKey())) {
                    List<BizProductionEntryTraceVo> productionTraces = pdMap.get(traceProductVo.getPdKey());
                    BizProductionEntryTraceVo productionTrace = productionTraces.get(0);
                    BeanUtils.copyProperties(productionTrace, traceProductVo);
                    traceProductVo.setOrderId(productionTrace.getId());
                    traceProductVo.setOrderDate(productionTrace.getOrderTime());
                    traceProductVo.setEntryTraces(toEntryTraces(productionTraces));
                }
            }
        }
        // 含委外订单
        if (traceProductVos.stream().anyMatch(p -> BizPdStockUpEnum.outsourcingStockUp().contains(p.getStockUp()))) {
            // 根据供货计划单查询对应委外订单和入库单信息
            List<PmOutsourcingEntryTraceVo> outsourcingEntries = pmOutsourcingOrderQueryService.getOutsourcingEntriesBySourceOrderIds(sourceOrderIds);
            Map<String, List<PmOutsourcingEntryTraceVo>> pdMap = outsourcingEntries.stream()
                    .collect(Collectors.groupingBy(PmOutsourcingEntryTraceVo::getPdKey));
            for (BizProductEntryTraceVo traceProductVo : traceProductVos) {
                if (BizPdStockUpEnum.outsourcingStockUp().contains(traceProductVo.getStockUp()) && pdMap.containsKey(traceProductVo.getPdKey())) {
                    List<PmOutsourcingEntryTraceVo> outsourcingTraces = pdMap.get(traceProductVo.getPdKey());
                    BeanUtils.copyProperties(outsourcingTraces.get(0), traceProductVo);
                    traceProductVo.setEntryTraces(toEntryTraces(outsourcingTraces));
                }
            }
        }
        CollUtil.sort(traceProductVos, Comparator.comparing(BizProductEntryTraceVo::getBillType,
                Comparator.nullsLast(Integer::compareTo)));
        // 3. 按产品组装卡片，每条 SKU 直接携带下游单据字段。
        Map<Long, BizProductEntryTraceCardVo> cardMap = new LinkedHashMap<>();
        for (BizProductEntryTraceVo traceProductVo : traceProductVos) {
            BizProductEntryTraceCardVo card = cardMap.computeIfAbsent(traceProductVo.getPdId(), key -> {
                BizProductEntryTraceCardVo productCard = new BizProductEntryTraceCardVo();
                BeanUtils.copyProperties(traceProductVo, productCard);
                productCard.setSkuTraces(new ArrayList<>());
                return productCard;
            });
            card.getSkuTraces().add(traceProductVo);
        }
        List<BizProductEntryTraceCardVo> result = new ArrayList<>(cardMap.values());
        log.debug("内销订单备货跟踪查询完成，orderId={}, productCount={}", orderId, result.size());
        return result;
    }

    /**
     * 拆单后汇总全部有效供货计划来源，历史无供货计划订单仍使用销售订单 ID。
     *
     * @param orderId 销售订单 ID
     * @param hasSupplyPlan 是否存在供货计划
     * @param traceProductVos SKU 备货记录
     * @return 去重后的来源单据 ID
     */
    private List<Long> getWarehousingSourceOrderIds(Long orderId, boolean hasSupplyPlan,
                                                   List<BizProductEntryTraceVo> traceProductVos) {
        if (!hasSupplyPlan) {
            return Collections.singletonList(orderId);
        }
        return traceProductVos.stream()
                .map(BizProductEntryTraceVo::getSupplyPlanIds)
                .filter(CharSequenceUtil::isNotBlank)
                .flatMap(ids -> Arrays.stream(ids.split(",")))
                .map(String::trim).filter(CharSequenceUtil::isNotBlank)
                .map(Long::valueOf).distinct().toList();
    }

    /**
     * 组装 SKU 的入库行，保留各自的备货单据字段供现有前端展开。
     *
     * @param sourceTraces 下游单据及其入库记录
     * @return 入库单跟踪记录
     */
    private List<BizStockingEntryTraceVo> toEntryTraces(List<? extends BizProductEntryTraceCommonVo> sourceTraces) {
        return sourceTraces.stream()
                // 拆单后尚未入库的下游订单也保留展示行，避免被其他订单的入库记录遮蔽。
                .filter(sourceTrace -> sourceTraces.size() > 1 || JHLongUtil.isNotNullOrZero(sourceTrace.getEntryId()))
                .map(sourceTrace -> {
                    BizStockingEntryTraceVo entryTrace = new BizStockingEntryTraceVo();
                    BeanUtils.copyProperties(sourceTrace, entryTrace);
                    if (sourceTrace instanceof BizPurchaseEntryTraceVo purchaseTrace && purchaseTrace.getOrderStatus() != null) {
                        entryTrace.setOrderStatus(Integer.valueOf(purchaseTrace.getOrderStatus()));
                    }
                    if (sourceTrace instanceof BizProductionEntryTraceVo productionTrace) {
                        entryTrace.setOrderId(productionTrace.getId());
                        entryTrace.setOrderDate(productionTrace.getOrderTime());
                    }
                    return entryTrace;
                })
                .toList();
    }

    /**
     * 将备货方式映射为下游单据类型。
     *
     * @param stockUp 备货方式
     * @return 下游单据类型
     */
    private Integer getStockUpBillType(Integer stockUp) {
        if (BizPdStockUpEnum.purchaseStockUp().contains(stockUp)) {
            return BizSourceBillTypeEnum.PURCHASE_ORDER.getValue();
        }
        if (BizPdStockUpEnum.productionStockUp().contains(stockUp)) {
            return BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue();
        }
        if (BizPdStockUpEnum.outsourcingStockUp().contains(stockUp)) {
            return BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue();
        }
        return null;
    }

    /**
     * 根据当前销项发票金额计算销售订单开票阶段状态。
     *
     * @param baseAmount 订单本位币金额
     * @param orderId 销售订单id
     * @param orderType 销售订单类型
     * @return 开票阶段状态
     */
    private Integer getInvoicedStatus(BigDecimal baseAmount, Long orderId, Integer orderType) {
        BigDecimal invoicedAmount = fmsOutputInvoiceService.getPaymentTraceBySaleOrderInfo(orderId, orderType).stream()
                .map(FmsOutputInvoice::getInvoicedAmount).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (invoicedAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BizInvoicedStatusEnum.UN_INVOICED.getValue();
        }
        if (ObjectUtil.defaultIfNull(baseAmount, BigDecimal.ZERO).subtract(invoicedAmount)
                .compareTo(new BigDecimal("0.01")) < 0) {
            return BizInvoicedStatusEnum.ALL_INVOICED.getValue();
        }
        return BizInvoicedStatusEnum.PART_INVOICED.getValue();
    }

    /**
     * 内销订单发货记录
     *
     * @param orderId 内销订单id
     * @return {@link BaseResult }<{@link BizProductOutboundTraceVo }>
     */
    public BizProductInvoiceOutboundVo invoiceOutboundRecord(Long orderId) {
        BizDomesticOrderBase orderBase = domesticOrderBaseService.checkAndGetOrder(orderId);
        List<BizProductOutboundTraceVo> outboundTraceVos = wmsInvoiceProductService.getInvoiceOutboundRecord(orderBase.getOrderId());
        BizProductInvoiceOutboundVo productInvoiceOutboundVo = new BizProductInvoiceOutboundVo();
        productInvoiceOutboundVo.setProductVo(outboundTraceVos);
        // 运输方案
        List<BizOrderTransPlanCard> wmsInvoiceTransPlans = wmsInvoiceQueryService.getTransPlanBySourceOrderId(orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        productInvoiceOutboundVo.setTransPlanVo(wmsInvoiceTransPlans);
        return productInvoiceOutboundVo;
    }

    public BizCollectionRecordTraceVo collectionRecord(Long orderId) {
        BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.checkAndGetOrder(orderId);

        BizCollectionRecordTraceVo recordTraceVo = new BizCollectionRecordTraceVo();
        recordTraceVo.setOrderAmount(domesticOrderBase.getTotalOrderAmount());
        recordTraceVo.setOrderAmountCurrencyName(domesticOrderBase.getCurrencyType());
        // 收款认领单
        List<BizCollectionRecordTraceVo.CollectionClaimTraceVo> collectionClaimTraceVos =
                collectionClaimService.getCollectionClaimTraceVoBySaleOrderId(orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        for (BizCollectionRecordTraceVo.CollectionClaimTraceVo collectionClaimTraceVo : collectionClaimTraceVos) {
            collectionClaimTraceVo.setBankReceiptFileVo(sysFileService.getFileByFileId(collectionClaimTraceVo.getBankReceipt()));
        }
        recordTraceVo.setCollectionClaimList(collectionClaimTraceVos);
        if (CollUtil.isEmpty(collectionClaimTraceVos)) {
            recordTraceVo.setUnReceiptAmount(domesticOrderBase.getTotalOrderAmount());
            recordTraceVo.setUnReceiptAmountCurrencyName(domesticOrderBase.getCurrencyType());
            return recordTraceVo;
        } else {
            // 组装统计使用数据
            Map<Long, BigDecimal> foreignExchageSettlementFeeMap = collectionClaimTraceVos.stream()
                    .filter(item -> BizOrderStatusEnum.COMPLETED.getValue().equals(item.getOrderStatus()))
                    .filter(vo -> vo.getForeignExchangeSettlementFee() != null)
                    .collect(Collectors.toMap(BizCollectionRecordTraceVo.CollectionClaimTraceVo::getOrderId,
                            item -> Objects.requireNonNullElse(item.getForeignExchangeSettlementFee(), BigDecimal.ZERO),
                            (existing, replacement) -> existing));
            Map<Long, BigDecimal> exchangeGainOrLess = collectionClaimTraceVos.stream()
                    .filter(item -> BizOrderStatusEnum.COMPLETED.getValue().equals(item.getOrderStatus()))
                    .filter(vo -> vo.getExchangeGainOrLoss() != null)
                    .collect(Collectors.toMap(BizCollectionRecordTraceVo.CollectionClaimTraceVo::getOrderId,
                            item -> Objects.requireNonNullElse(item.getExchangeGainOrLoss(), BigDecimal.ZERO),
                            (existing, replacement) -> existing));

            // 外汇到帐单
            List<BizCollectionRecordTraceVo.ForeignExchangeToBillTraceVo> foreignTraceVos =
                    collectionClaimService.getForeignTraceVoBySaleOrderId(orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            recordTraceVo.setForeignExchangeToBillList(foreignTraceVos);
            if (CollUtil.isNotEmpty(foreignTraceVos)) {
                for (BizCollectionRecordTraceVo.ForeignExchangeToBillTraceVo foreignTraceVo : foreignTraceVos) {
                    if (BizOrderStatusEnum.COMPLETED.getValue().equals(foreignTraceVo.getOrderStatus())) {
                        foreignExchageSettlementFeeMap.put(foreignTraceVo.getCollectionClaimId(), foreignTraceVo.getForeignExchangeSettlementFee());
                        exchangeGainOrLess.put(foreignTraceVo.getCollectionClaimId(), foreignTraceVo.getExchangeGainOrLoss());
                    }
                }
            }
//            BigDecimal receiptAmount = domesticOrderBase.getReceiptAmount();
//            if (ObjectUtil.isNull(receiptAmount)) {
//                receiptAmount = BigDecimal.ZERO;
//            }


            recordTraceVo.setRemittanceAmount(collectionClaimTraceVos.stream()
                    .filter(item -> BizOrderStatusEnum.COMPLETED.getValue().equals(item.getOrderStatus()))
                    .map(BizCollectionRecordTraceVo.CollectionClaimTraceVo::getRemittanceAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            recordTraceVo.setRemittanceAmountCurrencyName(collectionClaimTraceVos.get(0).getRemittanceAmountCurrencyName());

            recordTraceVo.setForeignExchangeCollectionFee(collectionClaimTraceVos.stream()
                    .filter(item -> BizOrderStatusEnum.COMPLETED.getValue().equals(item.getOrderStatus()))
                    .map(BizCollectionRecordTraceVo.CollectionClaimTraceVo::getForeignExchangeCollectionFee)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            recordTraceVo.setForeignExchangeCollectionFeeCurrencyName(collectionClaimTraceVos.get(0).getForeignExchangeCollectionFeeCurrencyName());

            //未收金额=订单总额-收汇金额-收汇手续费（未收金额扣减小于等于0时，显示0）
            BigDecimal subtract = AmountUtil.subtract(domesticOrderBase.getTotalOrderAmount(), recordTraceVo.getRemittanceAmount(), recordTraceVo.getForeignExchangeCollectionFee());
            recordTraceVo.setUnReceiptAmount(BigDecimal.ZERO.compareTo(subtract) > 0 ? BigDecimal.ZERO : subtract);
            recordTraceVo.setUnReceiptAmountCurrencyName(domesticOrderBase.getCurrencyType());

            recordTraceVo.setExchangeSettlementAmount(collectionClaimTraceVos.stream()
                    .filter(item -> BizOrderStatusEnum.COMPLETED.getValue().equals(item.getOrderStatus()))
                    .map(BizCollectionRecordTraceVo.CollectionClaimTraceVo::getExchangeSettlementAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            recordTraceVo.setExchangeSettlementAmountCurrencyName(collectionClaimTraceVos.get(0).getExchangeSettlementAmountCurrencyName());

            recordTraceVo.setForeignExchangeSettlementFee(settingAmountFormat(foreignExchageSettlementFeeMap.values().stream().filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add)));
            recordTraceVo.setForeignExchangeSettlementFeeCurrencyName(collectionClaimTraceVos.get(0).getForeignExchangeSettlementFeeCurrencyName());

            recordTraceVo.setExchangeGainOrLoss(exchangeGainOrLess.values().stream().filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
            recordTraceVo.setExchangeGainOrLossCurrencyName(collectionClaimTraceVos.get(0).getExchangeGainOrLossCurrencyName());

            // 收款单
            List<BizCollectionRecordTraceVo.CollectionTraceVo> collectionOrderTraceVos =
                    collectionClaimService.getCollectionOrderTraceVoBySaleOrderId(orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            if (CollUtil.isNotEmpty(collectionOrderTraceVos)) {
                recordTraceVo.setReceiptAmount(collectionOrderTraceVos.stream()
                        .map(BizCollectionRecordTraceVo.CollectionTraceVo::getRealIncomeAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
                recordTraceVo.setReceiptAmountCurrencyName(collectionOrderTraceVos.get(0).getRealIncomeAmountCurrencyName());
            }
            recordTraceVo.setCollectionList(collectionOrderTraceVos);

            return recordTraceVo;
        }

    }

    public BizPaymentRecordTraceVo paymentRecord(Long orderId) {
        BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.checkAndGetOrder(orderId);

        BizPaymentRecordTraceVo traceVo = new BizPaymentRecordTraceVo();
        if (ObjectUtil.isNotNull(domesticOrderBase)) {
            traceVo.setOrderAmount(domesticOrderBase.getBaseCurrencyTotalOrderAmount());
            traceVo.setOrderAmountCurrencyName(OrgBaseCurrencyContext.currentBaseCurrency());
            // 待开票/已开票金额为本位币口径（无发票时取订单本位币金额，有发票时取销项 un_invoiced/invoiced）
            String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
            traceVo.setUnInvoicedAmountCurrencyName(baseCurrency);
            traceVo.setInvoicedAmountCurrencyName(baseCurrency);
            // 获取当前单据对应的开票信息
            List<FmsOutputInvoice> outputInvoiceList = fmsOutputInvoiceService.getPaymentTraceBySaleOrderInfo(orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            if (CollUtil.isEmpty(outputInvoiceList)) {
                traceVo.setUnInvoicedAmount(domesticOrderBase.getBaseCurrencyTotalOrderAmount());
            } else {
                FmsOutputInvoice fmsOutputInvoice = outputInvoiceList.get(0);
                traceVo.setUnInvoicedAmount(fmsOutputInvoice.getUnInvoicedAmount());
                traceVo.setInvoicedAmount(fmsOutputInvoice.getInvoicedAmount());
            }

            List<BizPaymentRecordTraceVo.InvoicingApplicationTraceVo> invoicingApplications =
                    invoicingApplicationService.getInvoicingApplicationTraceVoBySaleOrderId(orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            if (CollUtil.isNotEmpty(invoicingApplications)) {
                for (BizPaymentRecordTraceVo.InvoicingApplicationTraceVo invoicingApplication : invoicingApplications) {
                    invoicingApplication.setInvoicedAmountCurrencyName(domesticOrderBase.getCurrencyType());
                }
            }
            traceVo.setInvoicingApplicationList(invoicingApplications);

            // 查询已经关联了发票信息的订单
            List<FmsOutputInvoiceStubViewVo> saleTrace = fmsInvoiceStubService.getRelInvoiceStubForSaleTrace(
                    BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue(), orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            if (CollUtil.isNotEmpty(saleTrace)) {
                // 查看本单的核销明细
                List<Long> invoiceSubIds = saleTrace.stream().map(FmsOutputInvoiceStubViewVo::getInvoiceStubId).collect(Collectors.toList());
                List<FmsInvoiceStubWriteOffDetail> relInvoiceStubForView = fmsInvoiceStubWriteOffDetailService.getRelInvoiceStubWriteOffDetailForSaleTrace(invoiceSubIds,
                        BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue(), orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), domesticOrderBase.getOrgId());
                Map<Long, List<FmsInvoiceStubWriteOffDetail>> invoiceStubDetailMap = relInvoiceStubForView.stream().collect(Collectors.groupingBy(FmsInvoiceStubWriteOffDetail::getInvoiceStubId));
                for (FmsOutputInvoiceStubViewVo stubViewVo : saleTrace) {
                    List<FmsInvoiceStubWriteOffDetail> writeOffDetails = invoiceStubDetailMap.get(stubViewVo.getInvoiceStubId());
                    // ========== 取最近一次核销人、核销时间 start ==========
                    Optional<FmsInvoiceStubWriteOffDetail> latestOpt = writeOffDetails.stream()
                            // 只有效核销，操作人id不为空
                            .filter(detail -> Objects.equals(detail.getStatus(), 1) && detail.getOperatorId() != null)
                            .max(Comparator.comparing(FmsInvoiceStubWriteOffDetail::getWriteOffDate,
                                    Comparator.nullsLast(Comparator.naturalOrder())));
                    if (latestOpt.isPresent()) {
                        FmsInvoiceStubWriteOffDetail latest = latestOpt.get();
                        stubViewVo.setWriteOffUser(latest.getOperatorName());
                        stubViewVo.setWriteOffTime(latest.getWriteOffDate());
                    }
                    traceVo.setInvoiceStubList(saleTrace);
                }
            }
        }
        return traceVo;
    }

    public BizSaleAfterTraceVo afterSalesRecord(Long orderId) {
        // 查询当前内销订单
        BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.checkAndGetOrder(orderId);
        // 构造反参数
        BizSaleAfterTraceVo traceVo = new BizSaleAfterTraceVo();

        // 根据当前销售订单查询对应的售后服务单
        List<BizAfterSalesOrder> afterSalesOrders = afterSalesOrderService.getBizAfterSalesOrderBySaleId(orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        if (CollUtil.isEmpty(afterSalesOrders)) {
            return traceVo;
        }
        // 查询售后服务单 所有产品信息
        List<Long> afterSalesOrderIds = afterSalesOrders.stream().map(BizAfterSalesOrder::getId).toList();
        List<AfterSalesProductForSaleOrderRespVo> productList = afterSalesOrderService.getAfterSalesOrderProductsByOrderIds(afterSalesOrderIds);

        // 获取当前销售订单的产品信息
        List<BizDomesticOrderProduct> saleOrderProducts = domesticOrderProductService.getProductDetailListByOrderId(orderId);
        Map<Long, BigDecimal> totalNumMap = saleOrderProducts.stream()
                .collect(Collectors.toMap(
                        BizDomesticOrderProduct::getPdId,
                        item -> {
                            BigDecimal c = item.getCount() == null ? BigDecimal.ZERO : item.getCount();
                            BigDecimal g = item.getGiveawayCount() == null ? BigDecimal.ZERO : item.getGiveawayCount();
                            return c.add(g);
                        },
                        BigDecimal::add
                ));

        // 通过pdId进行聚合
        Map<Long, List<AfterSalesProductForSaleOrderRespVo>> pdProductMap = productList.stream().collect(Collectors.groupingBy(AfterSalesProductForSaleOrderRespVo::getPdId));

        // 获取产品基本信息
        List<PdInfoSpu> pdInfoSpus = pdInfoSpuService.getProductListByPdIds(pdProductMap.keySet().stream().toList());
        Map<Long, PdInfoSpu> pdBaseMap = pdInfoSpus.stream().collect(Collectors.toMap(PdInfoSpu::getPdId, Function.identity()));
        // 获取产品计量单位
        List<PdInfoDetail> pdInfoDetails = pdInfoDetailService.getBaseMapper().selectByIds(pdProductMap.keySet());
        Map<Long, String> pdMeterUnitNameMap = pdInfoDetails.stream()
                .filter(item -> ObjectUtil.isNotNull(item.getMeterUnitName()))
                .collect(Collectors.toMap(PdInfoDetail::getPdId, PdInfoDetail::getMeterUnitName));

        List<BizSaleAfterTraceVo.ProductCard> cardList = new ArrayList<>();
        for (Map.Entry<Long, List<AfterSalesProductForSaleOrderRespVo>> pdSpuEntry : pdProductMap.entrySet()) {
            Long pdId = pdSpuEntry.getKey();
            PdInfoSpu pdInfoSpu = pdBaseMap.get(pdId);

            BizSaleAfterTraceVo.ProductCard productCard = new BizSaleAfterTraceVo.ProductCard();
            productCard.setPdId(pdId);
            productCard.setPdCode(pdInfoSpu.getPdCode());
            productCard.setPdMainPath(null);
            productCard.setPdCnName(pdInfoSpu.getPdCnName());
            productCard.setPdEnName(pdInfoSpu.getPdEnName());
            productCard.setPdCnModel(pdInfoSpu.getPdCnModel());
            productCard.setPdEnModel(pdInfoSpu.getPdEnModel());
            productCard.setSpecsCnName(pdInfoSpu.getSpecsCnName());
            productCard.setSpecsEnName(pdInfoSpu.getSpecsEnName());
            // 销售订单获取
            productCard.setOrderNum(totalNumMap.getOrDefault(pdId, BigDecimal.ZERO));
            if (pdMeterUnitNameMap.containsKey(pdId)) {
                productCard.setMeterUnitName(pdMeterUnitNameMap.get(pdId));
            }
            cardList.add(productCard);
        }

        // 查询所有未生成下游单据的售后服务单
        List<BizSaleAfterTraceVo.ExcelInfo> unSubTraceVos = afterSalesOrderService.getUnSubTraceVoBySaleOrderId(orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        // 此数据中可能的存在直接生成出运计划单的售后服务单，此处需要查询处理一下
        List<Long> saleAfterOrderIds = unSubTraceVos.stream().map(BizSaleAfterTraceVo.ExcelInfo::getSaleAfterOrderId).collect(Collectors.toList());
        List<BizSaleAfterTraceVo.ExcelInfo> invoiceTraceVo = afterSalesOrderService.getInvoiceTraceVoByAfterSaleOrderId(saleAfterOrderIds);
        Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> pdInvoiceTraceMap = buildInvoiceTraceMap(invoiceTraceVo);
        // 根据出运计划单获取对应的已完成出库单
        List<Long> invoiceIds = invoiceTraceVo.stream().map(BizSaleAfterTraceVo.ExcelInfo::getAfterDocumentsId).toList();
        Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> pdActualReissueNumMap = new HashMap<>();
        if (CollUtil.isNotEmpty(invoiceIds)) {
            List<BizSaleAfterTraceVo.ExcelInfo> actualReissueNum = outboundDeliveryBaseService.getActualReissueNumByInvoiceIds(invoiceIds);
            pdActualReissueNumMap = actualReissueNum.stream().collect(Collectors.groupingBy(BizSaleAfterTraceVo.ExcelInfo::getPdId));
        }

        // 获取非退货退款的售后服务单
        List<BizSaleAfterTraceVo.ExcelInfo> otherTraceVos = afterSalesOrderService.getOtherTraceVoBySaleOrderId(orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());

        // 新建集合存放过滤后、真正未生成下游单据的售后服务单
        List<BizSaleAfterTraceVo.ExcelInfo> filterUnSubTraceVos = new ArrayList<>();
        // 未生成需要排除掉历史数据
        for (BizSaleAfterTraceVo.ExcelInfo unSubTraceVo : unSubTraceVos) {
            Long currPdId = unSubTraceVo.getPdId();
            Long currSaleAfterOrderId = unSubTraceVo.getSaleAfterOrderId();
            // 1. 根据pdId取出该产品所有出过出运计划的记录
            List<BizSaleAfterTraceVo.ExcelInfo> pdInvoiceList = pdInvoiceTraceMap.get(currPdId);
            boolean hasCreateInvoice = false;
            if (CollUtil.isNotEmpty(pdInvoiceList)) {
                // 2. 遍历同pdId的出运计划，匹配相同售后单ID
                hasCreateInvoice = pdInvoiceList.stream()
                        .anyMatch(item -> currSaleAfterOrderId.equals(item.getSaleAfterOrderId()));
            }
            // 不存在对应出运计划，才保留
            if (!hasCreateInvoice) {
                filterUnSubTraceVos.add(unSubTraceVo);
            }
        }

        // 去重
        removeDuplicateData(filterUnSubTraceVos, otherTraceVos);
        Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> unSubTraceMap = filterUnSubTraceVos.stream().collect(Collectors.groupingBy(BizSaleAfterTraceVo.ExcelInfo::getPdId));

        // 根据内销订单查询对应的售后服务单-销售退货单
        List<BizSaleAfterTraceVo.ExcelInfo> saleReturnTraceVos = afterSalesOrderService.getSaleReturnTraceVoBySaleOrderId(orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> pdSaleReturnTraceMap = buildSaleReturnTraceMap(saleReturnTraceVos);
        // 根据销售退货单获取对应的已完成入库单
        List<Long> returnIds = saleReturnTraceVos.stream().map(BizSaleAfterTraceVo.ExcelInfo::getAfterDocumentsId).toList();
        Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> pdActualReturnsNumMap = new HashMap<>();
        if (CollUtil.isNotEmpty(returnIds)) {
            List<BizSaleAfterTraceVo.ExcelInfo> actualReturnsNum = saleReturnEntryService.getActualReturnsNumBySaleReturnIds(returnIds);
            pdActualReturnsNumMap = actualReturnsNum.stream().collect(Collectors.groupingBy(BizSaleAfterTraceVo.ExcelInfo::getPdId));
        }

        // 根据内销订单查询对应的售后服务单-供货计划单（包含产品的出库数量）
        List<BizSaleAfterTraceVo.ExcelInfo> supplyTraceVo = afterSalesOrderService.getSupplyTraceVoBySaleOrderId(orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> pdSupplyTraceMap = buildSupplyPlanTraceMap(supplyTraceVo);


        // 退款金额属于售后单据，在对应产品的售后明细中展示，不并入产品维度汇总，避免金额重复分摊。
        List<BizSaleAfterTraceVo.ExcelInfo> refundApplyTraceVos = afterSalesOrderService
                .getRefundApplyTraceVoBySaleOrderId(orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> pdRefundApplyTraceMap = refundApplyTraceVos.stream()
                .filter(item -> item.getPdId() != null)
                .collect(Collectors.groupingBy(BizSaleAfterTraceVo.ExcelInfo::getPdId));

        List<BizSaleAfterTraceVo.ProductCard> productCardList = new ArrayList<>();
        for (BizSaleAfterTraceVo.ProductCard productCard : cardList) {
            List<BizSaleAfterTraceVo.ExcelInfo> excelList = buildExcelInfo(productCard, unSubTraceMap, pdSaleReturnTraceMap,
                    pdActualReturnsNumMap, pdSupplyTraceMap, pdInvoiceTraceMap, pdActualReissueNumMap);
            excelList.addAll(pdRefundApplyTraceMap.getOrDefault(productCard.getPdId(), List.of()));

            // 遍历获取本产品的 退货数量 ，退款金额及补发数量
            BigDecimal applyReturnsNums = excelList.stream().map(BizSaleAfterTraceVo.ExcelInfo::getApplyReturnsNum)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            productCard.setReturnQuantity(applyReturnsNums);

            BigDecimal applyReissueNums = excelList.stream().map(BizSaleAfterTraceVo.ExcelInfo::getApplyReissueNum)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            productCard.setReissueQuantity(applyReissueNums);

            // 产品卡片退款金额直接汇总实际退款金额，申请金额仍保留在明细行展示。
            BigDecimal actualRefundAmount = pdRefundApplyTraceMap
                    .getOrDefault(productCard.getPdId(), List.of()).stream()
                    .map(BizSaleAfterTraceVo.ExcelInfo::getActualRefundAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            productCard.setRefundAmount(actualRefundAmount);
            productCard.setRefundAmountStr(actualRefundAmount.toPlainString());
            productCard.setRefundAmountUnit(domesticOrderBase.getCurrencyType());

            productCardList.add(productCard);
        }
        traceVo.setProductCardList(productCardList);
        return traceVo;
    }

    private static void removeDuplicateData(List<BizSaleAfterTraceVo.ExcelInfo> filterUnSubTraceVos, List<BizSaleAfterTraceVo.ExcelInfo> otherTraceVos) {
        Set<String> existUniqueKeySet = filterUnSubTraceVos.stream()
                .map(item -> item.getPdId() + "_" + item.getSaleAfterOrderId())
                .collect(Collectors.toSet());

        for (BizSaleAfterTraceVo.ExcelInfo otherVo : otherTraceVos) {
            String uniqueKey = otherVo.getPdId() + "_" + otherVo.getSaleAfterOrderId();
            if (!existUniqueKeySet.contains(uniqueKey)) {
                filterUnSubTraceVos.add(otherVo);
                // 同步加入集合，防止otherTraceVos内部重复（可选，按需开启）
                existUniqueKeySet.add(uniqueKey);
            }
        }
    }

    @NotNull
    private static Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> buildInvoiceTraceMap(List<BizSaleAfterTraceVo.ExcelInfo> saleReturnTraceVos) {
        Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> pdSaleReturnTraceMap = saleReturnTraceVos.stream().collect(Collectors.groupingBy(BizSaleAfterTraceVo.ExcelInfo::getPdId));

        pdSaleReturnTraceMap.replaceAll((pdId, originList) -> {
            // 第一步：拼接字符串key，累加同单据退货总数
            Map<String, BigDecimal> sumNumMap = originList.stream()
                    .filter(vo -> vo.getApplyReissueNum() != null)
                    .collect(Collectors.groupingBy(
                            vo -> vo.getSaleAfterOrderId() + "," + vo.getAfterDocumentsId(),
                            Collectors.reducing(
                                    BigDecimal.ZERO,
                                    BizSaleAfterTraceVo.ExcelInfo::getApplyReissueNum,
                                    BigDecimal::add
                            )
                    ));

            // 第二步：按字符串key去重，每个单据组合只保留一条原始VO做模板
            Map<String, BizSaleAfterTraceVo.ExcelInfo> templateMap = originList.stream()
                    .collect(Collectors.toMap(
                            vo -> vo.getSaleAfterOrderId() + "," + vo.getAfterDocumentsId(),
                            v -> v,
                            (exist, curr) -> exist // 重复只保留第一条
                    ));

            // 第三步：拷贝新VO、赋值汇总数量，不污染原始对象
            return templateMap.values().stream()
                    .map(oldVo -> {
                        BizSaleAfterTraceVo.ExcelInfo newVo = new BizSaleAfterTraceVo.ExcelInfo();
                        BeanUtils.copyProperties(oldVo, newVo);
                        // 拼接key取出汇总数量
                        String key = oldVo.getSaleAfterOrderId() + "," + oldVo.getAfterDocumentsId();
                        newVo.setApplyReissueNum(sumNumMap.get(key));
                        return newVo;
                    })
                    .collect(Collectors.toList());
        });
        return pdSaleReturnTraceMap;
    }

    @NotNull
    private static Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> buildSupplyPlanTraceMap(List<BizSaleAfterTraceVo.ExcelInfo> invoiceTraceVo) {
        Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> pdInvoiceTraceMap = invoiceTraceVo.stream().collect(Collectors.groupingBy(BizSaleAfterTraceVo.ExcelInfo::getPdId));
        pdInvoiceTraceMap.replaceAll((pdId, originList) -> {
            // 第一步：拼接字符串key，累加同单据退货总数
            Map<String, BigDecimal> sumNumMap = originList.stream()
                    .filter(vo -> vo.getApplyReissueNum() != null)
                    .collect(Collectors.groupingBy(
                            vo -> vo.getSaleAfterOrderId() + "," + vo.getAfterDocumentsId(),
                            Collectors.reducing(
                                    BigDecimal.ZERO,
                                    BizSaleAfterTraceVo.ExcelInfo::getApplyReissueNum,
                                    BigDecimal::add
                            )
                    ));

            Map<String, BigDecimal> actualSumNumMap = originList.stream()
                    .filter(vo -> vo.getActualReissueNum() != null)
                    .collect(Collectors.groupingBy(
                            vo -> vo.getSaleAfterOrderId() + "," + vo.getAfterDocumentsId(),
                            Collectors.reducing(
                                    BigDecimal.ZERO,
                                    BizSaleAfterTraceVo.ExcelInfo::getActualReissueNum,
                                    BigDecimal::add
                            )
                    ));


            // 第二步：按字符串key去重，每个单据组合只保留一条原始VO做模板
            Map<String, BizSaleAfterTraceVo.ExcelInfo> templateMap = originList.stream()
                    .collect(Collectors.toMap(
                            vo -> vo.getSaleAfterOrderId() + "," + vo.getAfterDocumentsId(),
                            v -> v,
                            (exist, curr) -> exist // 重复只保留第一条
                    ));

            // 第三步：拷贝新VO、赋值汇总数量，不污染原始对象
            return templateMap.values().stream()
                    .map(oldVo -> {
                        BizSaleAfterTraceVo.ExcelInfo newVo = new BizSaleAfterTraceVo.ExcelInfo();
                        BeanUtils.copyProperties(oldVo, newVo);
                        // 拼接key取出汇总数量
                        String key = oldVo.getSaleAfterOrderId() + "," + oldVo.getAfterDocumentsId();
                        newVo.setApplyReissueNum(sumNumMap.get(key));
                        newVo.setActualReissueNum(actualSumNumMap.get(key));
                        return newVo;
                    })
                    .collect(Collectors.toList());
        });
        return pdInvoiceTraceMap;
    }


    @NotNull
    private static Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> buildSaleReturnTraceMap(List<BizSaleAfterTraceVo.ExcelInfo> saleReturnTraceVos) {
        Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> pdSaleReturnTraceMap = saleReturnTraceVos.stream().collect(Collectors.groupingBy(BizSaleAfterTraceVo.ExcelInfo::getPdId));

        pdSaleReturnTraceMap.replaceAll((pdId, originList) -> {
            // 第一步：拼接字符串key，累加同单据退货总数
            Map<String, BigDecimal> sumNumMap = originList.stream()
                    .filter(vo -> vo.getApplyReturnsNum() != null)
                    .collect(Collectors.groupingBy(
                            vo -> vo.getSaleAfterOrderId() + "," + vo.getAfterDocumentsId(),
                            Collectors.reducing(
                                    BigDecimal.ZERO,
                                    BizSaleAfterTraceVo.ExcelInfo::getApplyReturnsNum,
                                    BigDecimal::add
                            )
                    ));

            // 第二步：按字符串key去重，每个单据组合只保留一条原始VO做模板
            Map<String, BizSaleAfterTraceVo.ExcelInfo> templateMap = originList.stream()
                    .collect(Collectors.toMap(
                            vo -> vo.getSaleAfterOrderId() + "," + vo.getAfterDocumentsId(),
                            v -> v,
                            (exist, curr) -> exist // 重复只保留第一条
                    ));

            // 第三步：拷贝新VO、赋值汇总数量，不污染原始对象
            return templateMap.values().stream()
                    .map(oldVo -> {
                        BizSaleAfterTraceVo.ExcelInfo newVo = new BizSaleAfterTraceVo.ExcelInfo();
                        BeanUtils.copyProperties(oldVo, newVo);
                        // 拼接key取出汇总数量
                        String key = oldVo.getSaleAfterOrderId() + "," + oldVo.getAfterDocumentsId();
                        newVo.setApplyReturnsNum(sumNumMap.get(key));
                        return newVo;
                    })
                    .collect(Collectors.toList());
        });
        return pdSaleReturnTraceMap;
    }

    @NotNull
    private static List<BizSaleAfterTraceVo.ExcelInfo> buildExcelInfo(BizSaleAfterTraceVo.ProductCard productCard,
                                                                      Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> unSubTraceMap,
                                                                      Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> pdSaleReturnTraceMap,
                                                                      Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> pdActualReturnsNumMap,
                                                                      Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> pdSupplyTraceMap,
                                                                      Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> pdInvoiceTraceMap,
                                                                      Map<Long, List<BizSaleAfterTraceVo.ExcelInfo>> pdActualReissueNumMap) {
        Long pdId = productCard.getPdId();
        List<BizSaleAfterTraceVo.ExcelInfo> excelList = new ArrayList<>();
        if (unSubTraceMap.containsKey(pdId)) {
            List<BizSaleAfterTraceVo.ExcelInfo> excelInfos = unSubTraceMap.get(pdId);
            excelList.addAll(excelInfos);
        }

        if (pdSaleReturnTraceMap.containsKey(pdId)) {
            List<BizSaleAfterTraceVo.ExcelInfo> excelInfos = pdSaleReturnTraceMap.get(pdId);
            // 遍历填写实际退货数量
            if (pdActualReturnsNumMap.containsKey(pdId)) {
                List<BizSaleAfterTraceVo.ExcelInfo> actualReturnsNumList = pdActualReturnsNumMap.get(pdId);
                Map<Long, BigDecimal> result = actualReturnsNumList.stream()
                        .collect(Collectors.groupingBy(
                                BizSaleAfterTraceVo.ExcelInfo::getAfterDocumentsId,
                                Collectors.mapping(
                                        BizSaleAfterTraceVo.ExcelInfo::getActualReturnsNum,
                                        Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                                )
                        ));
                for (BizSaleAfterTraceVo.ExcelInfo excelInfo : excelInfos) {
                    excelInfo.setActualReturnsNum(result.getOrDefault(excelInfo.getAfterDocumentsId(), BigDecimal.ZERO));
                }
            } else {
                for (BizSaleAfterTraceVo.ExcelInfo excelInfo : excelInfos) {
                    excelInfo.setActualReturnsNum(BigDecimal.ZERO);
                }
            }
            excelList.addAll(excelInfos);
        }

        if (pdSupplyTraceMap.containsKey(pdId)) {
            List<BizSaleAfterTraceVo.ExcelInfo> excelInfos = pdSupplyTraceMap.get(pdId);
            for (BizSaleAfterTraceVo.ExcelInfo excelInfo : excelInfos) {
                if (excelInfo.getActualReissueNum() == null) {
                    excelInfo.setActualReissueNum(BigDecimal.ZERO);
                }
                if (excelInfo.getAfterDocumentsDateUnix() != null) {
                    ZonedDateTime zonedDateTime = Instant.ofEpochMilli(excelInfo.getAfterDocumentsDateUnix()).atZone(ZoneId.of("Asia/Shanghai"));
                    excelInfo.setAfterDocumentsDate(Date.from(zonedDateTime.toInstant()));
                }
            }
            excelList.addAll(excelInfos);
        }
        if (pdInvoiceTraceMap.containsKey(pdId)) {
            List<BizSaleAfterTraceVo.ExcelInfo> excelInfos = pdInvoiceTraceMap.get(pdId);
            if (ObjectUtil.isNull(productCard.getSkuPdId())) {
                productCard.setSkuPdId(excelInfos.get(0).getSkuPdId());
                productCard.setSkuPdCode(excelInfos.get(0).getSkuPdCode());
            }
            // 遍历填写实际补发数量
            if (pdActualReissueNumMap.containsKey(pdId)) {
                List<BizSaleAfterTraceVo.ExcelInfo> actualReissueNumList = pdActualReissueNumMap.get(pdId);
                Map<Long, BigDecimal> result = actualReissueNumList.stream()
                        .collect(Collectors.groupingBy(
                                BizSaleAfterTraceVo.ExcelInfo::getAfterDocumentsId,
                                Collectors.mapping(
                                        BizSaleAfterTraceVo.ExcelInfo::getActualReissueNum,
                                        Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                                )
                        ));
                for (BizSaleAfterTraceVo.ExcelInfo excelInfo : excelInfos) {
                    excelInfo.setActualReissueNum(result.getOrDefault(excelInfo.getAfterDocumentsId(), BigDecimal.ZERO));
                    ZonedDateTime zonedDateTime = Instant.ofEpochMilli(excelInfo.getAfterDocumentsDateUnix()).atZone(ZoneId.of("Asia/Shanghai"));
                    excelInfo.setAfterDocumentsDate(Date.from(zonedDateTime.toInstant()));
                }
            } else {
                for (BizSaleAfterTraceVo.ExcelInfo excelInfo : excelInfos) {
                    excelInfo.setActualReissueNum(BigDecimal.ZERO);
                    ZonedDateTime zonedDateTime = Instant.ofEpochMilli(excelInfo.getAfterDocumentsDateUnix()).atZone(ZoneId.of("Asia/Shanghai"));
                    excelInfo.setAfterDocumentsDate(Date.from(zonedDateTime.toInstant()));
                }
            }
            excelList.addAll(excelInfos);
        }

        productCard.setExcelInfos(excelList);
        return excelList;
    }

}
