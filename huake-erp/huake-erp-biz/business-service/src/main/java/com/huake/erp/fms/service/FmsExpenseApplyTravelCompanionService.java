package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsExpenseApplyTravelCompanionMapper;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelCompanion;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 差旅报销行程同行人员表(FmsExpenseApplyTravelCompanion)表服务实现类
 *
 * @author sunxk
 * @since 2026-06-01
 */
@Service
public class FmsExpenseApplyTravelCompanionService extends ServiceImpl<FmsExpenseApplyTravelCompanionMapper, FmsExpenseApplyTravelCompanion> {

    @Resource
    private FmsExpenseApplyTravelCompanionMapper companionMapper;

    /**
     * 根据行程ID批量查询同行人员
     *
     * @param travelIds 行程ID列表
     * @return 同行人员列表
     */
    public List<FmsExpenseApplyTravelCompanion> queryCompanionsByTravelIds(List<Long> travelIds) {
        if (CollUtil.isEmpty(travelIds)) {
            return List.of();
        }
        return companionMapper.queryCompanionsByTravelIds(travelIds);
    }

    /**
     * 根据行程ID批量删除同行人员
     *
     * @param travelIds 行程ID列表
     */
    public void removeCompanionsByTravelIds(List<Long> travelIds) {
        if (CollUtil.isEmpty(travelIds)) {
            return;
        }
        LambdaQueryWrapper<FmsExpenseApplyTravelCompanion> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(FmsExpenseApplyTravelCompanion::getTravelId, travelIds);
        baseMapper.delete(wrapper);
    }
}
