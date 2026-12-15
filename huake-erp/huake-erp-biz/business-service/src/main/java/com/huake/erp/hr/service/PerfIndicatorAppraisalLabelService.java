package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.hr.dao.PerfIndicatorAppraisalLabelMapper;
import com.huake.erp.hr.entity.PerfIndicatorAppraisalLabel;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 绩效指标考核标准信息表 服务实现类
 *
 * @author heyangyang
 * @since 2024-07-25
 */
@Service
public class PerfIndicatorAppraisalLabelService extends ServiceImpl<PerfIndicatorAppraisalLabelMapper, PerfIndicatorAppraisalLabel> {

    /**
     * 根据指标id查询考核标准
     *
     * @param indicatorIdList 指标id列表
     * @return 考核标准列表
     */
    public List<PerfIndicatorAppraisalLabel> selectByIndicatorId(List<Long> indicatorIdList) {
        if (CollUtil.isEmpty(indicatorIdList)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<PerfIndicatorAppraisalLabel> queryWrapper = new LambdaQueryWrapper<PerfIndicatorAppraisalLabel>()
                .in(PerfIndicatorAppraisalLabel::getIndicatorId, indicatorIdList);
        return list(queryWrapper);
    }

    /**
     * 根据指标id删除考核对象
     *
     * @param indicatorIdList 指标id集合
     */
    public void removeByIndicatorIds(List<Long> indicatorIdList) {
        if (CollUtil.isEmpty(indicatorIdList)) {
            return;
        }
        LambdaQueryWrapper<PerfIndicatorAppraisalLabel> queryWrapper = new LambdaQueryWrapper<PerfIndicatorAppraisalLabel>()
                .in(PerfIndicatorAppraisalLabel::getIndicatorId, indicatorIdList);
        remove(queryWrapper);
    }
}
