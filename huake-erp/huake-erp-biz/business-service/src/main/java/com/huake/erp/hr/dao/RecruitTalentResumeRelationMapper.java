package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.recruit.RecruitTalentResumeRelation;
import com.huake.erp.hr.vo.req.recruit.RecruitTalentFileRelationReqVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFileRelationPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-25
 */
@Mapper
public interface RecruitTalentResumeRelationMapper extends BaseMapper<RecruitTalentResumeRelation> {

    List<RecruitTalentFileRelationPageVo> listRelationResumeByTalentId(@Param("id") Long id,
                                                                       @Param("reqVo") RecruitTalentFileRelationReqVo reqVo);

}
