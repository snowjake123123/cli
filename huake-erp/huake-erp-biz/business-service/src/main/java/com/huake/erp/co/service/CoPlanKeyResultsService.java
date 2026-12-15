package com.huake.erp.co.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoPlanKeyResultsMapper;
import com.huake.erp.co.entity.CoPlanKeyResults;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 计划关键结果表 服务实现类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Service
public class CoPlanKeyResultsService extends ServiceImpl<CoPlanKeyResultsMapper, CoPlanKeyResults> {


    public void deleteByPlanIds(List<Long> allPlanIds) {
        baseMapper.deleteByPlanIds(allPlanIds);
    }

    /**
     * 查询计划的关键结果信息
     *
     * @param planId 计划id
     * @return 关键结果信息
     */
    public List<CoPlanKeyResults> getKeyResultByPlanId(Long planId) {
        return list(new LambdaQueryWrapper<CoPlanKeyResults>().eq(CoPlanKeyResults::getPlanId, planId));
    }

    public Long selectKeyResultCountByPlanId(Long planId) {
        return baseMapper.selectKeyResultCountByPlanId(planId);
    }
}
