package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsExpenseApplyTravelItemMapper;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelItem;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 差旅费用报销申请单明细表(FmsExpenseApplyTravelItem)表服务实现类
 *
 * @author sunxk
 * @since 2023-06-10
 */
@Service
public class FmsExpenseApplyTravelItemService extends ServiceImpl<FmsExpenseApplyTravelItemMapper, FmsExpenseApplyTravelItem> {

    @Resource
    private FmsExpenseApplyTravelItemMapper fmsExpenseApplyTravelItemMapper;

    /**
     * 通过ID查询单条数据
     *
     * @param itemId 主键
     * @return 实例对象
     */
    public BaseResult<FmsExpenseApplyTravelItem> queryById(Long itemId) {
        return BaseResult.ofSuccess(this.fmsExpenseApplyTravelItemMapper.queryById(itemId));
    }


    /**
     * 新增数据
     *
     * @param fmsExpenseApplyTravelItem 实例对象
     * @return 实例对象
     */
    public FmsExpenseApplyTravelItem insert(FmsExpenseApplyTravelItem fmsExpenseApplyTravelItem) {
        this.fmsExpenseApplyTravelItemMapper.insert(fmsExpenseApplyTravelItem);
        return fmsExpenseApplyTravelItem;
    }


    /**
     * 查询差旅费用报销申请单报销项
     *
     * @param applyId 差旅费用报销申请单id
     * @return #{@link FmsExpenseApplyTravelItem}
     */
    public List<FmsExpenseApplyTravelItem> queryItemsByApplyId(Long applyId) {
        return fmsExpenseApplyTravelItemMapper.queryItemsByApplyId(applyId);
    }

    /**
     * 批量查询差旅报销项，空源单集合不执行查询。
     *
     * @param applyIds 差旅源单ID集合
     * @return 按行程和费用顺序排列的费用
     */
    public List<FmsExpenseApplyTravelItem> queryItemsByApplyIds(List<Long> applyIds) {
        if (CollUtil.isEmpty(applyIds)) {
            return List.of();
        }
        return fmsExpenseApplyTravelItemMapper.queryItemsByApplyIds(applyIds);
    }


    /**
     * 根据行程ID批量查询费用明细
     *
     * @param travelIds 行程ID列表
     * @return 费用明细列表
     */
    public List<FmsExpenseApplyTravelItem> queryItemsByTravelIds(List<Long> travelIds) {
        if (CollUtil.isEmpty(travelIds)) {
            return List.of();
        }
        return fmsExpenseApplyTravelItemMapper.queryItemsByTravelId(travelIds);
    }


    /**
     * 根据行程ID批量删除费用明细
     *
     * @param travelIds 行程ID，逗号分隔
     */
    public void removeItemsByTravelIds(List<Long> travelIds) {
        if (CollUtil.isEmpty(travelIds)) {
            return;
        }
        LambdaQueryWrapper<FmsExpenseApplyTravelItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(FmsExpenseApplyTravelItem::getTravelId, travelIds);
        baseMapper.delete(wrapper);
    }

}
