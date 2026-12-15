package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.recruit.RecruitTalentLabelRelation;
import com.huake.erp.hr.vo.resp.recruit.RecruitLabelRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-25
 */
@Mapper
public interface RecruitTalentLabelRelationMapper extends BaseMapper<RecruitTalentLabelRelation> {
    List<RecruitLabelRespVo> getLabelByTalentIds(@Param("talentIds") List<Long> talentIds);

    List<RecruitLabelRespVo> getLabelByTalentId(@Param("id") Long id);
}
