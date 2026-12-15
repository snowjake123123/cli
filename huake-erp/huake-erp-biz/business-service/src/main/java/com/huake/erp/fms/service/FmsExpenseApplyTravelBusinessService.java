package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsExpenseApplyTravelBusinessMapper;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelBusiness;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 差旅报销行程业务对象表(FmsExpenseApplyTravelBusiness)表服务实现类
 *
 * @author sunxk
 * @since 2026-06-18
 */
@Service
public class FmsExpenseApplyTravelBusinessService extends ServiceImpl<FmsExpenseApplyTravelBusinessMapper, FmsExpenseApplyTravelBusiness> {

    /**
     * 根据行程ID批量查询业务对象
     *
     * @param travelIds 行程ID列表
     * @return 业务对象列表
     */
    public List<FmsExpenseApplyTravelBusiness> queryBusinessesByTravelIds(List<Long> travelIds) {
        if (CollUtil.isEmpty(travelIds)) {
            return List.of();
        }
        return baseMapper.queryBusinessesByTravelIds(travelIds);
    }

    /**
     * 根据行程ID批量删除业务对象
     *
     * @param travelIds 行程ID列表
     */
    public void removeBusinessesByTravelIds(List<Long> travelIds) {
        if (CollUtil.isEmpty(travelIds)) {
            return;
        }
        LambdaQueryWrapper<FmsExpenseApplyTravelBusiness> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(FmsExpenseApplyTravelBusiness::getTravelId, travelIds);
        baseMapper.delete(wrapper);
    }
}
