package com.huake.erp.fms.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.fms.dao.FmsCollectionMapper;
import com.huake.erp.fms.dao.FmsForeignExchangeToBillMapper;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.entity.FmsForeignExchangeToBill;
import com.huake.erp.fms.entity.FmsForeignExchangeToBillRelate;
import com.huake.erp.fms.service.FmsForeignExchangeToBillRelateService;
import com.huake.erp.fms.vo.resp.FmsForeignExchangeToBillCancelVo;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 外汇到账单作废服务类
 *
 * @author heyangyang
 * @since 2024-11-11
 */
@Service
@Slf4j
public class FmsForeignExchangeToBillCancelService extends ServiceImpl<FmsForeignExchangeToBillMapper, FmsForeignExchangeToBill> {

    @Resource
    private FmsForeignExchangeToBillRelateService fmsForeignExchangeToBillRelateService;
    @Resource
    private FmsCollectionMapper fmsCollectionMapper;

    /**
     * 冻结外汇到账单
     *
     * @param saleId          销售单id
     * @param sourceOrderType 来源订单类型
     */
    public void freezeOrderWithBackward(Long saleId, Integer sourceOrderType) {
        List<FmsForeignExchangeToBillCancelVo> list = fmsCollectionMapper
                .selectCancelCollection(saleId, sourceOrderType, BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue());

        if (CollUtil.isEmpty(list)) {
            return;
        }

        // 获取冻结的订单订单id
        List<Long> orderIdList = list.stream().map(FmsForeignExchangeToBillCancelVo::getOrderId).distinct().toList();
        List<Long> relateOrderIdList = Lists.newArrayList();
        for (FmsForeignExchangeToBillCancelVo vo : list) {
            vo.getRelateList().stream().filter(item -> Objects.equals(saleId, item.getRelatedOrderId()))
                    .map(FmsCollectionClaimRelate::getId).findFirst().ifPresent(relateOrderIdList::add);
        }

        // 更改外汇到账单的冻结状态
        LambdaUpdateWrapper<FmsForeignExchangeToBill> updateWrapper = new LambdaUpdateWrapper<FmsForeignExchangeToBill>()
                .set(FmsForeignExchangeToBill::getOrderFreezeStatus, true)
                .set(FmsForeignExchangeToBill::getUpdateTime, new Date())
                .in(FmsForeignExchangeToBill::getOrderId, orderIdList);
        update(updateWrapper);

        // 更改外汇到账单关联订单的状态
        LambdaUpdateWrapper<FmsForeignExchangeToBillRelate> relateUpdateWrapper = new LambdaUpdateWrapper<FmsForeignExchangeToBillRelate>()
                .set(FmsForeignExchangeToBillRelate::getOrderFreezeStatus, true)
                .in(FmsForeignExchangeToBillRelate::getId, relateOrderIdList);
        fmsForeignExchangeToBillRelateService.update(relateUpdateWrapper);
    }

    /**
     * 解冻外汇到账单
     *
     * @param saleId          销售单id
     * @param sourceOrderType 来源订单类型
     */
    public void unFreezeOrder(Long saleId, Integer sourceOrderType) {
        List<FmsForeignExchangeToBillCancelVo> list = fmsCollectionMapper
                .selectCancelCollection(saleId, sourceOrderType, BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue());

        if (CollUtil.isEmpty(list)) {
            return;
        }

        List<Long> orderIdList = Lists.newArrayList();
        List<Long> relateOrderIdList = Lists.newArrayList();
        for (FmsForeignExchangeToBillCancelVo fmsForeignExchangeToBillCancelVo : list) {
            // 增加关联订单取消作废
            fmsForeignExchangeToBillCancelVo.getRelateList().stream()
                    .filter(item -> Objects.equals(saleId, item.getRelatedOrderId()))
                    .map(FmsCollectionClaimRelate::getId)
                    .findFirst().ifPresent(relateOrderIdList::add);

            if (fmsForeignExchangeToBillCancelVo.getRelateList().stream()
                    .filter(item -> !Objects.equals(saleId, item.getRelatedOrderId()))
                    .noneMatch(FmsCollectionClaimRelate::getOrderFreezeStatus)) {
                orderIdList.add(fmsForeignExchangeToBillCancelVo.getOrderId());
            }
        }

        if (CollUtil.isNotEmpty(orderIdList)) {
            // 更改开票申请单的冻结状态
            LambdaUpdateWrapper<FmsForeignExchangeToBill> updateWrapper = new LambdaUpdateWrapper<FmsForeignExchangeToBill>()
                    .set(FmsForeignExchangeToBill::getOrderFreezeStatus, false)
                    .set(FmsForeignExchangeToBill::getUpdateTime, new Date())
                    .in(FmsForeignExchangeToBill::getOrderId, orderIdList);
            update(updateWrapper);
        }

        // 更改管理按订单的冻结状态
        LambdaUpdateWrapper<FmsForeignExchangeToBillRelate> orderUpdateWrapper = new LambdaUpdateWrapper<FmsForeignExchangeToBillRelate>()
                .set(FmsForeignExchangeToBillRelate::getOrderFreezeStatus, false)
                .in(FmsForeignExchangeToBillRelate::getId, relateOrderIdList);
        fmsForeignExchangeToBillRelateService.update(orderUpdateWrapper);
    }

