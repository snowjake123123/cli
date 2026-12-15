package com.huake.erp.fms.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialTriggerService;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizReceiptStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizEcommerceOrderReceiptService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizSaleOrderCompleteConditionService;
import com.huake.erp.business.service.imports.ErpService;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsCollectionClaimMapper;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.service.FmsCollectionClaimRelateService;
import com.huake.erp.fms.service.FmsCollectionClaimService;
import com.huake.erp.inter.ErpServiceFactory;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 收款认领单作废服务
 *
 * @author kimi
 * @since 2024-11-12
 **/
@Service
@Slf4j
public class FmsCollectionClaimCancelService extends ServiceImpl<FmsCollectionClaimMapper, FmsCollectionClaim> {
    @Resource
    private FmsTaxRefundFilingMaterialTriggerService filingMaterialTriggerService;
    @Resource
    private FmsCollectionClaimRelateService fmsCollectionClaimRelateService;
    @Resource
    private FmsCollectionClaimService fmsCollectionClaimService;
    @Resource
    private FmsForeignExchangeToBillCancelService fmsForeignExchangeToBillCancelService;
    @Resource
    private BizExportOrderBaseService bizExportOrderBaseService;
    @Resource
    private BizDomesticOrderBaseService bizDomesticOrderBaseService;
    @Resource
    private BizEcommerceOrderReceiptService bizEcommerceOrderReceiptService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;
    @Resource
    private ErpServiceFactory erpServiceFactory;
    @Resource
    private BizSaleOrderCompleteConditionService saleOrderCompleteConditionService;

