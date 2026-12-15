package com.huake.erp.schedule.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.job.entity.XxlJobRelation;
import com.huake.erp.schedule.dao.XxlJobRelationMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * xxl-job任务信息
 *
 * @author lwk
 * @date 2024/10/10
 */
@Slf4j
@Service
public class XxlJobRelationService extends ServiceImpl<XxlJobRelationMapper, XxlJobRelation> {

    public List<XxlJobRelation> getXxlJobRelationByRelationIds(List<Long> relationIds) {
        return baseMapper.getXxlJobRelationByRelationIds(relationIds);
    }

    public void deleteByIds(List<Long> ids) {
        baseMapper.deleteByIds(ids);
    }
}
