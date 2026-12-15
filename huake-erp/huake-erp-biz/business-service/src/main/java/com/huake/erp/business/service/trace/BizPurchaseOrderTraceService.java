package com.huake.erp.business.service.trace;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizOrderChangeRecord;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.BizSupplyReturnProduct;
import com.huake.erp.business.enums.BizOrderStageEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.business.service.BizOrderChangeRecordService;
import com.huake.erp.business.service.BizPurchaseQueryService;
import com.huake.erp.business.service.BizSupplyReturnProductService;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.resp.BizPurchasePaymentListVo;
import com.huake.erp.business.vo.resp.trace.BizPurchaseInvoiceVo;
import com.huake.erp.business.vo.resp.trace.BizPurchasePaymentRespVo;
import com.huake.erp.business.vo.resp.trace.BizPurchaseTraceInvoiceNotificationVo;
import com.huake.erp.business.vo.resp.trace.BizPurchaseTraceInvoiceStubVo;
import com.huake.erp.business.vo.resp.trace.BizPurchaseTraceStageVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsInputInvoice;
import com.huake.erp.fms.entity.FmsInvoiceNotification;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelCard;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.enums.FmsReceiptedInvoiceStatusEnum;
import com.huake.erp.fms.service.FmsApplyBillRelationOrderService;
import com.huake.erp.fms.service.FmsInputInvoiceService;
import com.huake.erp.fms.service.FmsInvoiceNotificationRelCardService;
import com.huake.erp.fms.service.FmsInvoiceNotificationRelateService;
import com.huake.erp.fms.service.FmsInvoiceNotificationService;
import com.huake.erp.fms.service.FmsInvoiceStubWriteOffDetailService;
import com.huake.erp.fms.service.FmsPaymentApplyBillService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 采购订单跟踪service
 *
 * @author lw
 * @since 2025-01-16
 */
