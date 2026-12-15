package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.recruit.RecruitResumeManage;
import com.huake.erp.hr.vo.req.recruit.RecruitTalentFileRelationReqVo;
import com.huake.erp.hr.vo.req.recruit.ResumeManageReqVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFileRelationPageVo;
import com.huake.erp.hr.vo.resp.recruit.ResumeManagePageVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-06
 */
@Mapper
public interface RecruitResumeManageMapper extends BaseMapper<RecruitResumeManage> {

    @DataScope(tableAlias = {"rrm"}, tableColumn = {"create_by"})
    Page<ResumeManagePageVo> findList(Page<ResumeManagePageVo> page, @Param("reqVo") ResumeManageReqVo reqVo);

    @DataScope(tableAlias = {"rrm"}, tableColumn = {"create_by"})
    List<String> listCategory(@Param("orgId") Long orgId, @Param("paramVo") PermissionParamVo paramVo);

    @DataScope(tableAlias = {"rrm"}, tableColumn = {"create_by"})
    List<String> postFunnel(@Param("reqVo") ResumeManageReqVo reqVo);

    @DataScope(tableAlias = {"rrm"}, tableColumn = {"create_by"})
    List<String> seekStatusFunnel(@Param("orgId") Long orgId, @Param("paramVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = {"rrm"}, tableColumn = {"create_by"})
    List<String> genderFunnel(@Param("orgId") Long orgId, @Param("paramVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = {"rrm"}, tableColumn = {"create_by"})
    List<String> educationFunnel(@Param("orgId") Long orgId, @Param("paramVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = {"rrm"}, tableColumn = {"create_by"})
    Page<RecruitTalentFileRelationPageVo> findListByTalent(Page<RecruitTalentFileRelationPageVo> page, @Param("reqVo") RecruitTalentFileRelationReqVo reqVo);

    @DataScope(tableAlias = {"rrm"}, tableColumn = {"create_by"})
    Page<ResumeManagePageVo> listResumeByStatus(Page<ResumeManagePageVo> page, @Param("reqVo") ResumeManageReqVo reqVo);

    @DataScope(tableAlias = {"rrm"}, tableColumn = {"create_by"})
    List<DownListVo> resumePostFunnel(@Param("orgId") Long orgId, @Param("paramVo") PermissionParamVo paramVo);

    @DataScope(tableAlias = {"rrm"}, tableColumn = {"create_by"})
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
