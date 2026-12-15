package com.huake.erp.schedule.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.job.entity.XxlJobRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * xxl-job info
 *
 * @author lwk
 * @date 2024/10/10
 */
@Mapper
public interface XxlJobRelationMapper extends BaseMapper<XxlJobRelation> {
    int batchInsert(@Param("xxlJobRelations") List<XxlJobRelation> xxlJobRelations);

    List<XxlJobRelation> getXxlJobRelationByRelationIds(@Param("relationIds") List<Long> relationIds);

    void deleteByIds(@Param("ids") List<Long> ids);
}
