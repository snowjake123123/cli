package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderFinance;
import com.huake.erp.business.entity.BizPurchaseOrderLogistics;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderTrade;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.vo.resp.BizPurchaseOrderRespVo;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsInputInvoiceRelationOrder;
import com.huake.erp.fms.service.FmsApplyBillRelationOrderService;
import com.huake.erp.fms.service.FmsInputInvoiceRelationOrderService;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * 采购订单合并/取消合并业务层
 * <p>合并：将多张未完成、未提交的独立采购订单合并为一张合并采购母单（预览接口，落库走 save）。
 * 取消合并：合并采购母单在未提交或审批驳回且未产生任何下游业务时，支持整单取消合并：
 * 母单直接删除，全部来源订单解除合并关系恢复为独立采购订单，可分别修改、提交或重新合并。</p>
 *
 * @author jiangzhongcheng
 * @version 1.0
 * @since 2026-09-29
 */
@Slf4j
@Service
public class BizPurchaseOrderMergeService {

    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private BizProductPackSnapshotService productPackSnapshotService;
    @Resource
    private BizCostService costService;
    @Resource
    private BizPurchaseOrderTradeService tradeService;
    @Resource
    private BizPurchaseOrderFinanceService financeService;
    @Resource
    private BizPurchaseOrderLogisticsService logisticsService;
    @Resource
    private BizPurchaseOrderPaymentService paymentPlanService;
    @Resource
    private WmsEntryBaseService wmsEntryBaseService;
    @Resource
    private FmsApplyBillRelationOrderService applyRelationBillService;
    @Resource
    private FmsInputInvoiceRelationOrderService inputInvoiceRelationOrderService;
    @Resource
    private BizFactoryInvoiceOrderService factoryInvoiceOrderService;
    @Resource
    private OperationPermissionCheckService operationPermissionCheckService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;