@Service
@Slf4j
public class BizPurchaseOrderTraceService {


    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private BizOrderChangeRecordService orderChangeRecordService;
    @Resource
    private BizSupplyReturnProductService supplyReturnProductService;
    @Resource
    private FmsApplyBillRelationOrderService applyBillRelationOrderService;
    @Resource
    private FmsPaymentApplyBillService paymentApplyBillService;
    @Resource
    private FmsInvoiceNotificationService invoiceNotificationService;
    @Resource
    private FmsInvoiceNotificationRelateService invoiceNotificationRelateService;
    @Resource
    private FmsInvoiceNotificationRelCardService invoiceNotificationRelCardService;
    @Resource
    private FmsInvoiceStubWriteOffDetailService fmsInvoiceStubWriteOffDetailService;
    @Resource
    private FmsInputInvoiceService inputInvoiceService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 获取采购订单的订单追踪中的付款信息
     *
     * @param purchaseOrderId 采购订单id
     * @return {@link BaseResult }<{@link BizPurchasePaymentRespVo }>
     */
    public BaseResult<BizPurchasePaymentRespVo> getPurchasePaymentTrace(Long purchaseOrderId) {
        // 查询采购单
        List<BizPurchaseOrderBase> purchaseOrderBases = purchaseQueryService.getByOrderIdOrMasterOrderId(purchaseOrderId);
        if (CollUtil.isEmpty(purchaseOrderBases)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        List<Long> purchaseIds = purchaseOrderBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        // 获取采购订单的母单
        Optional<BizPurchaseOrderBase> masterOrderBaseOptional = purchaseOrderBases.stream()
                .filter(p -> BizCommonCheckUtils.isNewOrder(p.getMasterOrderId())).findAny();
        BizPurchasePaymentRespVo bizPurchasePaymentRespVo = new BizPurchasePaymentRespVo();
        // 订单金额/已付款/未付款均为本位币口径（付款申请采购关联行 apply_amount），币别标签取当前组织本位币
        bizPurchasePaymentRespVo.setCurrencyName(OrgBaseCurrencyContext.currentBaseCurrency());
        masterOrderBaseOptional.ifPresent(masterOrderBase ->
                bizPurchasePaymentRespVo.setOrderAmount(masterOrderBase.getBaseCurrencyAmount()));
        // 查询付款申请单和付款单
        List<BizPurchasePaymentListVo> purchasePaymentListVos = paymentApplyBillService.getApplyAndPaymentByPurchaseId(purchaseIds);
        if (CollUtil.isEmpty(purchasePaymentListVos)) {
            return BaseResult.ofSuccess(bizPurchasePaymentRespVo);
        }
        // 查询付款单的水单附件
        List<Long> paymentBillIds = purchasePaymentListVos.stream().map(BizPurchasePaymentListVo::getPaymentBillId).distinct().toList();
        Map<Long, List<BizFileResp>> fileRelateMap = fileRelatedSearchService.getFullFileMapByObjId(paymentBillIds, FileObjTypeEnum.PAYMENT_BILL_BANK_RECEIPT.getObjType());
        purchasePaymentListVos.forEach(vo -> vo.setBizFileRespList(fileRelateMap.get(vo.getPaymentBillId())));
        bizPurchasePaymentRespVo.setPurchasePaymentList(purchasePaymentListVos);
        // 过滤出已完成的非红单的付款单对应的已完成的付款申请单（存在付款单红冲的情况，即付款单已完成但是付款申请单未完成的情况，计算已付款金额时候需要排除掉）
        List<Long> completedApplyBillIds = purchasePaymentListVos.stream()
                .filter(vo -> Objects.nonNull(vo.getPaymentRelationId())
                        && BizOrderStatusEnum.COMPLETED.getValue().equals(vo.getPaymentBillStatus())
                        && !vo.getIsRedBill()
                        && FmsPaymentStatusEnum.PAID.getVal().equals(vo.getApplyPaymentStatus()))
                .map(BizPurchasePaymentListVo::getApplyBillId)
                .distinct()
                .collect(Collectors.toList());
        // 查询付款申请单的关联订单，取出有已完成付款单的付款申请金额
        BigDecimal totalActualAmount = BigDecimal.ZERO;
        if (CollUtil.isNotEmpty(completedApplyBillIds)) {
            List<FmsApplyBillRelationOrder> applyBillRelationOrders = applyBillRelationOrderService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                    .in(FmsApplyBillRelationOrder::getRelationId, purchaseIds).eq(FmsApplyBillRelationOrder::getIsPurExpense, true));
            totalActualAmount = applyBillRelationOrders.stream().filter(a -> completedApplyBillIds.contains(a.getBillId()))
                    .map(FmsApplyBillRelationOrder::getApplyAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        bizPurchasePaymentRespVo.setPaymentAmount(totalActualAmount);
        bizPurchasePaymentRespVo.setUnPaymentAmount(bizPurchasePaymentRespVo.getOrderAmount().subtract(totalActualAmount));
        return BaseResult.ofSuccess(bizPurchasePaymentRespVo);
    }


    /**
     * 采购订单各阶段状态跟踪
     *
     * @param purchaseId 采购订单id
     * @return {@link BaseResult }<{@link BizPurchaseTraceStageVo }>
     */
    public BaseResult<BizPurchaseTraceStageVo> traceStage(Long purchaseId) {
        BizPurchaseOrderBase purchaseOrderBase = purchaseQueryService.checkAndGetOrder(purchaseId);
        // 如果是母单
        if (PurchaseTypeEnum.MERGE.getVal().equals(purchaseOrderBase.getPurchaseType()) || BizSourceBillTypeEnum.MERGE.getValue().equals(purchaseOrderBase.getSaleOrderType())) {
            return mergePurchaseTraceStage(purchaseId);
        }
        BizPurchaseTraceStageVo traceStageVo = new BizPurchaseTraceStageVo();
        // 采购订单状态
        traceStageVo.setOrderStatus(purchaseOrderBase.getOrderStatus());
        traceStageVo.setOrderStageStatus(BizOrderStageEnum.convert(BizOrderStatusEnum.getEnumByValue(purchaseOrderBase.getOrderStatus())).getStageStatus());
        // 付款阶段状态
        traceStageVo.setPaymentStatus(getPaymentStatus(purchaseOrderBase, getPaidAmountByPurchaseId(Lists.newArrayList(purchaseId))));
        // 入库阶段状态
        List<BizPurchaseOrderProduct> purchaseOrderProducts = purchaseQueryService.getPurchaseOrderProducts(purchaseId);
        traceStageVo.setEntryStatus(getEntryStatus(purchaseOrderProducts));
        // 开票阶段状态
        traceStageVo.setInvoiceStatus(getInvoiceStatus(Lists.newArrayList(purchaseId), purchaseOrderBase.getBaseCurrencyAmount()));
        // 查询采购退货单
        List<BizSupplyReturnProduct> supplyReturnProducts = supplyReturnProductService.getPurchaseReturns(Lists.newArrayList(purchaseId));
        if (CollUtil.isNotEmpty(supplyReturnProducts)) {
            // 采购数量
            BigDecimal purchaseNums = purchaseOrderProducts.stream().map(BizPurchaseOrderProduct::getPurchaseNum).reduce(BigDecimal.ZERO, BigDecimal::add);
            // 已退货数量
            List<BizSupplyReturnProduct> completedSupplyReturnProducts = supplyReturnProducts.stream().filter(a ->
                    a.getBillStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())).toList();
            BigDecimal returnedNums = completedSupplyReturnProducts.stream()
                    .map(product -> product.returnQuantity(WarehouseTypeEnum.STANDARD))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            // 退货阶段状态 已退货数量大于采购数量则全部退货
            if (returnedNums.compareTo(purchaseNums) >= 0) {
                traceStageVo.setReturnStatus(3);
            } else if (returnedNums.compareTo(BigDecimal.ZERO) > 0) {
                traceStageVo.setReturnStatus(2);
            }
        }
        return BaseResult.ofSuccess(traceStageVo);
    }

    /**
     * 按采购明细实收数量计算入库状态，不依赖可能滞后的订单阶段缓存。
     *
     * @param products 采购订单明细
     * @return 入库阶段状态
     */
    private Integer getEntryStatus(List<BizPurchaseOrderProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return WmsEntryStatusEnum.NO_ENTRY.getEntryStatus();
        }
        boolean hasReceived = products.stream().anyMatch(product -> ObjectUtil.defaultIfNull(
                product.getActualInStorage(), BigDecimal.ZERO).compareTo(BigDecimal.ZERO) > 0);
        if (!hasReceived) {
            return WmsEntryStatusEnum.NO_ENTRY.getEntryStatus();
        }
        boolean allReceived = products.stream().allMatch(product -> ObjectUtil.defaultIfNull(
                product.getActualInStorage(), BigDecimal.ZERO).compareTo(AmountUtil.add(
                ObjectUtil.defaultIfNull(product.getPurchaseNum(), BigDecimal.ZERO),
                ObjectUtil.defaultIfNull(product.getGiveawayNum(), BigDecimal.ZERO))) >= 0);
        return allReceived ? WmsEntryStatusEnum.IS_ENTRY.getEntryStatus()
                : WmsEntryStatusEnum.PART_ENTRY.getEntryStatus();
    }

