package com.huake.erp.business.service.purchase;

import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Sets;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderProductVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderProductVersion;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.BizPurchaseQueryService;
import com.huake.erp.business.service.cancel.BizPurchaseOrderCancelService;
import com.huake.erp.business.service.change.BizFactoryInvoiceOrderChangeService;
import com.huake.erp.business.service.change.BizInventoryReminderOrderChangeService;
import com.huake.erp.business.service.sale.BizDomesticOrderProductVersionService;
import com.huake.erp.business.service.sale.BizExportOrderProductVersionService;
import com.huake.erp.business.vo.req.change.BizChangeOrderProductReqVo;
import com.huake.erp.business.vo.req.change.BizOrderChangeOrderReqVo;
import com.huake.erp.business.vo.req.change.BizPurchaseChangeReqVo;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.service.change.FmsInputInvoiceChangeService;
import com.huake.erp.fms.service.change.FmsInvoiceNotificationChangeService;
import com.huake.erp.fms.service.change.FmsPaymentApplyBillChangeService;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.system.util.DecimalFormatUtil;
import com.huake.erp.system.util.SystemConfigCache;
import com.huake.erp.user.vo.resp.SysDecimalRespVo;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.change.WmsEntryChangeService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 采购订单变更服务
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Slf4j
@Service
public class BizPurchaseOrderBaseChangeService extends ServiceImpl<BizPurchaseOrderBaseMapper, BizPurchaseOrderBase> {

    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;

    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private WmsEntryChangeService wmsEntryChangeService;
    @Resource
    private BizFactoryInvoiceOrderChangeService factoryInvoiceOrderChangeService;
    @Resource
    private BizInventoryReminderOrderChangeService inventoryReminderOrderChangeService;
    @Resource
    private FmsInvoiceNotificationChangeService invoiceNotificationChangeService;
    @Resource
    private FmsPaymentApplyBillChangeService paymentApplyBillChangeService;
    @Resource
    private FmsInputInvoiceChangeService inputInvoiceChangeService;
    @Resource
    private BizPurchaseOrderCancelService purchaseOrderCancelService;
    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private BizDomesticOrderProductVersionService domesticOrderProductVersionService;
    @Resource
    private BizExportOrderProductVersionService exportOrderProductVersionService;


