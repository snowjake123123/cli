package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsExpenseApplyItemMapper;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 费用报销申请单明细表(FmsExpenseApplyItem)表服务实现类
 *
 * @author sunxk
 * @since 2023-06-10
 */
@Service
public class FmsExpenseApplyItemService extends ServiceImpl<FmsExpenseApplyItemMapper, FmsExpenseApplyItem> {

    @Resource
    private FmsExpenseApplyItemMapper expenseApplyItemMapper;


    /**
     * 通过费用报销申请单id查询费用报销明细
     *
     * @param applyId 主键
     * @return 实例对象
     */
    public List<FmsExpenseApplyItem> queryItemsByApplyId(Long applyId) {
        LambdaQueryWrapper<FmsExpenseApplyItem> query = new LambdaQueryWrapper<>();
        query.eq(FmsExpenseApplyItem::getApplyId, applyId);
        return expenseApplyItemMapper.selectList(query);
    }

    /**
     * 通过费用报销申请单id查询费用报销明细
     *
     * @param applyIds 申请单id集合
     * @return 实例对象
     */
    public List<FmsExpenseApplyItem> queryItemsByApplyIds(List<Long> applyIds) {
        LambdaQueryWrapper<FmsExpenseApplyItem> query = new LambdaQueryWrapper<>();
        query.in(FmsExpenseApplyItem::getApplyId, applyIds);
        return expenseApplyItemMapper.selectList(query);
    }

    public void updateIsCancel(List<Long> itemIds, Integer isCancel, Date now) {
        update(new LambdaUpdateWrapper<FmsExpenseApplyItem>()
                .set(FmsExpenseApplyItem::getIsCancel, isCancel)
                .set(FmsExpenseApplyItem::getCancelTime, now)
                .in(FmsExpenseApplyItem::getItemId, itemIds));
    }

    public List<FmsExpenseApplyItem> selectItemsByApplyIdsNoTenant() {
        return expenseApplyItemMapper.selectItemsByApplyIdsNoTenant();
    }

    public void updateBatchNoTenant(List<FmsExpenseApplyItem> items) {
        expenseApplyItemMapper.updateBatchNoTenant(items);
    }
}