    /**
     * 一次查询采购订单当前已付款申请金额，供单据和合并单阶段计算共用。
     *
     * @param purchaseIds 采购订单id
     * @return 按采购订单id汇总的已付款金额
     */
    private Map<Long, BigDecimal> getPaidAmountByPurchaseId(List<Long> purchaseIds) {
        if (CollUtil.isEmpty(purchaseIds)) {
            return Map.of();
        }
        List<BizPurchasePaymentListVo> paymentDetails = paymentApplyBillService.getApplyAndPaymentByPurchaseId(purchaseIds);
        List<Long> completedApplyBillIds = paymentDetails.stream()
                .filter(payment -> Objects.nonNull(payment.getPaymentRelationId())
                        && BizOrderStatusEnum.COMPLETED.getValue().equals(payment.getPaymentBillStatus())
                        && Boolean.FALSE.equals(payment.getIsRedBill())
                        && FmsPaymentStatusEnum.PAID.getVal().equals(payment.getApplyPaymentStatus()))
                .map(BizPurchasePaymentListVo::getApplyBillId).distinct().toList();
        if (CollUtil.isEmpty(completedApplyBillIds)) {
            return Map.of();
        }
        List<FmsApplyBillRelationOrder> paidAmounts = applyBillRelationOrderService.list(
                new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                        .in(FmsApplyBillRelationOrder::getRelationId, purchaseIds)
                        .in(FmsApplyBillRelationOrder::getBillId, completedApplyBillIds)
                        .eq(FmsApplyBillRelationOrder::getIsCancel, 0)
                        .eq(FmsApplyBillRelationOrder::getIsPurExpense, true));
        Map<Long, BigDecimal> amountMap = new HashMap<>();
        for (FmsApplyBillRelationOrder paidAmount : paidAmounts) {
            if (paidAmount.getRelationId() != null) {
                amountMap.merge(paidAmount.getRelationId(),
                        ObjectUtil.defaultIfNull(paidAmount.getApplyAmount(), BigDecimal.ZERO), BigDecimal::add);
            }
        }
        return amountMap;
    }