    /**
     * 根据销售订单获取收款认领单提交人数据集合
     *
     * @param saleId 销售订单id
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderSubmitList(Long saleId) {
        log.info("FmsCollectionClaimCancelService::getOrderCreatorList...");
        List<FmsCollectionClaimRelate> relates = fmsCollectionClaimRelateService.list(new LambdaQueryWrapper<FmsCollectionClaimRelate>()
                .in(FmsCollectionClaimRelate::getRelatedOrderId, saleId));
        if (CollUtil.isEmpty(relates)) {
            return CollUtil.newArrayList();
        }
        Set<Long> claimIds = relates.stream().map(FmsCollectionClaimRelate::getOrderId).collect(Collectors.toSet());
        List<FmsCollectionClaim> claims = listByIds(claimIds);
        claims = claims.stream().filter(v ->
                        Objects.equals(v.getOrderType(), BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue()))
                .toList();
        List<BizOrderCreatorVO> creatorVos = new ArrayList<>();
        claims.forEach(claim -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(claim.getOrderId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue());
            bizOrderCreatorVo.setOrderCode(claim.getOrderCode());
            bizOrderCreatorVo.setCreateBy(claim.getSubmitBy());
            bizOrderCreatorVo.setCreateName(claim.getSubmitName());
            if (claim.getSubmitBy() == null) {
                bizOrderCreatorVo.setCreateBy(claim.getCreateBy());
                bizOrderCreatorVo.setCreateName(claim.getCreateName());
            }
            creatorVos.add(bizOrderCreatorVo);
        });
        return creatorVos;
    }

    /**
     * 根据销售订单获取收款单、收款认领单制单人数据集合
     *
     * @param saleId 销售订单id
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Long saleId) {
        log.info("FmsCollectionClaimCancelService::getOrderCreatorList...");
        List<FmsCollectionClaimRelate> relates = fmsCollectionClaimRelateService.list(new LambdaQueryWrapper<FmsCollectionClaimRelate>()
                .in(FmsCollectionClaimRelate::getRelatedOrderId, saleId));
        if (CollUtil.isEmpty(relates)) {
            return CollUtil.newArrayList();
        }
        Map<Long, List<FmsCollectionClaimRelate>> relatedMap = relates.stream().collect(Collectors.groupingBy(FmsCollectionClaimRelate::getOrderId));
        List<FmsCollectionClaim> claims = listByIds(relatedMap.keySet());
        List<BizOrderCreatorVO> creatorVos = new ArrayList<>();
        claims.forEach(claim -> {
            //外汇到账单无需审批节点制单人
            if (Objects.equals(claim.getOrderType(), BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue())) {
                return;
            }
            //收款单、收款认领单添加制单人
            BizOrderCreatorVO orderCreator = new BizOrderCreatorVO();
            orderCreator.setOrderId(claim.getOrderId());
            orderCreator.setOrderType(claim.getOrderType());
            orderCreator.setOrderCode(claim.getOrderCode());
            orderCreator.setCreateBy(claim.getCreateBy());
            orderCreator.setCreateName(claim.getCreateName());
            creatorVos.add(orderCreator);
            //收款认领单：没提交：只给制单人，提交了：制单人、认领人、提交人都发
            if (Objects.equals(claim.getOrderType(), BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue())) {
                if (Objects.equals(claim.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                    if (!Objects.equals(claim.getSubmitBy(), claim.getCreateBy())) {
                        BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
                        bizOrderCreatorVo.setOrderId(claim.getOrderId());
                        bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue());
                        bizOrderCreatorVo.setOrderCode(claim.getOrderCode());
                        bizOrderCreatorVo.setCreateBy(claim.getSubmitBy());
                        bizOrderCreatorVo.setCreateName(claim.getSubmitName());
                        creatorVos.add(bizOrderCreatorVo);
                    }
                    creatorVos.addAll(relatedMap.get(claim.getOrderId()).stream().map(e -> {
                        if (!Objects.equals(e.getClaimantId(), claim.getCreateBy())
                                && !Objects.equals(e.getClaimantId(), claim.getSubmitBy())) {
                            BizOrderCreatorVO creatorVosVo = new BizOrderCreatorVO();
                            creatorVosVo.setOrderId(e.getOrderId());
                            creatorVosVo.setOrderType(BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue());
                            creatorVosVo.setOrderCode(claim.getOrderCode());
                            creatorVosVo.setCreateBy(e.getClaimantId());
                            creatorVosVo.setCreateName(e.getClaimantName());
                            return creatorVosVo;
                        }
                        return null;
                    }).filter(Objects::nonNull).collect(Collectors.toList()));
                }
            }
        });
        return creatorVos;
    }

    /**
     * 收款认领单冻结
     *
     * @param saleOrderId     销售单id
     * @param sourceOrderType 来源单据类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Long saleOrderId, Integer sourceOrderType) {
        log.info("FmsCollectionClaimCancelService::freezeOrderWithBackward... saleOrderId = {}, sourceOrderType = {}", saleOrderId, sourceOrderType);
        // 更新收款认领单冻结中
        baseMapper.updateOrderFreezeStatusBySaleId(saleOrderId, NumberConstants.ONE);
        // 更新收款认领单关联订单冻结中
        fmsCollectionClaimRelateService.getBaseMapper().updateFreezeStatusBySaleId(saleOrderId, NumberConstants.ONE);

        // 外汇到账单冻结
        fmsForeignExchangeToBillCancelService.freezeOrderWithBackward(saleOrderId, sourceOrderType);
    }

    /**
     * 收款认领单解冻
     *
     * @param saleOrderId     销售单id
     * @param sourceOrderType 来源单据类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Long saleOrderId, Integer sourceOrderType) {
        log.info("FmsCollectionClaimCancelService::unFreezeOrderWithBackward... saleOrderId = {}, sourceOrderType = {}", saleOrderId, sourceOrderType);
        // 更新收款认领单关联订单解冻
        fmsCollectionClaimRelateService.getBaseMapper().updateFreezeStatusBySaleId(saleOrderId, NumberConstants.ZERO);
        List<FmsCollectionClaimRelate> relates = fmsCollectionClaimRelateService.getBaseMapper().getRelateOrderBySaleId(saleOrderId);
        if (CollUtil.isNotEmpty(relates)) {
            List<Long> orderIds = relates.stream().map(FmsCollectionClaimRelate::getOrderId).collect(Collectors.toList());
            List<FmsCollectionClaimRelate> allRelateList = fmsCollectionClaimRelateService.list(new LambdaQueryWrapper<FmsCollectionClaimRelate>()
                    .in(FmsCollectionClaimRelate::getOrderId, orderIds));
            Map<Long, List<FmsCollectionClaimRelate>> claimMap = allRelateList.stream().collect(Collectors.groupingBy(FmsCollectionClaimRelate::getOrderId));
            List<Long> updatedOrders = new ArrayList<>();
            claimMap.forEach((k, v) -> {
                // 判断是否解冻,关联订单全部解冻，则主单据解冻
                if (v.stream().allMatch(e -> Boolean.FALSE.equals(e.getOrderFreezeStatus()))) {
                    updatedOrders.add(k);
                }
            });
            if (CollUtil.isNotEmpty(updatedOrders)) {
                update(new LambdaUpdateWrapper<FmsCollectionClaim>()
                        .set(FmsCollectionClaim::getOrderFreezeStatus, NumberConstants.ZERO)
                        .in(FmsCollectionClaim::getOrderId, updatedOrders));
            }
        }

        // 外汇到账单解冻
        fmsForeignExchangeToBillCancelService.unFreezeOrder(saleOrderId, sourceOrderType);
    }

    /**
     * 收款认领单被撤回
     *
     * @param saleOrderId     销售单id
     * @param sourceOrderType 来源单据类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void doCancelOrder(Long saleOrderId, Integer sourceOrderType, BizOrderOperateTypeEnum operateTypeEnum) {
        if (Objects.equals(operateTypeEnum.getValue(), BizOrderOperateTypeEnum.CANCEL.getValue())) {
            List<FmsCollectionClaimRelate> relates = fmsCollectionClaimRelateService.list(new LambdaQueryWrapper<FmsCollectionClaimRelate>()
                    .in(FmsCollectionClaimRelate::getRelatedOrderId, saleOrderId));
            if (CollUtil.isEmpty(relates)) {
                return;
            }
            // 更新收款认领单、外汇到账单
            update(new LambdaUpdateWrapper<FmsCollectionClaim>()
                    .set(FmsCollectionClaim::getIsAbnormal, Boolean.TRUE)
                    .in(FmsCollectionClaim::getOrderType, CollUtil.toList(BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue(),
                            BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue()))
                    .ne(FmsCollectionClaim::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue())
                    .in(FmsCollectionClaim::getOrderId, relates.stream().map(FmsCollectionClaimRelate::getOrderId).toList()));
            // 更新收款单
            update(new LambdaUpdateWrapper<FmsCollectionClaim>()
                    .set(FmsCollectionClaim::getIsAbnormal, Boolean.TRUE)
                    .eq(FmsCollectionClaim::getOrderType, BizSourceBillTypeEnum.RECEIPT.getValue())
                    .eq(FmsCollectionClaim::getIsRedBill, Boolean.FALSE)
                    .apply("ifnull(red_flushed_amount, 0) < arrival_amount")
                    .in(FmsCollectionClaim::getOrderId, relates.stream().map(FmsCollectionClaimRelate::getOrderId).toList()));
        }
        if (Objects.equals(operateTypeEnum.getValue(), BizOrderOperateTypeEnum.REVOKE.getValue())) {
            log.info("FmsCollectionClaimCancelService::updateClaimCancel... saleOrderId = {} sourceOrderType = {} ", saleOrderId, sourceOrderType);
            List<FmsCollectionClaimRelate> relates = fmsCollectionClaimRelateService.getBaseMapper().getRelateOrderBySaleId(saleOrderId);
            if (CollUtil.isEmpty(relates)) {
                return;
            }
            List<Long> orderIds = relates.stream().map(FmsCollectionClaimRelate::getOrderId).collect(Collectors.toList());
            List<FmsCollectionClaim> claims = listByIds(orderIds);
            if (CollUtil.isEmpty(claims)) {
                return;
            }
            claims = claims.stream().filter(e -> !Objects.equals(e.getOrderStatus(), BizOrderStatusEnum.CANCELLED.getValue())).collect(Collectors.toList());
            if (CollUtil.isEmpty(claims)) {
                return;
            }
            if (claims.stream().anyMatch(e -> Objects.equals(e.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()))) {
                throw new ServiceException(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
            }
            List<Long> handlerOrderIds = claims.stream().map(FmsCollectionClaim::getOrderId).toList();
            fmsCollectionClaimRelateService.removeByIds(relates.stream().filter(e ->
                    CollUtil.contains(handlerOrderIds, e.getOrderId())).map(FmsCollectionClaimRelate::getId).toList());
            fmsCollectionClaimService.orderStatusHandle(claims, handlerOrderIds);
        }
    }

    public BaseResult<Object> checkCollection(Long sourceOrderId) {
        long count = baseMapper.queryCollectedCount(sourceOrderId);
        return BaseResult.ofSuccess(count > 0);
    }

    public BaseResult<Object> cancelClaimCheck(Long claimId) {
        FmsCollectionClaim byId = getById(claimId);
        BaseResult<Object> check = baseCheck(byId);
        if (!check.isSuccess()) {
            return check;
        }
        //校验关联订单
        return checkRelate(fmsCollectionClaimRelateService.getAllRelateList(Collections.singletonList(claimId)));
    }

    private BaseResult<Object> baseCheck(FmsCollectionClaim byId) {
        if (Objects.isNull(byId)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(byId.getSubmitBy()) && !Objects.equals(byId.getSubmitBy(), user.getUserId())) {
            Set<Long> users = sysUserQueryService.selectUserLeader(byId.getSubmitBy(), byId.getOrgId());
            if (CollUtil.isNotEmpty(users) && !users.contains(user.getUserId())) {
                return BaseResult.ofFail(OrderCancelErrorCode.NO_OPERATION_PERMISSION_AVAILABLE);
            }
        }
        if (!Objects.equals(BizOrderStatusEnum.COMPLETED.getValue(), byId.getOrderStatus())) {
            return BaseResult.ofFail(FmsErrorCode.ONLY_COMPLETED_DOCUMENTS_CAN_BE_UNCLAIMED);
        }
        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> checkRelate(List<FmsCollectionClaimRelate> allRelateList) {
        if (CollUtil.isNotEmpty(allRelateList)) {
            Set<String> codeSet = new HashSet<>();
            allRelateList.forEach(relate -> {
                // 是否存在售后服务单
                if (getHasAfterSale(Collections.singletonList(relate.getRelatedOrderId()), relate.getSourceOrderType())) {
                    codeSet.add(relate.getSourceOrderCode());
                }
            });
            if (CollUtil.isNotEmpty(codeSet)) {
                return BaseResult.ofFailWithArgs(OrderCancelErrorCode.CANNOT_INITIATE_UNCLAIMING, CollUtil.join(codeSet, StrPool.COMMA));
            }
        }
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancelClaim(Long claimId) {
        FmsCollectionClaim byId = getById(claimId);
        BaseResult<Object> check = baseCheck(byId);
        if (!check.isSuccess()) {
            return check;
        }
        List<FmsCollectionClaimRelate> allRelateList = fmsCollectionClaimRelateService.getAllRelateList(Collections.singletonList(claimId));
        BaseResult<Object> result = checkRelate(allRelateList);
        if (!result.isSuccess()) {
            return result;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        ErpService erpService = (ErpService) erpServiceFactory.getErpService(PvEnum.parseValue(user.getPvId()).name());
        erpService.cancelClaim(byId, allRelateList, user);
        filingMaterialTriggerService.syncDocuments(FilingMaterialTypeEnum.RECEIPT_VOUCHER,
                List.of(claimId), byId.getOrgId());
        return BaseResult.ofSuccess();
    }

    /**
     * 出口订单解除认领后的收款状态回退。
     *
     * <p>订单完成状态仅在解除认领会破坏“已收款”完成条件时回退（组织未勾选“已收款”时不回退）；
     * 收款金额归零时，应收金额为0的订单保持“无需收款”。</p>
     *
     * @param value           收款完成阈值系数
     * @param exportOrderList 出口订单认领关联
     * @param cancelAmountMap 订单id-解除认领金额
     * @param updateSaleStatus 版本开关：SaaS基础版为false不回退订单状态
     */
    public void expHandle(BigDecimal value,
                          List<FmsCollectionClaimRelate> exportOrderList,
                          Map<Long, BigDecimal> cancelAmountMap,
                          boolean updateSaleStatus) {
        List<BizExportOrderBase> exportOrderBases = bizExportOrderBaseService.listByIds(exportOrderList.stream()
                .map(FmsCollectionClaimRelate::getRelatedOrderId).collect(Collectors.toList()));
        List<BizExportOrderBase> updateExp = new ArrayList<>();
        if (CollUtil.isNotEmpty(exportOrderBases)) {
            // 组织级“已收款”完成条件按组织缓存，避免循环内重复读参数
            Map<Long, Boolean> receiptCheckedMap = new HashMap<>();
            exportOrderBases.forEach(e -> {
                BigDecimal cancelAmount = Objects.isNull(cancelAmountMap.get(e.getId())) ? BigDecimal.ZERO : cancelAmountMap.get(e.getId());
                BigDecimal receiptAmount = Objects.isNull(e.getReceiptAmount()) ? BigDecimal.ZERO : e.getReceiptAmount();
                receiptAmount = receiptAmount.subtract(cancelAmount);
                e.setReceiptAmount(receiptAmount);
                boolean rollbackCompleted = updateSaleStatus
                        && receiptCheckedMap.computeIfAbsent(e.getOrgId(),
                                orgId -> saleOrderCompleteConditionService.isCheckedReceipt(orgId));
                if (NumberUtil.isLess(e.getReceiptAmount(), e.getTotalOrderAmount().multiply(value))
                        && NumberUtil.isGreater(e.getReceiptAmount(), BigDecimal.ZERO)) {
                    e.setReceiptStatus(BizReceiptStatusEnum.PART_RECEIPT.getValue());
                    if (rollbackCompleted) {
                        e.setDocumentStatus(e.getDocumentStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())
                                ? BizOrderStatusEnum.EXECUTE.getValue() : e.getDocumentStatus());
                    }
                }
                if (NumberUtil.isLessOrEqual(e.getReceiptAmount(), BigDecimal.ZERO)) {
                    e.setReceiptStatus(getZeroAmountReceiptStatus(e.getTotalOrderAmount()));
                    e.setReceiptAmount(BigDecimal.ZERO);
                    if (rollbackCompleted) {
                        e.setDocumentStatus(e.getDocumentStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())
                                ? BizOrderStatusEnum.EXECUTE.getValue() : e.getDocumentStatus());
                    }
                }
                updateExp.add(e);
            });
        }
        if (CollUtil.isNotEmpty(updateExp)) {
            bizExportOrderBaseService.updateBatchById(updateExp);
        }
    }

    /**
     * 内销订单解除认领后的收款状态回退，规则同出口订单。
     *
     * @param value            收款完成阈值系数
     * @param domesticOrderList 内销订单认领关联
     * @param cancelAmountMap  订单id-解除认领金额
     * @param updateSaleStatus 版本开关：SaaS基础版为false不回退订单状态
     */
    public void domHandle(BigDecimal value, List<FmsCollectionClaimRelate> domesticOrderList, Map<Long, BigDecimal> cancelAmountMap, boolean updateSaleStatus) {
        List<BizDomesticOrderBase> domesticOrderBases = bizDomesticOrderBaseService.listByIds(domesticOrderList.stream()
                .map(FmsCollectionClaimRelate::getRelatedOrderId).toList());
        List<BizDomesticOrderBase> updateDom = new ArrayList<>();
        if (CollUtil.isNotEmpty(domesticOrderBases)) {
            // 组织级“已收款”完成条件按组织缓存，避免循环内重复读参数
            Map<Long, Boolean> receiptCheckedMap = new HashMap<>();
            domesticOrderBases.forEach(e -> {
                BigDecimal cancelAmount = Objects.isNull(cancelAmountMap.get(e.getOrderId())) ? BigDecimal.ZERO : cancelAmountMap.get(e.getOrderId());
                BigDecimal receiptAmount = Objects.isNull(e.getReceiptAmount()) ? BigDecimal.ZERO : e.getReceiptAmount();
                receiptAmount = receiptAmount.subtract(cancelAmount);
                e.setReceiptAmount(receiptAmount);
                boolean rollbackCompleted = updateSaleStatus
                        && receiptCheckedMap.computeIfAbsent(e.getOrgId(),
                                orgId -> saleOrderCompleteConditionService.isCheckedReceipt(orgId));
                if (NumberUtil.isLess(e.getReceiptAmount(), e.getTotalOrderAmount().multiply(value))
                        && NumberUtil.isGreater(e.getReceiptAmount(), BigDecimal.ZERO)) {
                    e.setReceiptStatus(BizReceiptStatusEnum.PART_RECEIPT.getValue());
                    if (rollbackCompleted) {
                        e.setOrderStatus(e.getOrderStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())
                                ? BizOrderStatusEnum.EXECUTE.getValue() : e.getOrderStatus());
                    }
                } else if (NumberUtil.isLessOrEqual(e.getReceiptAmount(), BigDecimal.ZERO)) {
                    e.setReceiptStatus(getZeroAmountReceiptStatus(e.getTotalOrderAmount()));
                    e.setReceiptAmount(BigDecimal.ZERO);
                    if (rollbackCompleted) {
                        e.setOrderStatus(e.getOrderStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())
                                ? BizOrderStatusEnum.EXECUTE.getValue() : e.getOrderStatus());
                    }
                }
                updateDom.add(e);
            });
        }
        if (CollUtil.isNotEmpty(updateDom)) {
            bizDomesticOrderBaseService.updateBatchById(updateDom);
        }
    }

    /**
     * 收款金额归零后的收款状态：应收金额为0的订单保持“无需收款”，否则回到“未收款”。
     *
     * @param totalOrderAmount 订单应收金额
     * @return 收款状态值
     */
    private Integer getZeroAmountReceiptStatus(BigDecimal totalOrderAmount) {
        boolean needNotReceipt = Objects.nonNull(totalOrderAmount)
                && NumberUtil.isLessOrEqual(totalOrderAmount, BigDecimal.ZERO);
        return needNotReceipt ? BizReceiptStatusEnum.NEED_NOT_RECEIPT.getValue() : BizReceiptStatusEnum.UN_RECEIPT.getValue();
    }

    public void ecommerceHandle(Integer sourceOrderType,
                                List<FmsCollectionClaimRelate> ecommerceOrderList,
                                Map<Long, BigDecimal> cancelAmountMap,
                                boolean updateSaleStatus) {
        bizEcommerceOrderReceiptService.cancelReceiptStatus(sourceOrderType, ecommerceOrderList, cancelAmountMap,
                updateSaleStatus);
    }

    /**
     * 查询销售订单是否有售后服务单 (退款申请单、售后服务单、销售退货单、采购|生产退货单)
     *
     * @param sourceOrderIds  单据ID
     * @param sourceOrderType 单据类型
     * @return boolean
     */
    public boolean getHasAfterSale(List<Long> sourceOrderIds, Integer sourceOrderType) {
        // 判断是否存在售后服务单(退款申请单、售后服务单、销售退货单、采购|生产退货单)
        long count = afterSalesOrderService.getAfterSaleOrderCount(sourceOrderIds, sourceOrderType, false);
        return count > 0;
    }

    public boolean checkRevoke(Long saleOrderId) {
        List<FmsCollectionClaimRelate> relates = fmsCollectionClaimRelateService.getBaseMapper().getRelateOrderBySaleId(saleOrderId);
        if (CollUtil.isNotEmpty(relates)) {
            List<Long> orderIds = relates.stream().map(FmsCollectionClaimRelate::getOrderId).collect(Collectors.toList());
            List<FmsCollectionClaim> claims = listByIds(orderIds);
            if (CollUtil.isNotEmpty(claims)) {
                return claims.stream().anyMatch(e -> Objects.equals(e.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()));
            }
        }
        return false;
    }

    /**
     * 源销售单据发起关闭后的收款认领单处理
     *
     * @param saleId 销售订单id
     */
    public List<BizOrderCreatorVO> getOrderCreatorByClose(Long saleId) {
        List<FmsCollectionClaimRelate> relates = fmsCollectionClaimRelateService.getBaseMapper().getRelateOrderBySaleId(saleId);
        if (CollUtil.isEmpty(relates)) {
            return CollUtil.newArrayList();
        }
        List<Long> orderIds = relates.stream().map(FmsCollectionClaimRelate::getOrderId).collect(Collectors.toList());
        List<FmsCollectionClaim> claims = listByIds(orderIds);
        List<FmsCollectionClaim> claimList = claims.stream().filter(v -> !Objects.equals(v.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())).toList();
        if (CollUtil.isEmpty(claimList)) {
            return CollUtil.newArrayList();
        }
        return claimList.stream().map(v -> {
            BizOrderCreatorVO creatorVO = new BizOrderCreatorVO();
            creatorVO.setOrderId(v.getOrderId());
            creatorVO.setOrderType(v.getOrderType());
            creatorVO.setOrderCode(v.getOrderCode());
            creatorVO.setCreateBy(v.getCreateBy());
            creatorVO.setCreateName(v.getCreateName());
            return creatorVO;
        }).toList();
    }

    /**
     * 源销售单据关闭后的收款认领单业务处理
     *
     * @param saleId 销售订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void sourceCloseOrderCancel(Long saleId) {
        List<FmsCollectionClaimRelate> relates = fmsCollectionClaimRelateService.getBaseMapper().getRelateOrderBySaleId(saleId);
        if (CollUtil.isEmpty(relates)) {
            return;
        }
        List<Long> orderIds = relates.stream().map(FmsCollectionClaimRelate::getOrderId).collect(Collectors.toList());
        List<FmsCollectionClaim> claims = listByIds(orderIds);
        claims.forEach(v -> {
            if (!Objects.equals(v.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                v.setOrderStatus(BizOrderStatusEnum.CANCELLED.getValue());
            }
        });
        updateBatchById(claims);
        //收款认领单、 外汇到账单、收款单 关联订单关闭
        fmsCollectionClaimRelateService.update(new LambdaUpdateWrapper<FmsCollectionClaimRelate>()
                .set(FmsCollectionClaimRelate::getIsCancel, BizOrderIsCancelEnum.CLOSE.getValue())
                .eq(FmsCollectionClaimRelate::getRelatedOrderId, saleId));
    }

    /**
     * 校验单据是否已经冻结
     *
     * @param saleId 上游单据id
     */
    public void checkOrderFreeze(Long saleId, BizOrderOperateTypeEnum operateTypeEnum) {
        List<FmsCollectionClaimRelate> relates = fmsCollectionClaimRelateService.getBaseMapper().getRelateOrderBySaleId(saleId);
        if (CollUtil.isEmpty(relates)) {
            return;
        }
        if (CollUtil.isNotEmpty(relates)) {
            List<Long> orderIds = relates.stream().map(FmsCollectionClaimRelate::getOrderId).collect(Collectors.toList());
            List<FmsCollectionClaim> claims = listByIds(orderIds);
            List<FmsCollectionClaim> freezeOrders = claims.stream().filter(FmsCollectionClaim::getOrderFreezeStatus).toList();
            if (CollUtil.isNotEmpty(freezeOrders)) {
                String freezingOrderCodes = CollUtil.join(freezeOrders.stream().map(FmsCollectionClaim::getOrderCode).toList(), StrPool.COMMA);
                throw new ServiceException(OrderCancelErrorCode.ORDER_FREEZING_FORBID_CLOSE,
                        freezingOrderCodes, operateTypeEnum.getOperateType());
            }
        }
    }
}
