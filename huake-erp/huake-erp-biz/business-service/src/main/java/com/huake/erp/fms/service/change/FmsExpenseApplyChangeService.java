package com.huake.erp.fms.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsExpenseApplyMapper;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.fms.service.FmsExpenseApplyItemService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 变更服务类
 *
 * @author heyangyang
 * @since 2026-03-17
 */

@Service
@Slf4j
public class FmsExpenseApplyChangeService extends ServiceImpl<FmsExpenseApplyMapper, FmsExpenseApply> {


    @Resource
    private FmsExpenseApplyItemService expenseApplyItemService;
    @Resource
    private FmsPaymentBillChangeService paymentBillChangeService;
    @Resource
    private FmsInputInvoiceChangeService fmsInputInvoiceChangeService;

    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Set<Long> parentOrderIds) {
        log.info("FmsExpenseApplyCancelService::freezeOrderWithBackward: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        Set<Long> expenseApplyIds = getExpenseApplyIds(parentOrderIds);
        List<FmsExpenseApply> expenseApplies = getExpenseApplyList(expenseApplyIds);
        if (CollUtil.isEmpty(expenseApplies)) {
            return;
        }
        // 费用报销单冻结
        update(new LambdaUpdateWrapper<FmsExpenseApply>()
                .set(FmsExpenseApply::getOrderFreezeStatus, Boolean.TRUE)
                .in(FmsExpenseApply::getApplyId, expenseApplyIds));
        // 关联的付款单解除冻结
        paymentBillChangeService.freezeOrderForPurchaseOrderChange(expenseApplyIds);
        fmsInputInvoiceChangeService.freezeOrderForPurchaseOrderChange(expenseApplyIds);
    }

    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Set<Long> parentOrderIds) {
        log.info("FmsExpenseApplyCancelService::unFreezeOrderWithBackward: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<FmsExpenseApplyItem> expenseApplyItems = getExpenseApplyItems(parentOrderIds);
        if (CollUtil.isEmpty(expenseApplyItems)) {
            return;
        }
        Set<Long> unFreezeExpenseApplyBillIds = doUnFreezeOrder(expenseApplyItems);
        // 关联的付款单解除冻结
        paymentBillChangeService.unFreezeOrder(unFreezeExpenseApplyBillIds);
        fmsInputInvoiceChangeService.unFreezeOrderForPurchaseOrderChange(unFreezeExpenseApplyBillIds);
    }


    /**
     * 解冻费用报销单及付款单
     *
     * @param expenseApplyItems 费用报销单报销明细集合
     */
    public Set<Long> doUnFreezeOrder(List<FmsExpenseApplyItem> expenseApplyItems) {
        Set<Long> itmIds = expenseApplyItems.stream().map(FmsExpenseApplyItem::getItemId).collect(Collectors.toSet());
        // 费用报销单的明细解冻
        expenseApplyItemService.update(new LambdaUpdateWrapper<FmsExpenseApplyItem>()
                .set(FmsExpenseApplyItem::getOrderFreezeStatus, Boolean.FALSE)
                .in(FmsExpenseApplyItem::getItemId, itmIds));
        Set<Long> expenseApplyIds = expenseApplyItems.stream().map(FmsExpenseApplyItem::getApplyId).collect(Collectors.toSet());
        // 查询冻结中的关联订单
        List<FmsExpenseApplyItem> freezeApplyItems = expenseApplyItemService.list(new LambdaQueryWrapper<FmsExpenseApplyItem>()
                .in(FmsExpenseApplyItem::getApplyId, expenseApplyIds)
                .eq(FmsExpenseApplyItem::getOrderFreezeStatus, Boolean.TRUE));
        // 将冻结中的关联订单从总的集合中移除
        if (CollUtil.isNotEmpty(freezeApplyItems)) {
            for (FmsExpenseApplyItem freezeApplyItem : freezeApplyItems) {
                expenseApplyIds.remove(freezeApplyItem.getApplyId());
            }
        }
        // 如果没有需要解冻的订单，则直接返回
        if (CollUtil.isEmpty(expenseApplyIds)) {
            return Collections.emptySet();
        }
        // 费用报销单解除冻结
        update(new LambdaUpdateWrapper<FmsExpenseApply>()
                .set(FmsExpenseApply::getOrderFreezeStatus, Boolean.FALSE)
                .in(FmsExpenseApply::getApplyId, expenseApplyIds));
        return expenseApplyIds;
    }

    /**
     * 获取费用报销单
     *
     * @param expenseApplyIds 费用报销单id集合
     * @return {@link List }<{@link FmsExpenseApply }>
     */
    public List<FmsExpenseApply> getExpenseApplyList(Set<Long> expenseApplyIds) {
        if (CollUtil.isEmpty(expenseApplyIds)) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<FmsExpenseApply>().in(FmsExpenseApply::getApplyId, expenseApplyIds));
    }

    public Set<Long> getExpenseApplyIds(Set<Long> parentOrderIds) {
        List<FmsExpenseApplyItem> relationExpenseApplyItems = getExpenseApplyItems(parentOrderIds);
        if (CollUtil.isEmpty(relationExpenseApplyItems)) {
            return Collections.emptySet();
        }
        return relationExpenseApplyItems.stream().map(FmsExpenseApplyItem::getApplyId).collect(Collectors.toSet());
    }

    public List<FmsExpenseApplyItem> getExpenseApplyItems(Set<Long> parentOrderIds) {
        return expenseApplyItemService.list(new LambdaQueryWrapper<FmsExpenseApplyItem>()
                .in(FmsExpenseApplyItem::getSourceBillId, parentOrderIds));
    }

}