    /**
     * 采购订单变更前置黑名单校验
     *
     * @param purchaseId 采购订单Id
     * @return 校验结果
     */
    public BaseResult<Object> beforeBlackListValidation(Long purchaseId) {
        // 校验采购订单是否存在
        BizPurchaseOrderBase purchaseOrder = purchaseOrderService.checkAndGetOrder(purchaseId);
        // 校验采购订单状态是否满足
        if (!checkPurchaseOrderStatus(purchaseOrder)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39536);
        }
        // 校验采购订单是否是合并订单或子单
        if (Objects.equals(purchaseOrder.getPurchaseType(), PurchaseTypeEnum.MERGE.getVal()) || (purchaseOrder.getMasterOrderId() != null && purchaseOrder.getMasterOrderId() != 0)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39540);
        }

        // 以下 3 个校验互不依赖，并行执行以减少总耗时
        SecurityUserInfo user = SecurityUtil.getUser();

        // 校验采购订单是否有采购退货单
        CompletableFuture<BaseResult<Object>> afterSaleFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        long afterSaleOrderCount = afterSalesOrderService.getAfterSaleOrderCountByPurchase(CollUtil.toList(purchaseOrder.getOrderId()));
                        if (afterSaleOrderCount > 0) {
                            return BaseResult.ofFail(BusinessCenterErrorCode.E39545);
                        }
                        return BaseResult.ofSuccess();
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });

        // 判断是否满足发起撤回条件 如果满足 就无需变更走撤回即可
        CompletableFuture<BaseResult<Object>> revokeFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        BaseResult<Object> baseResult = purchaseOrderCancelService.doCheckRevoke(purchaseId, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
                        if (baseResult.isSuccess()) {
                            // 满足撤回条件 无需变更走撤回即可
                            return BaseResult.ofFail(BusinessCenterErrorCode.E39544);
                        }
                        // 不满足撤回 说明可以走变更
                        return BaseResult.ofSuccess();
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });

        // 校验下游单据是否满足发起变更
        CompletableFuture<BaseResult<Object>> downstreamFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return checkDownstream(purchaseOrder);
                    } catch (ServiceException e) {
                        log.error("下游单据校验异常，采购订单Id：{}", purchaseId, e);
                        return BaseResult.ofFail(e.getResultCode(), e.getMessage());
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
        try {
            CompletableFuture.allOf(afterSaleFuture, revokeFuture, downstreamFuture).join();
        } catch (Exception e) {
            log.error("采购订单变更前置黑名单校验异常，采购订单Id：{}", purchaseId, e);
            throw new ServiceException(BusinessCenterErrorCode.E39548);
        }

        // 按优先级检查结果
        BaseResult<Object> result = afterSaleFuture.join();
        if (!result.isSuccess()) {
            return result;
        }
        result = revokeFuture.join();
        if (!result.isSuccess()) {
            return result;
        }
        result = downstreamFuture.join();
        if (result == null || !result.isSuccess()) {
            return result;
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 采购订单变更后置黑名单校验
     *
     * @param purchaseId 采购订单Id
     * @param diffResult 变更差异结果
     * @return 校验结果
     */
    public BaseResult<Object> afterBlackListValidation(Long purchaseId, BizPurchaseChangeReqVo diffResult) {
        wmsEntryChangeService.checkInv(diffResult);
        // 付款单申请单校验
        paymentApplyBillChangeService.checkPurchaseOrderRelateCompletedInvoice(purchaseId, diffResult);
        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> checkDownstream(BizPurchaseOrderBase purchaseOrder) {
        return BaseResult.ofSuccess();
    }

    private boolean checkPurchaseOrderStatus(BizPurchaseOrderBase purchaseOrder) {
        // 如果是冻结状态不能发起变更
        if (Boolean.TRUE.equals(purchaseOrder.getOrderFreezeStatus())) {
            return false;
        }
        Integer orderStatus = purchaseOrder.getOrderStatus();
        // 校验采购订单状态是否满足变更条件
        return BizOrderStatusEnum.COMPLETED.getValue().equals(orderStatus) || BizOrderStatusEnum.EXECUTE.getValue().equals(orderStatus);
    }

    /**
     * 冻结采购订单及下游单据
     *
     * @param sourceOrderId 采购订单Id
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeDownstream(Long sourceOrderId) {
        log.info("purchaseBase freezeDownstream sourceOrderId = {} ", sourceOrderId);
        // 更新采购订单为变更中状态
        purchaseOrderService.updateOrdersStatus(Sets.newHashSet(sourceOrderId), BizOrderStatusEnum.CHANGE_ING.getValue(), BizOrderOperateTypeEnum.CHANGE);
        log.info("purchaseBase freezeDownstream freezeDownstream sourceOrderId = {} ", sourceOrderId);

        // 入库单冻结
        wmsEntryChangeService.freezeOrder(Sets.newHashSet(sourceOrderId));
        // 冻结工厂发货单
        factoryInvoiceOrderChangeService.freezeOrder(Sets.newHashSet(sourceOrderId));
        // 冻结入库提醒单
        inventoryReminderOrderChangeService.freezeOrder(Sets.newHashSet(sourceOrderId));
        // 冻结开票通知单
        invoiceNotificationChangeService.freezeOrder(Sets.newHashSet(sourceOrderId));
        // 冻结付款申请单及付款单
        paymentApplyBillChangeService.freezeOrderForPurchaseOrderChangeWithBackward(Sets.newHashSet(sourceOrderId));
        // 进项发票 冻结
        inputInvoiceChangeService.freezeOrderForPurchaseOrderChange(Sets.newHashSet(sourceOrderId));
    }

    /**
     * 解冻采购订单及下游单据
     *
     * @param sourceOrderId     采购订单Id
     * @param sourceOrderStatus 采购订单状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void unfreezeDownstream(Long sourceOrderId, Integer sourceOrderStatus) {
        // 解冻采购订单
        log.info("purchaseBase unfreezeDownstream sourceOrderId = {} ", sourceOrderId);
        // 恢复采购订单原状态
        purchaseOrderService.updateOrdersStatus(Sets.newHashSet(sourceOrderId), sourceOrderStatus, BizOrderOperateTypeEnum.CHANGE);
        log.info("purchaseBase unfreezeDownstream unfreezeDownstream sourceOrderId = {} ", sourceOrderId);
        // 解冻采购订单下游单据
        wmsEntryChangeService.unFreezeOrder(Sets.newHashSet(sourceOrderId));
        factoryInvoiceOrderChangeService.unFreezeOrder(Sets.newHashSet(sourceOrderId));
        inventoryReminderOrderChangeService.unFreezeOrder(Sets.newHashSet(sourceOrderId));
        invoiceNotificationChangeService.unFreezeOrder(Sets.newHashSet(sourceOrderId));

        // 解冻付款申请单及付款单
        paymentApplyBillChangeService.unFreezeOrderForPurchaseOrderChangeWithBackward(Sets.newHashSet(sourceOrderId));

        // 进项发票 解冻
        inputInvoiceChangeService.unFreezeOrderForPurchaseOrderChange(Sets.newHashSet(sourceOrderId));
    }

    /**
     * 将变更差异通知下游单据
     *
     * @param sourceOrderId 采购订单Id
     * @param param         变更参数
     * @param changeReqVo   变更差异结果（包含变更类型、新增/删除产品、完整产品列表等）
     */
    @Transactional(rollbackFor = Exception.class)
    public List<MessagePushParamVo> applyChangeToDownstream(Long sourceOrderId, BizOrderChangeParamVo param, BizPurchaseChangeReqVo changeReqVo) {
        saleQuantityGate.holdPurchases(List.of(sourceOrderId));
        log.info("applyChangeToDownstream sourceOrderId={}, changeTypes={}", sourceOrderId, changeReqVo.getChangeTypes());
        List<MessagePushParamVo> pushList = new ArrayList<>();
        // 入库单处理
        wmsEntryChangeService.purchaseChangeOrder(CollUtil.toList(changeReqVo), pushList, param);
        // 工厂发货单处理
        factoryInvoiceOrderChangeService.purchaseChangeOrder(CollUtil.toList(changeReqVo), pushList, param);
        // 入库提醒单处理
        inventoryReminderOrderChangeService.changeOrder(CollUtil.toList(changeReqVo), pushList, param);
        // 开票通知单处理(开票通知单暂时不处理)
//        invoiceNotificationChangeService.changeOrder(CollUtil.toList(changeReqVo));

        // 付款申请单及付款单处理
        paymentApplyBillChangeService.changePurchaseOrder(CollUtil.toList(changeReqVo), pushList, param);
        // 进项发票 处理
        inputInvoiceChangeService.changePurchaseOrder(CollUtil.toList(changeReqVo.getPurchaseOrderId()), pushList, param);

        return pushList;
    }


    /**
     * 销售订单发起变更-校验采购订单及下游
     *
     * @param saleOrderId 销售订单Id
     * @return
     */
    public void checkDownstream4Sale(Long saleOrderId) {
        log.info("checkDownstream4Sale saleOrderId = {} ", saleOrderId);
        List<BizPurchaseOrderBase> purchaseBases = purchaseQueryService.getPurchaseBySaleOrderId(saleOrderId);
        if (CollUtil.isEmpty(purchaseBases)) {
            log.error(">>> 销售订单 {} 未关联采购订单", saleOrderId);
            return;
        }
        // 判断对应采购订单是否已被合并
        List<Long> purchaseBaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        Set<Long> masterAndSubIds = new HashSet<>(purchaseBaseIds);
        List<BizPurchaseOrderBase> subBills = purchaseBases.stream().filter(BizPurchaseOrderBase::getSubBill).toList();
        if (CollUtil.isNotEmpty(subBills)) {
            // 获取合并的所有子单信息
            List<Long> masterIds = subBills.stream().map(BizPurchaseOrderBase::getMasterOrderId).distinct().toList();
            List<BizPurchaseOrderBase> allSubBills =
                    purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .in(BizPurchaseOrderBase::getMasterOrderId, masterIds));
            // 校验子单中是否有一个以上销售订单生成的采购订单
            Map<Long, List<BizPurchaseOrderBase>> masterMap =
                    allSubBills.stream()
                            .filter(i -> BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(i.getSaleOrderType())
                                    || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(i.getSaleOrderType()))
                            .collect(Collectors.groupingBy(BizPurchaseOrderBase::getMasterOrderId));
            masterMap.forEach((k, v) -> {
                Set<Long> saleGenerate = v.stream().map(BizPurchaseOrderBase::getSaleOrderId).collect(Collectors.toSet());
                if (saleGenerate.size() > 1) {
                    log.error(">>> 销售订单生成的采购订单合并后不支持变更, 销售订单Id = {} 关联的采购订单Id = {}", saleOrderId, v);
                    throw new ServiceException(BusinessCenterErrorCode.E39563);
                }
            });
            List<Long> allSubBillIds = allSubBills.stream().map(BizPurchaseOrderBase::getOrderId).toList();
            masterAndSubIds.addAll(allSubBillIds);
        }
        // 由统一数量校验方法逐行保留已完成工厂直发数量，不再因存在完成工厂单就禁止整张销售订单变更。
    }

    /**
     * 销售订单发起变更-冻结采购订单及下游
     *
     * @param sourceOrderIds  销售订单Id
     * @param sourceOrderType 销售订单类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeDownstream4Sale(Set<Long> sourceOrderIds, Integer sourceOrderType) {
        log.info("freezeDownstream4Sale sourceOrderIds = {} sourceOrderType = {}", sourceOrderIds, sourceOrderType);
        List<BizPurchaseOrderBase> purchaseBases = purchaseQueryService.getPurchaseBySaleOrderIds(sourceOrderIds);
        purchaseBases = purchaseBases.stream().filter(purchase -> !Objects.equals(purchase.getOrderStatus(), BizOrderStatusEnum.CANCELLED.getValue())).toList();
        if (CollUtil.isEmpty(purchaseBases)) {
            log.warn(">>> 销售订单 {} 未关联采购订单", sourceOrderIds);
            return;
        }
        Set<Long> purchaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toSet());
        log.info("freezeDownstream4Sale freezeOrder sourceOrderIds = {}", sourceOrderIds);
        // 判断是否被合并,如果被合并则获取母单信息
        List<Long> purchaseBaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        Set<Long> masterAndSubIds = new HashSet<>(purchaseBaseIds);
        List<BizPurchaseOrderBase> subBills = purchaseBases.stream().filter(BizPurchaseOrderBase::getSubBill).toList();
        if (CollUtil.isNotEmpty(subBills)) {
            // 获取所有被合并的子单
            List<BizPurchaseOrderBase> allSubBill = purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                    .in(BizPurchaseOrderBase::getMasterOrderId, purchaseBaseIds));
            List<Long> allSubBillIds = allSubBill.stream().map(BizPurchaseOrderBase::getOrderId).toList();
            masterAndSubIds.addAll(allSubBillIds);
        }
        // 冻结母单与子单
        purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .set(BizPurchaseOrderBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(BizPurchaseOrderBase::getOrderId, masterAndSubIds));
        // 采购入库单
        wmsEntryChangeService.freezeOrder(purchaseIds);
        // 工厂发货单
        factoryInvoiceOrderChangeService.freezeOrder(purchaseIds);
        // 冻结进项发票（与采购单冻结口径一致：含合并母单/子单，避免合并场景下发票漏冻）
        inputInvoiceChangeService.freezeOrderForPurchaseOrderChange(masterAndSubIds);
    }

    /**
     * 销售订单发起变更-解冻采购订单及下游
     *
     * @param sourceOrderIds  销售订单Id
     * @param sourceOrderType 销售订单类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void unfreezeDownstream4Sale(Set<Long> sourceOrderIds, Integer sourceOrderType) {
        log.info("unfreezeDownstream4Sale sourceOrderIds = {} sourceOrderType = {}", sourceOrderIds, sourceOrderType);
        List<BizPurchaseOrderBase> purchaseBases = purchaseQueryService.getPurchaseBySaleOrderIds(sourceOrderIds);
        purchaseBases = purchaseBases.stream().filter(purchase -> !Objects.equals(purchase.getOrderStatus(), BizOrderStatusEnum.CANCELLED.getValue())).toList();
        if (CollUtil.isEmpty(purchaseBases)) {
            log.warn(">>> 销售订单 {} 未关联采购订单", sourceOrderIds);
            return;
        }
        Set<Long> purchaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toSet());
        log.info("unfreezeDownstream4Sale unfreezeOrder sourceOrderId = {}", sourceOrderIds);
        // 判断是否被合并,如果被合并则获取母单信息
        List<Long> purchaseBaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        Set<Long> masterAndSubIds = new HashSet<>(purchaseBaseIds);
        List<BizPurchaseOrderBase> subBills = purchaseBases.stream().filter(BizPurchaseOrderBase::getSubBill).toList();
        if (CollUtil.isNotEmpty(subBills)) {
            // 获取所有被合并的子单
            List<BizPurchaseOrderBase> allSubBill = purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                    .in(BizPurchaseOrderBase::getMasterOrderId, purchaseBaseIds));
            List<Long> allSubBillIds = allSubBill.stream().map(BizPurchaseOrderBase::getOrderId).toList();
            masterAndSubIds.addAll(allSubBillIds);
        }
        // 解冻母单与子单
        purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .set(BizPurchaseOrderBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(BizPurchaseOrderBase::getOrderId, masterAndSubIds));
        // 入库单
        wmsEntryChangeService.unFreezeOrder(purchaseIds);
        // 工厂发货单
        factoryInvoiceOrderChangeService.unFreezeOrder(purchaseIds);
        // 解冻进项发票（与冻结口径一致：含合并母单/子单）
        inputInvoiceChangeService.unFreezeOrderForPurchaseOrderChange(masterAndSubIds);
    }


    /**
     * 将变更差异通知下游单据
     *
     * @param purchaseChangeOrder 采购变更明细
     * @param param               变更参数
     * @param changeReqVo         变更差异结果（包含变更类型、新增/删除产品、完整产品列表等）
     * @param pushList
     * @param saleOrderType
     */
    @Transactional(rollbackFor = Exception.class)
    public void applyChangeToDownstream4Sale(BizOrderChangeOrderReqVo purchaseChangeOrder, BizOrderChangeParamVo param, BizSaleChangeReqVo changeReqVo,
                                             List<MessagePushParamVo> pushList, Integer saleOrderType) {
        Long sourceOrderId = purchaseChangeOrder.getSourceOrderId();
        log.info("applyChangeToDownstream4Sale sourceOrderId={}, changeTypes={}", sourceOrderId, changeReqVo.getChangeTypes());
        // 采购订单变更（拆单后变更明细按供货计划单维度下发，sourceOrderId=供货计划单id）
        List<BizPurchaseOrderBase> purchaseBases = purchaseQueryService.getPurchaseBySourceOrderIds(Collections.singletonList(sourceOrderId));
        purchaseBases = purchaseBases.stream().filter(purchase -> !Objects.equals(purchase.getOrderStatus(), BizOrderStatusEnum.CANCELLED.getValue())).toList();
        if (CollUtil.isEmpty(purchaseBases)) {
            return;
        }

        List<Long> purchaseIds = purchaseBases.stream().map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toList());
        saleQuantityGate.holdPurchases(purchaseIds);
        // 数据库产品信息
        List<BizPurchaseOrderProduct> productList = purchaseOrderProductService.findProductByOrderIds(purchaseIds);
        // 变更采购订单产品
        changePurchaseOrderProduct(purchaseChangeOrder, productList, param.getChangeId(), saleOrderType);
        // 如果所有产品的销售数量都为0，将采购订单与销售订单脱离
        Map<Long, List<BizPurchaseOrderProduct>> productMap = productList.stream().collect(Collectors.groupingBy(BizPurchaseOrderProduct::getPurchaseId));
        List<BizPurchaseOrderBase> topLevelPurchases = purchaseBases.stream()
                .filter(purchaseOrderBase -> {
                    List<BizPurchaseOrderProduct> products = productMap.getOrDefault(purchaseOrderBase.getOrderId(),
                            Collections.emptyList());
                    // 无产品行的单据不参与：空流 allMatch 恒为 true，会把没明细可判定的单误脱离
                    return CollUtil.isNotEmpty(products) && products.stream()
                            .allMatch(product -> product.getSaleNum().compareTo(BigDecimal.ZERO) == 0);
                })
                .toList();
        // 变更明细为空且没有单据需要脱离时，不重跑入库单/工厂发货单/进项发票：
        // 计划单删除的兜底下发只补顶级化，重算会把本供货计划单下未涉及的单据一起滚一遍
        if (CollUtil.isNotEmpty(purchaseChangeOrder.getOrderChangeOrderDetailList())
                || CollUtil.isNotEmpty(topLevelPurchases)) {
            // 入库单变更（只处理本供货计划单下的采购订单）
            wmsEntryChangeService.saleChangeOrder(changeReqVo, pushList, param, purchaseIds);
            // 工厂发货单变更（只处理本供货计划单下的采购订单）
            factoryInvoiceOrderChangeService.saleChangeOrder(changeReqVo, pushList, param, purchaseIds);
            // 进项发票变更
            inputInvoiceChangeService.changePurchaseOrder(purchaseIds, pushList, param);
        }
        topLevelPurchases.forEach(this::handlerPurchaseOrderTopLevel);
    }

    /**
     * 采购订单产品变更（由销售订单变更触发）
     * <p>
     * 1. 根据销售订单ID查找关联的采购订单
     * 2. 将变更明细按 pdId 匹配采购产品，减小 saleNum
     * 3. 如果所有产品的 saleNum 都变为 0，将采购订单与销售订单脱离
     * </p>
     *
     * @param purchaseChangeOrder 采购变更明细（包含 pdId 及新的数量）
     * @param productList         采购订单关联产品列表
     * @param saleOrderType
     */
    private void changePurchaseOrderProduct(BizOrderChangeOrderReqVo purchaseChangeOrder, List<BizPurchaseOrderProduct> productList, Long versionId, Integer saleOrderType) {

        // 订单变更单产品信息（同skuPdId多备货方式行合并数量，避免toMap重复键抛异常）
        List<BizChangeOrderProductReqVo> orderChangeOrderDetailList = purchaseChangeOrder.getOrderChangeOrderDetailList();
        Map<Long, BizChangeOrderProductReqVo> productChangeMap = new HashMap<>();
        for (BizChangeOrderProductReqVo detail : orderChangeOrderDetailList) {
            BizChangeOrderProductReqVo merged = productChangeMap.computeIfAbsent(detail.getSkuPdId(), k -> {
                BizChangeOrderProductReqVo created = new BizChangeOrderProductReqVo();
                created.setPdId(detail.getPdId());
                created.setSkuPdId(k);
                created.setNormalQuantity(BigDecimal.ZERO);
                created.setGiveawayQuantity(BigDecimal.ZERO);
                return created;
            });
            merged.setNormalQuantity(AmountUtil.add(merged.getNormalQuantity(), detail.getNormalQuantity()));
            merged.setGiveawayQuantity(AmountUtil.add(merged.getGiveawayQuantity(), detail.getGiveawayQuantity()));
        }

        // 计算销售订单产品本位币单价 基本逻辑 产品本位币金额 / 产品数量 = 本位币单价 赠品暂未参与单价计算
        SysDecimalRespVo config = SystemConfigCache.getConfig(DecimalFormatUtil.AMOUNT_SETTING_KEY);
        Map<Long, BigDecimal> pdSalePriceMap = new HashMap<>();
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(saleOrderType)) {
            List<BizDomesticOrderProductVersion> productVersions = domesticOrderProductVersionService.getOrderProductByVersionId(versionId);
            productVersions = productVersions.stream().filter(v -> v.getCount() != null && v.getCount().compareTo(BigDecimal.ZERO) != 0).toList();
            // 计算销售单价 = 产品本位币金额 / 销售数量
            // 同pdId多行（拆单形态）单价相同，取首个，避免toMap重复键抛异常
            pdSalePriceMap = productVersions.stream()
                    .collect(Collectors.toMap(BizDomesticOrderProductVersion::getPdId,
                            productVersion ->
                                    DecimalFormatUtil.setBigDecimalScale(productVersion.getBaseCurrencyProductAmount().divide(productVersion.getCount(), 7, RoundingMode.HALF_UP), config),
                            (v1, v2) -> v1));
        } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(saleOrderType)) {
            List<BizExportOrderProductVersion> productVersions = exportOrderProductVersionService.getOrderProductByVersionId(versionId);
            productVersions = productVersions.stream().filter(v -> v.getQuantity() != null && v.getQuantity().compareTo(BigDecimal.ZERO) != 0).toList();
            // 计算销售单价 = 产品本位币金额 / 销售数量
            // 同pdId多行（拆单形态）单价相同，取首个，避免toMap重复键抛异常
            pdSalePriceMap = productVersions.stream()
                    .collect(Collectors.toMap(BizExportOrderProductVersion::getPdId,
                            productVersion ->
                                    DecimalFormatUtil.setBigDecimalScale(productVersion.getBaseCurrencyOrderAmount().divide(productVersion.getQuantity(), 7, RoundingMode.HALF_UP), config),
                            (v1, v2) -> v1));
        }

        List<BizPurchaseOrderProduct> updateProductList = Lists.newArrayList();
        for (BizPurchaseOrderProduct product : productList) {
            BizChangeOrderProductReqVo changeDetail = productChangeMap.get(product.getSkuPdId());
            if (Objects.isNull(changeDetail)) {
                continue;
            }
            // 如果新数量 >= 当前销售数量，无需调整
            BigDecimal saleNum = AmountUtil.add(changeDetail.getNormalQuantity(), changeDetail.getGiveawayQuantity());
            if (product.getSaleNum().compareTo(saleNum) <= 0) {
                continue;
            }
            // 设置产品本位币销售单价
            BigDecimal salePrice = pdSalePriceMap.getOrDefault(product.getPdId(), BigDecimal.ZERO);
            product.setSalePrice(salePrice);
            product.setSaleNum(saleNum);
            if (product.getSaleNum().compareTo(BigDecimal.ZERO) == 0) {
                product.setSalePrice(BigDecimal.ZERO);
            }
            updateProductList.add(product);
        }

        // 如果没有更新则不进行数据处理
        if (CollUtil.isEmpty(updateProductList)) {
            return;
        }

        purchaseOrderProductService.updateBatchById(updateProductList);
    }

    /**
     * 将采购订单与销售订单脱离，成为独立的顶级订单
     *
     * @param purchaseOrderBase 采购订单
     */
    private void handlerPurchaseOrderTopLevel(BizPurchaseOrderBase purchaseOrderBase) {
        LambdaUpdateWrapper<BizPurchaseOrderBase> wrapper = new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .eq(BizPurchaseOrderBase::getOrderId, purchaseOrderBase.getOrderId())
                .set(BizPurchaseOrderBase::getSaleOrderType, null)
                .set(BizPurchaseOrderBase::getSaleOrderId, null)
                .set(BizPurchaseOrderBase::getSaleOrderCode, null)
                .set(BizPurchaseOrderBase::getSaleOrderCreateBy, null)
                .set(BizPurchaseOrderBase::getSaleOrderBy, null)
                .set(BizPurchaseOrderBase::getSourceOrderId, null)
                .set(BizPurchaseOrderBase::getSourceOrderCode, null)
                .set(BizPurchaseOrderBase::getSourceOrderCreateBy, null)
                .set(BizPurchaseOrderBase::getSourceOrderBy, null)
                .set(BizPurchaseOrderBase::getSourceOrderType, null);
        purchaseOrderService.update(wrapper);

        // 全景图中的顶级单据处置，更改当前节点为顶级节点
        wmsOrderTraceService.updateTraceTopNote(Collections.singletonList(purchaseOrderBase.getOrderId()));
    }

}