    /**
     * 按已完成付款申请金额计算单个采购订单的付款状态。
     *
     * @param purchaseOrderBase 采购订单
     * @param paidAmountMap 按订单id汇总的已付款金额
     * @return 付款阶段状态
     */
    private Integer getPaymentStatus(BizPurchaseOrderBase purchaseOrderBase, Map<Long, BigDecimal> paidAmountMap) {
        BigDecimal originalAmount = purchaseOrderBase.getTotalOrderAmount();
        if (originalAmount != null && originalAmount.compareTo(BigDecimal.ZERO) == 0) {
            return FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED.getVal();
        }
        BigDecimal paidAmount = paidAmountMap.getOrDefault(purchaseOrderBase.getOrderId(), BigDecimal.ZERO);
        BigDecimal orderAmount = purchaseOrderBase.getBaseCurrencyAmount();
        if (orderAmount == null || paidAmount.compareTo(BigDecimal.ZERO) == 0) {
            return FmsPaymentStatusEnum.UNPAID.getVal();
        }
        return paidAmount.compareTo(orderAmount) >= 0 ? FmsPaymentStatusEnum.PAID.getVal()
                : FmsPaymentStatusEnum.PARTIAL_PAYMENT.getVal();
    }

    /**
     * 合并采购订单的付款阶段状态。
     *
     * @param statuses 子单付款状态
     * @return 合并后的付款状态
     */
    private Integer aggregatePaymentStatus(List<Integer> statuses) {
        if (CollUtil.isEmpty(statuses) || statuses.stream().allMatch(FmsPaymentStatusEnum.UNPAID.getVal()::equals)) {
            return FmsPaymentStatusEnum.UNPAID.getVal();
        }
        if (statuses.stream().allMatch(FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED.getVal()::equals)) {
            return FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED.getVal();
        }
        if (statuses.stream().allMatch(status -> FmsPaymentStatusEnum.PAID.getVal().equals(status)
                || FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED.getVal().equals(status))) {
            return FmsPaymentStatusEnum.PAID.getVal();
        }
        return FmsPaymentStatusEnum.PARTIAL_PAYMENT.getVal();
    }

    /**
     * 按当前有效发票核销金额计算采购订单收票状态。
     *
     * @param purchaseIds 采购订单id
     * @param baseAmount 采购订单本位币金额
     * @return 收票阶段状态
     */
    private Integer getInvoiceStatus(List<Long> purchaseIds, BigDecimal baseAmount) {
        if (CollUtil.isEmpty(purchaseIds)) {
            return FmsReceiptedInvoiceStatusEnum.NOT_RECEIPTED_INVOICE.getStatus();
        }
        BigDecimal invoicedAmount = fmsInvoiceStubWriteOffDetailService
                .getRelInvoiceStubForPurchaseTrace(purchaseIds, SecurityUtil.getUser().getOrgId()).stream()
                .map(BizPurchaseTraceInvoiceStubVo::getCurrentWriteOffAmount)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (invoicedAmount.compareTo(BigDecimal.ZERO) == 0) {
            return FmsReceiptedInvoiceStatusEnum.NOT_RECEIPTED_INVOICE.getStatus();
        }
        if (ObjectUtil.defaultIfNull(baseAmount, BigDecimal.ZERO).subtract(invoicedAmount)
                .compareTo(new BigDecimal("0.01")) < 0) {
            return FmsReceiptedInvoiceStatusEnum.RECEIPTED_INVOICE.getStatus();
        }
        return FmsReceiptedInvoiceStatusEnum.PART_RECEIPTED_INVOICE.getStatus();
    }