    /**
     * 作废外汇到账单
     *
     * @param claimId 收款认领单id
     */
    public void doCancelOrder(Long claimId) {
        update(new LambdaUpdateWrapper<FmsForeignExchangeToBill>()
                .eq(FmsForeignExchangeToBill::getSourceBillId, claimId)
                .eq(FmsForeignExchangeToBill::getOrderType, BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue())
                .ne(FmsForeignExchangeToBill::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .set(FmsForeignExchangeToBill::getIsAbnormal, Boolean.FALSE)
                .set(FmsForeignExchangeToBill::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue()));
    }

    /**
     * 作废外汇到账单
     *
     * @param saleId 销售订单id
     */
    public void doCancelOrder(Long saleId, Integer sourceOrderType) {
        List<FmsForeignExchangeToBillCancelVo> list = fmsCollectionMapper
                .selectCancelCollection(saleId, sourceOrderType, BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue());

        if (CollUtil.isEmpty(list)) {
            return;
        }

        List<FmsForeignExchangeToBill> updateBatch = Lists.newArrayList();
        List<Long> relateOrderIdList = Lists.newArrayList();
        for (FmsForeignExchangeToBillCancelVo vo : list) {
            // 增加作废的单子
            vo.getRelateList().stream()
                    .filter(item -> Objects.equals(saleId, item.getRelatedOrderId()))
                    .map(FmsCollectionClaimRelate::getId)
                    .findFirst().ifPresent(relateOrderIdList::add);

            FmsForeignExchangeToBill fmsForeignExchangeToBill = new FmsForeignExchangeToBill();
            fmsForeignExchangeToBill.setOrderId(vo.getOrderId());
            fmsForeignExchangeToBill.setExchangeSettlementAmountSum(null);
            fmsForeignExchangeToBill.setOrderCount(null);
            fmsForeignExchangeToBill.setClaimCount(null);
            if (vo.getRelateList().stream().filter(item -> !Objects.equals(item.getRelatedOrderId(), saleId))
                    .allMatch(r -> Objects.equals(r.getIsCancel(), BizOrderIsCancelEnum.CANCEL.getValue()))) {
                fmsForeignExchangeToBill.setOrderStatus(BizOrderStatusEnum.CANCELLED.getValue());
            }

            fmsForeignExchangeToBill.setOrderFreezeStatus(Boolean.FALSE);

            updateBatch.add(fmsForeignExchangeToBill);
        }

        if (CollUtil.isNotEmpty(updateBatch)) {
            // 更改开票申请单的冻结状态
            updateBatchById(updateBatch);
        }

        if (CollUtil.isNotEmpty(relateOrderIdList)) {
            // 更改销售订单的冻结状态
            LambdaUpdateWrapper<FmsForeignExchangeToBillRelate> orderUpdateWrapper = new LambdaUpdateWrapper<FmsForeignExchangeToBillRelate>()
                    .set(FmsForeignExchangeToBillRelate::getIsCancel, BizOrderIsCancelEnum.CANCEL.getValue())
                    .in(FmsForeignExchangeToBillRelate::getId, relateOrderIdList);
            fmsForeignExchangeToBillRelateService.update(orderUpdateWrapper);
        }
    }

}