    /**
     * 合并采购预览
     * <p>按 skuPdId 去重合并产品、费用汇总构建母单预览数据，落库由 save 携带 subIds 完成</p>
     *
     * @param ids 采购订单id集合
     * @return 母单及子单预览数据
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizPurchaseOrderBase.class, ids = "#ids", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#ids")
    public BaseResult<BizPurchaseOrderRespVo> merge(List<Long> ids) {
        // 获取需要合并的所有订单对象集合
        List<BizPurchaseOrderBase> purchaseOrderBases =
                purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                        .eq(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                        .in(BizPurchaseOrderBase::getOrderId, ids));
        // 构建母单对象
        BizPurchaseOrderBase purchaseOrderBase = new BizPurchaseOrderBase();
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        buildMasterObject(purchaseOrderBase, purchaseOrderBases, user);

        // 合并产品信息
        List<BizPurchaseOrderProduct> products = mergeProductInfo(ids);
        // 合并费用信息
        List<BizCost> costInfo = mergeCostInfo(ids);
        // 构建响应对象
        BizPurchaseOrderRespVo respVo = new BizPurchaseOrderRespVo();
        respVo.setOrderBase(purchaseOrderBase);
        respVo.setSubOrderBase(purchaseOrderBases);
        respVo.setOrderProducts(products);
        respVo.setBizCosts(costInfo);

        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 取消合并采购订单
     * <p>母单直接删除（不保留列表、详情和关联查询），全部来源订单解除合并关系恢复为独立采购订单
     * （保留原订单编号、原来源关系和原创建信息），单价、包装方式、交易信息、财务信息、
     * 物流信息、附件继承母单，付款计划及付款方式释义清空（恢复后需重新配置），可重新发起合并。</p>
     *
     * @param id 合并采购母单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizPurchaseOrderBase.class, ids = "#id", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#id")
    public BaseResult<Object> unmerge(Long id) {
        // 前置校验，任一条件不满足则整单不允许取消合并
        BaseResult<Object> checkResult = checkUnmerge(id);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        // 查询母单及全部来源订单，执行取消合并
        BizPurchaseOrderBase masterOrder = purchaseOrderService.checkAndGetOrder(id);
        List<BizPurchaseOrderBase> subOrders = purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                .eq(BizPurchaseOrderBase::getMasterOrderId, id));
        List<Long> subIds = subOrders.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        unmergeHandle(masterOrder, subOrders, subIds);
        return BaseResult.ofSuccess();
    }

    /**
     * 取消合并前置校验
     * <p>任一条件不满足即整单不允许取消合并：当前单据为合并采购母单；合并采购单处于未提交或
     * 审批驳回状态；母单及全部来源订单未冻结、未处于关闭、作废或变更流程；当前用户拥有母单及
     * 全部来源订单的数据权限；未产生入库、付款申请、发票、工厂发货等下游业务。</p>
     *
     * @param id 合并采购母单id
     * @return 校验结果，校验通过返回 success，否则返回对应错误信息
     */
    public BaseResult<Object> checkUnmerge(Long id) {
        // 校验是否为合并采购母单
        BizPurchaseOrderBase masterOrder = purchaseOrderService.checkAndGetOrder(id);
        if (Boolean.TRUE.equals(masterOrder.getSubBill())
                || !PurchaseTypeEnum.MERGE.getVal().equals(masterOrder.getPurchaseType())
                || !BizSourceBillTypeEnum.MERGE.getValue().equals(masterOrder.getSaleOrderType())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_UNMERGE_NOT_MERGE_ORDER);
        }
        // 审核中的单据提示先撤回审核
        Integer flowState = masterOrder.getFlowState();
        if (PcsFlowStateEnum.PENDING.getCode().equals(flowState)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_UNMERGE_PENDING_WITHDRAW_FIRST);
        }
        // 仅未提交、审批驳回状态允许取消合并
        if (!PcsFlowStateEnum.NONE_COMMIT.getCode().equals(flowState)
                && !PcsFlowStateEnum.REJECTED.getCode().equals(flowState)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_UNMERGE_FLOW_STATE_NOT_ALLOW);
        }
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(masterOrder.getOrderStatus())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_UNMERGE_FLOW_STATE_NOT_ALLOW);
        }
        // 母单冻结校验
        if (Boolean.TRUE.equals(masterOrder.getOrderFreezeStatus())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_UNMERGE_ORDER_FROZEN);
        }
        // 查询全部来源订单
        List<BizPurchaseOrderBase> subOrders = purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                .eq(BizPurchaseOrderBase::getMasterOrderId, id));
        if (CollUtil.isEmpty(subOrders)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_UNMERGE_SUB_ORDER_EMPTY);
        }
        // 来源订单冻结、单据状态校验
        for (BizPurchaseOrderBase subOrder : subOrders) {
            if (Boolean.TRUE.equals(subOrder.getOrderFreezeStatus())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_UNMERGE_ORDER_FROZEN);
            }
            if (BizOrderStatusEnum.CANCEL_AND_TO_CANCEL_STATUS.contains(subOrder.getOrderStatus())
                    || BizOrderStatusEnum.CLOSE_AND_TO_CLOSE_STATUS.contains(subOrder.getOrderStatus())
                    || BizOrderStatusEnum.CHANGE_ING.getValue().equals(subOrder.getOrderStatus())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_UNMERGE_ORDER_STATUS_NOT_ALLOW);
            }
        }
        // 校验母单及全部来源订单的数据权限
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        List<Long> masterAndSubIds = new ArrayList<>(subOrders.stream()
                .map(BizPurchaseOrderBase::getOrderId).toList());
        masterAndSubIds.add(id);
        ErrorCodeModel permissionError = operationPermissionCheckService.check(masterAndSubIds, BizPurchaseOrderBase.class,
                new String[]{"prepared_by", "create_by"}, new String[]{"cooperation_by"}, user);
        if (Objects.nonNull(permissionError)) {
            return BaseResult.ofFail(permissionError);
        }
        // 校验母单及全部来源订单未产生下游业务，任一条件不满足则整单不允许取消(合并采购单未产生入库、付款申请、发票、工厂发货)
        ErrorCodeModel downOrderError = checkUnmergeDownOrders(masterAndSubIds);
        if (Objects.nonNull(downOrderError)) {
            return BaseResult.ofFail(downOrderError);
        }
        return BaseResult.ofSuccess();
    }

    @NotNull
    private List<BizCost> mergeCostInfo(List<Long> ids) {
        List<BizCost> costs = costService.list(new LambdaQueryWrapper<BizCost>()
                .in(BizCost::getBillId, ids));
        ArrayList<BizCost> purchaseOrderCosts = costs.stream().collect(Collectors
                .collectingAndThen(Collectors.toCollection(() -> new TreeSet<>(Comparator
                        .comparing(BizCost::getCostId, Comparator.nullsLast(Comparator.naturalOrder())))), ArrayList::new));
        for (BizCost i : purchaseOrderCosts) {
            BigDecimal costAmount = null;
            for (BizCost e : costs) {
                if (Objects.equals(i.getCostId(), e.getCostId()) && Objects.nonNull(e.getCostAmount())) {
                    costAmount = Objects.isNull(costAmount) ? e.getCostAmount() : costAmount.add(e.getCostAmount());
                }
            }
            i.setId(null);
            i.setCostAmount(costAmount);
            i.setBaseCurrencyCostAmount(Objects.isNull(costAmount) || StringUtils.isBlank(i.getCurrencyName())
                    ? null : CurrencyRateConvertUtil.newRuleConvert(i.getCurrencyName(), costAmount));
        }
        return purchaseOrderCosts;
    }

    private List<BizPurchaseOrderProduct> mergeProductInfo(List<Long> ids) {
        List<BizPurchaseOrderProduct> products = purchaseOrderProductService.findProductByOrderIds(ids);
        ArrayList<BizPurchaseOrderProduct> purchaseOrderProducts = products.stream().collect(Collectors
                .collectingAndThen(Collectors.toCollection(() -> new TreeSet<>(Comparator
                        .comparing(BizPurchaseOrderProduct::getSkuPdId))), ArrayList::new));
        purchaseOrderProducts.forEach(i -> {
            i.setId(null);
            BigDecimal purchaseNum = BigDecimal.ZERO;
            BigDecimal saleNum = BigDecimal.ZERO;
            BigDecimal salePrice = null;
            BigDecimal giftNum = BigDecimal.ZERO;
            Map<Long, BizPurchaseOrderProduct> packageMap = MapUtil.newHashMap();
            for (BizPurchaseOrderProduct e : products) {
                if (i.getSkuPdId().equals(e.getSkuPdId())) {
                    if (Objects.isNull(salePrice) || (Objects.nonNull(e.getSalePrice()) && NumberUtil.isLess(e.getSalePrice(), salePrice))) {
                        salePrice = e.getSalePrice();
                    }
                    purchaseNum = purchaseNum.add(e.getPurchaseNum());
                    saleNum = saleNum.add(Objects.isNull(e.getSaleNum()) ? BigDecimal.ZERO : e.getSaleNum());
                    giftNum = giftNum.add(Objects.isNull(e.getGiveawayNum()) ? BigDecimal.ZERO : e.getGiveawayNum());
                    if (Objects.nonNull(e.getPdPackageId()) && !packageMap.containsKey(e.getPdPackageId())) {
                        log.info(i.getPdCode() + ":" + i.getSkuPdId());
                        log.info(e.getPdCode() + ":" + e.getSkuPdId());
                        packageMap.put(e.getPdPackageId(), e);
                    }
                }
            }
            if (saleNum.compareTo(BigDecimal.ZERO) > 0) {
                i.setSaleNum(saleNum);
            }
            i.setSalePrice(salePrice);
            i.setPurchaseNum(purchaseNum);
            i.setGiveawayNum(giftNum);
            // 处理商品包装信息, 如果合并商品de包装快照总数量为1，则取第一个，否则不取为空
            if (MapUtil.isNotEmpty(packageMap) && packageMap.size() == 1) {
                BizPurchaseOrderProduct product = CollUtil.getFirst(packageMap.values());
                i.setPackageSnapshotId(product.getPackageSnapshotId());
                i.setPackageModes(product.getPackageModes());
                i.setPackageCount(product.getPackageCount());
                i.setPackageUnit(product.getPackageUnit());
                i.setPdPackageId(product.getPdPackageId());
            } else {
                i.setPackageSnapshotId(null);
                i.setPackageModes(null);
                i.setPackageCount(null);
                i.setPackageUnit(null);
                i.setPdPackageId(null);
            }
            i.setUnitPrice(null);
            i.setOrderPrice(null);
        });
        return purchaseOrderProducts;
    }

    /**
     * 构建母单对象
     *
     * @param purchaseOrderBase  母单信息
     * @param purchaseOrderBases 子单信息集合
     * @param user               用户信息
     */
    private void buildMasterObject(BizPurchaseOrderBase purchaseOrderBase,
                                   List<BizPurchaseOrderBase> purchaseOrderBases, SecurityUserInfo user) {
        BeanUtils.copyProperties(purchaseOrderBases.get(0), purchaseOrderBase);
        purchaseOrderBase.setOrderId(null);
        purchaseOrderBase.setOrderCode(null);
        purchaseOrderBase.setOrderDate(new Date());
        purchaseOrderBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        purchaseOrderBase.setPurchaseType(PurchaseTypeEnum.MERGE.getVal());
        purchaseOrderBase.setFollowerId(null);
        purchaseOrderBase.setFollowerName(null);
        purchaseOrderBase.setSourceOrderId(null);
        purchaseOrderBase.setSourceOrderCode(null);
        purchaseOrderBase.setSourceOrderCreateBy(null);
        purchaseOrderBase.setSourceOrderBy(null);
        purchaseOrderBase.setSaleOrderId(null);
        purchaseOrderBase.setSaleOrderCode(null);
        purchaseOrderBase.setSaleOrderBy(null);
        purchaseOrderBase.setSaleOrderCreateBy(null);
        purchaseOrderBase.setCreateBy(user.getUserId());
        purchaseOrderBase.setCreateName(user.getRealName());
        purchaseOrderBase.setPreparedBy(user.getUserId());
        purchaseOrderBase.setPreparedName(user.getRealName());
        purchaseOrderBase.setCooperationName(StringUtils.EMPTY);
        purchaseOrderBase.setCooperationBy(null);
        purchaseOrderBase.setSaleOrderType(BizSourceBillTypeEnum.MERGE.getValue());
        purchaseOrderBase.setOrgId(user.getOrgId());
        purchaseOrderBase.setCreateName(user.getRealName());
        // 合并采购订单清空跟单员（需求4.2.3）
        purchaseOrderBase.setFollowerId(null);
        BigDecimal reduce = purchaseOrderBases.stream().map(BizPurchaseOrderBase::getTotalExpensesAmount)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        purchaseOrderBase.setTotalExpensesAmount(reduce);
    }

    /**
     * 校验母单及全部来源订单是否产生下游业务（入库、付款申请、发票、工厂发货）
     *
     * @param masterAndSubIds 母单及全部来源订单id集合
     * @return 校验结果，null 表示未产生下游业务
     */
    private ErrorCodeModel checkUnmergeDownOrders(List<Long> masterAndSubIds) {
        // 入库单（已作废的入库单不拦截）
        List<WmsEntryBase> entryBases = wmsEntryBaseService.list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, masterAndSubIds)
                .eq(WmsEntryBase::getSourceBillType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue()));
        if (entryBases.stream().anyMatch(e -> !BizOrderStatusEnum.CANCELLED.getValue().equals(e.getBillStatus()))) {
            return BusinessCenterErrorCode.BIZ_UNMERGE_HAS_DOWN_ORDER;
        }
        // 付款申请单
        List<FmsApplyBillRelationOrder> applyBills = applyRelationBillService.list(
                new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                        .in(FmsApplyBillRelationOrder::getRelationId, masterAndSubIds)
                        .eq(FmsApplyBillRelationOrder::getRelationBillType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                        .eq(FmsApplyBillRelationOrder::getIsCancel, BizOrderIsCancelEnum.NORMAL.getValue()));
        if (CollUtil.isNotEmpty(applyBills)) {
            return BusinessCenterErrorCode.BIZ_UNMERGE_HAS_DOWN_ORDER;
        }
        // 收票单
        List<FmsInputInvoiceRelationOrder> invoiceBills = inputInvoiceRelationOrderService.list(
                new LambdaQueryWrapper<FmsInputInvoiceRelationOrder>()
                        .in(FmsInputInvoiceRelationOrder::getSourceOrderId, masterAndSubIds)
                        .eq(FmsInputInvoiceRelationOrder::getIsCancel, BizOrderIsCancelEnum.NORMAL.getValue()));
        if (CollUtil.isNotEmpty(invoiceBills)) {
            return BusinessCenterErrorCode.BIZ_UNMERGE_HAS_DOWN_ORDER;
        }
        // 工厂发货单（已作废的不拦截）
        List<BizFactoryInvoiceOrder> factoryInvoices = factoryInvoiceOrderService.list(
                new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                        .in(BizFactoryInvoiceOrder::getSourceOrderId, masterAndSubIds));
        if (factoryInvoices.stream().anyMatch(e -> !BizOrderStatusEnum.CANCELLED.getValue().equals(e.getOrderStatus()))) {
            return BusinessCenterErrorCode.BIZ_UNMERGE_HAS_DOWN_ORDER;
        }
        return null;
    }

    /**
     * 执行取消合并：子单继承母单内容并解除合并关系，母单直接删除
     *
     * @param masterOrder 母单信息
     * @param subOrders   来源订单集合
     * @param subIds      来源订单id集合
     */
    private void unmergeHandle(BizPurchaseOrderBase masterOrder, List<BizPurchaseOrderBase> subOrders, List<Long> subIds) {
        Long masterId = masterOrder.getOrderId();
        // 明细与主单共用母单原换算日期的本位币汇率，避免跨日重估。
        // 子单产品继承母单单价、包装方式并重算产品金额
        List<BizPurchaseOrderProduct> masterProducts = purchaseQueryService.getPurchaseOrderProducts(masterId);
        List<BizPurchaseOrderProduct> subProducts = purchaseOrderProductService.findProductByOrderIds(subIds);
        syncSubProductFromMasterHandle(masterOrder, masterProducts, subProducts);

        // 子单交易信息、财务信息、物流信息继承母单
        inheritSubRelatedInfoFromMaster(masterId, subIds);

        // 子单付款计划清空
        clearSubPaymentPlan(subIds);

        // 子单附件、合同附件继承母单
        inheritSubFilesFromMaster(masterId, subIds);

        // 子单解除合并关系并还原单据状态
        restoreSubOrderHandle(masterOrder, subOrders, subProducts);

        // 删除母单自身的关联数据（需在完成子单继承之后执行）
        deleteMasterRelatedInfoHandle(masterId, masterProducts);
        // 删除母单及溯源记录、备注
        purchaseOrderService.getBaseMapper().deleteByIds(Collections.singletonList(masterId));
        orderTraceService.delete(Collections.singletonList(masterId));
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(Collections.singletonList(masterId),
                BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
    }

    /**
     * 删除母单自身的关联数据：产品行、产品标签、产品快照、包装快照、交易信息、财务信息、
     * 物流信息、付款计划、费用、附件关联
     * <p>母单删除后不再保留任何关联数据，避免残留孤儿数据；附件物理文件由子单的关联记录继续引用，不受影响</p>
     *
     * @param masterId       母单id
     * @param masterProducts 母单产品集合
     */
    private void deleteMasterRelatedInfoHandle(Long masterId, List<BizPurchaseOrderProduct> masterProducts) {
        // 产品行、产品标签及产品快照（SPU/SKU 快照、包装快照）
        if (CollUtil.isNotEmpty(masterProducts)) {
            purchaseOrderProductService.deleteByPurchaseId(Collections.singletonList(masterId), true);
            productSpuSnapshotService.deleteSnapshotByIds(
                    masterProducts.stream().map(BizPurchaseOrderProduct::getSpuSnapshotId)
                            .filter(Objects::nonNull).toList(),
                    masterProducts.stream().map(BizPurchaseOrderProduct::getSkuSnapshotId)
                            .filter(Objects::nonNull).toList());
            List<Long> packageSnapshotIds = masterProducts.stream()
                    .map(BizPurchaseOrderProduct::getPackageSnapshotId)
                    .filter(Objects::nonNull).distinct().toList();
            if (CollUtil.isNotEmpty(packageSnapshotIds)) {
                productPackSnapshotService.removeByIds(packageSnapshotIds);
            }
        }
        // 交易信息、财务信息、物流信息
        tradeService.remove(new LambdaQueryWrapper<BizPurchaseOrderTrade>()
                .eq(BizPurchaseOrderTrade::getPurchaseId, masterId));
        financeService.remove(new LambdaQueryWrapper<BizPurchaseOrderFinance>()
                .eq(BizPurchaseOrderFinance::getPurchaseId, masterId));
        logisticsService.remove(new LambdaQueryWrapper<BizPurchaseOrderLogistics>()
                .eq(BizPurchaseOrderLogistics::getPurchaseId, masterId));
        // 付款计划
        paymentPlanService.deleteByPurchaseIds(Collections.singletonList(masterId));
        // 费用
        costService.remove(new LambdaQueryWrapper<BizCost>()
                .eq(BizCost::getBillId, masterId));
        // 附件、合同附件关联
        sysFileRelatedService.deleteFileRelatedByObjIdsAndObjType(Collections.singletonList(masterId),
                FileObjTypeEnum.PURCHASE_ORDER.getObjType());
    }

    /**
     * 子单产品继承母单单价、包装方式并重算产品金额
     * <p>母单单价或包装信息为空时保留子单原值</p>
     *
     * @param masterOrder    母单信息
     * @param masterProducts 母单产品集合
     * @param subProducts    来源订单产品集合
     */
    private void syncSubProductFromMasterHandle(BizPurchaseOrderBase masterOrder,
                                                List<BizPurchaseOrderProduct> masterProducts,
                                                List<BizPurchaseOrderProduct> subProducts) {
        if (CollUtil.isEmpty(masterProducts) || CollUtil.isEmpty(subProducts)) {
            return;
        }
        masterProducts.forEach(masterProduct -> {
            for (BizPurchaseOrderProduct subProduct : subProducts) {
                if (!masterProduct.getPdId().equals(subProduct.getPdId())) {
                    continue;
                }
                if (Objects.nonNull(masterProduct.getUnitPrice())) {
                    subProduct.setUnitPrice(masterProduct.getUnitPrice());
                    if (Objects.nonNull(subProduct.getPurchaseNum())) {
                        subProduct.setOrderPrice(subProduct.getUnitPrice().multiply(subProduct.getPurchaseNum()));
                    }
                    if (Objects.nonNull(subProduct.getOrderPrice())) {
                        subProduct.setBaseCurrencyProductAmount(CurrencyRateConvertUtil.newRuleConvertByFixedRate(
                                masterOrder.getCurrencyName(), subProduct.getOrderPrice(), masterOrder.getSubmitDateRate()));
                    }
                    subProduct.setBaseCurrencyUnitPrice(CurrencyRateConvertUtil.newRuleConvertByFixedRate(
                            masterOrder.getCurrencyName(), subProduct.getUnitPrice(), masterOrder.getSubmitDateRate()));
                }
                if (Objects.nonNull(masterProduct.getPdPackageId())) {
                    subProduct.setPackageSnapshotId(masterProduct.getPackageSnapshotId());
                    subProduct.setPackageModes(masterProduct.getPackageModes());
                    subProduct.setPackageCount(masterProduct.getPackageCount());
                    subProduct.setPackageUnit(masterProduct.getPackageUnit());
                    subProduct.setPdPackageId(masterProduct.getPdPackageId());
                }
            }
        });
        purchaseOrderProductService.updateBatchById(subProducts);
    }

    /**
     * 子单交易信息、财务信息、物流信息继承母单（删除子单原信息后按母单内容重建）
     *
     * @param masterId 母单id
     * @param subIds   来源订单id集合
     */
    private void inheritSubRelatedInfoFromMaster(Long masterId, List<Long> subIds) {
        BizPurchaseOrderTrade masterTrade = tradeService.getOne(new LambdaQueryWrapper<BizPurchaseOrderTrade>()
                .eq(BizPurchaseOrderTrade::getPurchaseId, masterId));
        BizPurchaseOrderFinance masterFinance = financeService.getOne(new LambdaQueryWrapper<BizPurchaseOrderFinance>()
                .eq(BizPurchaseOrderFinance::getPurchaseId, masterId));
        BizPurchaseOrderLogistics masterLogistics = logisticsService.getOne(new LambdaQueryWrapper<BizPurchaseOrderLogistics>()
                .eq(BizPurchaseOrderLogistics::getPurchaseId, masterId));
        if (Objects.isNull(masterTrade) && Objects.isNull(masterFinance) && Objects.isNull(masterLogistics)) {
            return;
        }
        for (Long subId : subIds) {
            if (Objects.nonNull(masterTrade)) {
                tradeService.remove(new LambdaQueryWrapper<BizPurchaseOrderTrade>()
                        .eq(BizPurchaseOrderTrade::getPurchaseId, subId));
                BizPurchaseOrderTrade subTrade = new BizPurchaseOrderTrade();
                BeanUtils.copyProperties(masterTrade, subTrade);
                subTrade.setId(null);
                subTrade.setPurchaseId(subId);
                tradeService.save(subTrade);
            }
            if (Objects.nonNull(masterFinance)) {
                financeService.remove(new LambdaQueryWrapper<BizPurchaseOrderFinance>()
                        .eq(BizPurchaseOrderFinance::getPurchaseId, subId));
                BizPurchaseOrderFinance subFinance = new BizPurchaseOrderFinance();
                BeanUtils.copyProperties(masterFinance, subFinance);
                subFinance.setId(null);
                subFinance.setPurchaseId(subId);
                financeService.save(subFinance);
            }
            if (Objects.nonNull(masterLogistics)) {
                logisticsService.remove(new LambdaQueryWrapper<BizPurchaseOrderLogistics>()
                        .eq(BizPurchaseOrderLogistics::getPurchaseId, subId));
                BizPurchaseOrderLogistics subLogistics = new BizPurchaseOrderLogistics();
                BeanUtils.copyProperties(masterLogistics, subLogistics);
                subLogistics.setId(null);
                subLogistics.setPurchaseId(subId);
                logisticsService.save(subLogistics);
            }
        }
    }

    /**
     * 子单付款计划清空（同时清空子单付款方式-中文释义）
     * <p>取消合并后子单恢复为独立采购订单，原继承自合并流程的付款计划不再适用，直接清空，
     * 付款方式释义与付款计划配套展示，一并清空，均由业务重新配置</p>
     *
     * @param subIds 来源订单id集合
     */
    private void clearSubPaymentPlan(List<Long> subIds) {
        paymentPlanService.deleteByPurchaseIds(subIds);
        purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .in(BizPurchaseOrderBase::getOrderId, subIds)
                .set(BizPurchaseOrderBase::getChineseInterpretation, null));
    }

    /**
     * 子单附件、合同附件继承母单（复制母单附件关联关系到全部来源订单）
     *
     * @param masterId 母单id
     * @param subIds   来源订单id集合
     */
    private void inheritSubFilesFromMaster(Long masterId, List<Long> subIds) {
        List<SysFileRelated> masterFiles = sysFileRelatedService.list(new LambdaQueryWrapper<SysFileRelated>()
                .eq(SysFileRelated::getObjId, masterId)
                .eq(SysFileRelated::getObjType, FileObjTypeEnum.PURCHASE_ORDER.getObjType()));
        if (CollUtil.isEmpty(masterFiles)) {
            return;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysFileRelated> subFiles = new ArrayList<>();
        for (Long subId : subIds) {
            for (SysFileRelated masterFile : masterFiles) {
                SysFileRelated subFile = new SysFileRelated();
                BeanUtils.copyProperties(masterFile, subFile);
                subFile.setRelatedId(IdWorker.getId());
                subFile.setObjId(subId);
                subFile.setCreateTime(new Date());
                subFile.setCreateBy(user.getUserId());
                subFiles.add(subFile);
            }
        }
        sysFileRelatedService.saveBatch(subFiles);
    }

    /**
     * 子单解除合并关系并还原单据状态
     * <p>恢复为母单当前审核状态（未提交或审批驳回），清空提交时间，按子单自身产品、费用重算总金额</p>
     *
     * @param masterOrder 母单信息
     * @param subOrders   来源订单集合
     * @param subProducts 来源订单产品集合
     */
    private void restoreSubOrderHandle(BizPurchaseOrderBase masterOrder,
                                       List<BizPurchaseOrderBase> subOrders,
                                       List<BizPurchaseOrderProduct> subProducts) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Map<Long, BigDecimal> subPdTotalAmountMap = subProducts.stream()
                .collect(Collectors.groupingBy(BizPurchaseOrderProduct::getPurchaseId,
                        Collectors.reducing(BigDecimal.ZERO, BizPurchaseOrderProduct::getOrderPrice, BigDecimal::add)));
        Date now = new Date();
        for (BizPurchaseOrderBase subOrder : subOrders) {
            BigDecimal pdTotalAmount = subPdTotalAmountMap.getOrDefault(subOrder.getOrderId(), BigDecimal.ZERO);
            BigDecimal expensesAmount = Objects.nonNull(subOrder.getTotalExpensesAmount())
                    ? subOrder.getTotalExpensesAmount() : BigDecimal.ZERO;
            BigDecimal totalOrderAmount = expensesAmount.add(pdTotalAmount);
            purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                    .set(BizPurchaseOrderBase::getMasterOrderId, null)
                    .set(BizPurchaseOrderBase::getSubBill, false)
                    .set(BizPurchaseOrderBase::getOrderStatus, masterOrder.getOrderStatus())
                    .set(BizPurchaseOrderBase::getFlowState, masterOrder.getFlowState())
                    .set(BizPurchaseOrderBase::getSubmitDate, null)
                    .set(BizPurchaseOrderBase::getSubmitDateRate, null)
                    .set(BizPurchaseOrderBase::getTotalProductAmount, pdTotalAmount)
                    .set(BizPurchaseOrderBase::getTotalOrderAmount, totalOrderAmount)
                    .set(BizPurchaseOrderBase::getBaseCurrencyAmount, CurrencyRateConvertUtil.newRuleConvertByFixedRate(
                            masterOrder.getCurrencyName(), totalOrderAmount, masterOrder.getSubmitDateRate()))
                    .set(BizPurchaseOrderBase::getUpdateBy, user.getUserId())
                    .set(BizPurchaseOrderBase::getUpdateTime, now)
                    .eq(BizPurchaseOrderBase::getOrderId, subOrder.getOrderId()));
        }
    }
}