    /**
     * 母单采购订单各阶段状态跟踪
     *
     * @param purchaseId 母单采购订单id
     * @return {@link BaseResult }<{@link BizPurchaseTraceStageVo }>
     */
    private BaseResult<BizPurchaseTraceStageVo> mergePurchaseTraceStage(Long purchaseId) {
        List<BizPurchaseOrderBase> purchaseOrderBases = purchaseQueryService.getByOrderIdOrMasterOrderId(purchaseId);
        if (CollUtil.isEmpty(purchaseOrderBases)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        Optional<BizPurchaseOrderBase> masterPurchaseOp = purchaseOrderBases.stream().filter(v -> v.getOrderId().equals(purchaseId)).findFirst();
        BizPurchaseOrderBase masterPurchaseOrder = null;
        if (masterPurchaseOp.isPresent()) {
            masterPurchaseOrder = masterPurchaseOp.get();
        }
        if (Objects.isNull(masterPurchaseOrder)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        BizPurchaseTraceStageVo traceStageVo = new BizPurchaseTraceStageVo();
        // 采购订单状态
        traceStageVo.setOrderStatus(masterPurchaseOrder.getOrderStatus());
        traceStageVo.setOrderStageStatus(BizOrderStageEnum.convert(BizOrderStatusEnum.getEnumByValue(masterPurchaseOrder.getOrderStatus())).getStageStatus());
        List<BizPurchaseOrderBase> detailPurchaseOrders = purchaseOrderBases.stream()
                .filter(order -> !PurchaseTypeEnum.MERGE.getVal().equals(order.getPurchaseType())
                        && !BizSourceBillTypeEnum.MERGE.getValue().equals(order.getSaleOrderType())).toList();
        List<Long> purchaseIds = detailPurchaseOrders.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        List<BizPurchaseOrderProduct> purchaseOrderProducts = purchaseQueryService.getPurchaseOrderProducts(purchaseIds);
        Map<Long, BigDecimal> paidAmountMap = getPaidAmountByPurchaseId(purchaseIds);
        List<Integer> paymentStatuses = detailPurchaseOrders.stream()
                .map(order -> getPaymentStatus(order, paidAmountMap)).toList();
        List<BizPurchaseOrderBase> receiptRequiredOrders = detailPurchaseOrders.stream()
                .filter(order -> order.getTotalOrderAmount() == null
                        || order.getTotalOrderAmount().compareTo(BigDecimal.ZERO) != 0)
                .toList();
        List<Long> receiptRequiredPurchaseIds = receiptRequiredOrders.stream()
                .map(BizPurchaseOrderBase::getOrderId).toList();
        BigDecimal totalOrderAmount = receiptRequiredOrders.stream().map(BizPurchaseOrderBase::getBaseCurrencyAmount)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        traceStageVo.setEntryStatus(getEntryStatus(purchaseOrderProducts));
        traceStageVo.setPaymentStatus(aggregatePaymentStatus(paymentStatuses));
        traceStageVo.setInvoiceStatus(receiptRequiredOrders.isEmpty()
                ? FmsReceiptedInvoiceStatusEnum.NO_RECEIPT_REQUIRED.getStatus()
                : getInvoiceStatus(receiptRequiredPurchaseIds, totalOrderAmount));
        // 查询采购退货单
        List<BizSupplyReturnProduct> supplyReturnProducts = supplyReturnProductService.getPurchaseReturns(purchaseIds);
        if (CollUtil.isNotEmpty(supplyReturnProducts)) {
            Map<Long, List<BizPurchaseOrderProduct>> purchaseOrderPdMap = purchaseOrderProducts.stream().collect(Collectors.groupingBy(BizPurchaseOrderProduct::getPurchaseId));
            Set<Integer> returnStatusSet = new HashSet<>();
            List<BizSupplyReturnProduct> completedSupplyReturnProducts = supplyReturnProducts.stream().filter(a ->
                    a.getBillStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())).collect(Collectors.toList());
            // 已完成产品的退货数量
            BigDecimal returnsNums = completedSupplyReturnProducts.stream()
                    .map(product -> product.returnQuantity(WarehouseTypeEnum.STANDARD))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            for (Map.Entry<Long, List<BizPurchaseOrderProduct>> entry : purchaseOrderPdMap.entrySet()) {
                List<BizPurchaseOrderProduct> entryValue = entry.getValue();
                // 采购数量
                BigDecimal purchaseNums = entryValue.stream().map(BizPurchaseOrderProduct::getPurchaseNum).reduce(BigDecimal.ZERO, BigDecimal::add);
                // 退货阶段状态
                if (returnsNums.compareTo(purchaseNums) >= 0) {
                    returnStatusSet.add(3);
                } else if (returnsNums.compareTo(BigDecimal.ZERO) > 0) {
                    returnStatusSet.add(2);
                }
            }
            // 如果包含部分退货，母单状态也是部分退货 如果不含部分且含全部 则母单显示全部退货
            if (returnStatusSet.contains(2)) {
                traceStageVo.setReturnStatus(2);
            } else if (returnStatusSet.contains(3)) {
                traceStageVo.setReturnStatus(3);
            }
        }
        return BaseResult.ofSuccess(traceStageVo);
    }


    /**
     * 采购订单跟踪记录
     *
     * @param purchaseId 采购订单id
     * @return {@link BaseResult }<{@link BizOrderChangeRecord }>
     */
    public BaseResult<List<BizOrderChangeRecord>> traceRecord(Long purchaseId) {
        BizPurchaseOrderBase purchaseOrderBase = purchaseQueryService.checkAndGetOrder(purchaseId);
        List<BizOrderChangeRecord> orderChangeRecords = orderChangeRecordService.getTraceRecord(purchaseId);
        if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(purchaseOrderBase.getOrderStatus())) {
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
     * 获取采购订单收票跟踪，顶部统计使用本位币金额，存根核销金额保留人民币口径。
     *
     * @param purchaseOrderId 采购订单id
     * @return {@link BaseResult }<{@link BizPurchaseInvoiceVo }>
     */
    public BaseResult<BizPurchaseInvoiceVo> getPurchaseInvoiceTrace(Long purchaseOrderId) {
        // 根据采购订单id查询采购订单或者母单为当前id的采购订单(id为本身的单据和自己的子单信息)
        List<BizPurchaseOrderBase> purchaseOrderBases = purchaseQueryService.getByOrderIdOrMasterOrderId(purchaseOrderId);
        if (CollUtil.isEmpty(purchaseOrderBases)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        List<Long> purchaseIds = purchaseOrderBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        // 获取采购订单的母单
        Optional<BizPurchaseOrderBase> masterOrderBaseOptional = purchaseOrderBases.stream()
                .filter(p -> BizCommonCheckUtils.isNewOrder(p.getMasterOrderId())).findAny();
        BizPurchaseInvoiceVo purchaseInvoiceVo = new BizPurchaseInvoiceVo();
        // 订单金额取母单本位币口径，币别标签取当前组织本位币
        purchaseInvoiceVo.setCurrencyName(OrgBaseCurrencyContext.currentBaseCurrency());
        BigDecimal orderAmount = BigDecimal.ZERO;
        if (masterOrderBaseOptional.isPresent()) {
            BizPurchaseOrderBase masterOrderBase = masterOrderBaseOptional.get();
            if (masterOrderBase.getBaseCurrencyAmount() != null) {
                orderAmount = masterOrderBase.getBaseCurrencyAmount();
            }
            purchaseInvoiceVo.setOrderAmount(orderAmount);
        }
        // 发票存根：采购订单对应的进项发票中核销的发票存根
        List<BizPurchaseTraceInvoiceStubVo> invoiceStubList = fmsInvoiceStubWriteOffDetailService
                .getRelInvoiceStubForPurchaseTrace(purchaseIds, SecurityUtil.getUser().getOrgId());
        if (CollUtil.isNotEmpty(invoiceStubList)) {
            // 发票原件附件
            List<Long> invoiceStubIds = invoiceStubList.stream().map(BizPurchaseTraceInvoiceStubVo::getInvoiceStubId).toList();
            Map<Long, List<BizFileResp>> fileMap = fileRelatedSearchService
                    .getFullFileMapByObjId(invoiceStubIds, FileObjTypeEnum.INVOICE_STUB.getObjType());
            invoiceStubList.forEach(stub -> stub.setFileResp(fileMap.get(stub.getInvoiceStubId())));
        }
        purchaseInvoiceVo.setInvoiceStubList(invoiceStubList);
        // 已收票取进项发票本位币快照，与是否绑定人民币存根无关；逻辑删除由 MyBatis-Plus 过滤。
        List<FmsInputInvoice> inputInvoices = inputInvoiceService.list(new LambdaQueryWrapper<FmsInputInvoice>()
                .select(FmsInputInvoice::getInvoiceId, FmsInputInvoice::getInvoicedAmount)
                .in(FmsInputInvoice::getRelOrderId, purchaseIds)
                .eq(FmsInputInvoice::getRelOrderType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue()));
        BigDecimal inputAmount = inputInvoices.stream()
                .collect(Collectors.toMap(FmsInputInvoice::getInvoiceId, invoice -> invoice, (first, duplicate) -> first))
                .values().stream()
                .map(FmsInputInvoice::getInvoicedAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        purchaseInvoiceVo.setInputAmount(inputAmount);
        // 历史迁移数据的母单本位币金额可能为空，未收票金额置空返回，避免 NPE（缺陷：订单跟踪收票页签报错）
        purchaseInvoiceVo.setUnInputAmount(Objects.isNull(orderAmount) ? null : orderAmount.subtract(inputAmount));
        // 开票通知单
        List<FmsInvoiceNotificationRelCard> invoiceNotificationRelCards = invoiceNotificationRelCardService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<FmsInvoiceNotificationRelCard>()
                        .in(FmsInvoiceNotificationRelCard::getSourceOrderId, purchaseIds));
        if (CollUtil.isNotEmpty(invoiceNotificationRelCards)) {
            Set<Long> invoiceIds = invoiceNotificationRelCards.stream().map(FmsInvoiceNotificationRelCard::getInvoiceId)
                    .collect(Collectors.toSet());
            List<FmsInvoiceNotification> invoiceNotifications = invoiceNotificationService.list(
                    new LambdaQueryWrapper<FmsInvoiceNotification>().in(FmsInvoiceNotification::getInvoiceId, invoiceIds));
            List<BizPurchaseTraceInvoiceNotificationVo> traceInvoiceNotificationVos = invoiceNotifications.stream()
                    .map(invoiceNotification -> {
                        BizPurchaseTraceInvoiceNotificationVo invoiceNotificationVo = new BizPurchaseTraceInvoiceNotificationVo();
                        invoiceNotificationVo.setInvoiceId(invoiceNotification.getInvoiceId());
                        invoiceNotificationVo.setInvoiceCode(invoiceNotification.getInvoiceCode());
                        invoiceNotificationVo.setOrderDate(invoiceNotification.getOrderDate());
                        invoiceNotificationVo.setOrderStatus(invoiceNotification.getOrderStatus());
                        // 申请人未返回时（如自动流转生成的开票通知单），回落为制单人
                        invoiceNotificationVo.setApplicantName(StrUtil.blankToDefault(
                                invoiceNotification.getApplicantName(), invoiceNotification.getCreateName()));
                        invoiceNotificationVo.setBillType(invoiceNotification.getBillType());
                        invoiceNotificationVo.setApplyInvoiceAmount(invoiceNotification.getTotalInvoiceAmount());
                        return invoiceNotificationVo;
                    }).collect(Collectors.toList());
            purchaseInvoiceVo.setInvoiceNotifications(traceInvoiceNotificationVos);
        }
        return BaseResult.ofSuccess(purchaseInvoiceVo);
    }
}
