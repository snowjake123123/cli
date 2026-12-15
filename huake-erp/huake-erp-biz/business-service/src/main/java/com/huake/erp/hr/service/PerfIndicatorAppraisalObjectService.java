package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.PerfIndicatorAppraisalObjectMapper;
import com.huake.erp.hr.entity.PerfIndicatorAppraisalObject;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 绩效指标考核对象关联表 服务实现类
 *
 * @author heyangyang
 * @since 2024-07-23
 */
@Service
public class PerfIndicatorAppraisalObjectService extends ServiceImpl<PerfIndicatorAppraisalObjectMapper, PerfIndicatorAppraisalObject> {

    /**
     * 根据指标id列表获取考核对象列表
     *
     * @param indicatorIdList 指标id列表
     * @return 考核对象列表
     */
    public List<PerfIndicatorAppraisalObject> getByIndicatorIds(List<Long> indicatorIdList) {
        LambdaQueryWrapper<PerfIndicatorAppraisalObject> queryWrapper = new LambdaQueryWrapper<PerfIndicatorAppraisalObject>()
                .in(PerfIndicatorAppraisalObject::getIndicatorId, indicatorIdList);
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
        LambdaQueryWrapper<PerfIndicatorAppraisalObject> queryWrapper = new LambdaQueryWrapper<PerfIndicatorAppraisalObject>()
                .in(PerfIndicatorAppraisalObject::getIndicatorId, indicatorIdList);
        remove(queryWrapper);
    }
}
