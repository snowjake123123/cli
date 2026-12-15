package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.interview.RecruitInterviewManagement;
import com.huake.erp.hr.vo.req.interview.RecruitInterviewMgtReqVo;
import com.huake.erp.hr.vo.req.recruit.RecruitTalentFileRelationReqVo;
import com.huake.erp.hr.vo.resp.interview.RecruitInterviewMgtPageVo;
import com.huake.erp.hr.vo.resp.interview.RecruitInterviewRecordRespVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFileRelationInterviewPageVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-03
 */
@Mapper
public interface RecruitInterviewMgtMapper extends BaseMapper<RecruitInterviewManagement> {

    /**
     * 分页列表
     *
     * @param page 分页模型
     * @param reqVo 查询参数
     * @return 列表数据
     */
    @DataScope(tableAlias = {"rim", "rim"}, tableColumn = {"interviewer_id", "create_by"})
    Page<RecruitInterviewMgtPageVo> findList(Page<RecruitInterviewMgtPageVo> page,
                                             @Param("reqVo") RecruitInterviewMgtReqVo reqVo);

    List<RecruitInterviewRecordRespVo> listByResumeId(@Param("id") Long id, @Param("resumeId") Long resumeId);

    @DataScope(tableAlias = {"rim", "rim"}, tableColumn = {"interviewer_id", "create_by"})
    List<String> postFunnel(@Param("reqVo") RecruitInterviewMgtReqVo reqVo);

    @DataScope(tableAlias = {"rim", "rim"}, tableColumn = {"interviewer_id", "create_by"})
    List<RecruitInterviewRecordRespVo> listInterviewRecordByResumeId(@Param("id") Long id, @Param("paramVo") PermissionParamVo permissionParamVo);

    long countByResumeIds(@Param("ids") List<Long> ids);

    List<RecruitTalentFileRelationInterviewPageVo> listInterviewRecordByResumeIds(@Param("resumeIds") List<Long> resumeIds,
                                                                                  @Param("reqVo") RecruitTalentFileRelationReqVo reqVo);

    @DataScope(tableAlias = {"rim", "rim"}, tableColumn = {"interviewer_id", "create_by"})
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
