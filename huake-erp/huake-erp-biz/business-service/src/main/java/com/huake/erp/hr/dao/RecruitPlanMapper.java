package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.recruit.RecruitPlanBase;
import com.huake.erp.hr.vo.req.recruit.RecruitPlanReqVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitPlanPageVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-26
 */
@Mapper
public interface RecruitPlanMapper extends BaseMapper<RecruitPlanBase> {

    /**
     * 分页列表
     *
     * @param page 分页模型
     * @param reqVo 请求参数
     * @return 分页列表
     */
    @DataScope(tableAlias = {"rpb", "rpb", "rpb", "rpi"}, tableColumn = {"applicant_id", "principal_id", "create_by", "user_id"})
    Page<RecruitPlanPageVo> findList(Page<RecruitPlanPageVo> page, @Param("reqVo") RecruitPlanReqVo reqVo);

    @DataScope(tableAlias = {"rpb", "rpb", "rpb", "rpi"}, tableColumn = {"applicant_id", "principal_id", "create_by", "user_id"})
    List<String> postFunnel(@Param("reqVo") PermissionParamVo paramVo);

    @DataScope(tableAlias = {"rpb", "rpb", "rpb", "rpi"}, tableColumn = {"applicant_id", "principal_id", "create_by", "user_id"})
    List<String> deptFunnel(@Param("reqVo") PermissionParamVo paramVo);

    @InterceptorIgnore(tenantLine = "true")
    List<RecruitPlanBase> listBySoonOverdue();

    @DataScope(tableAlias = {"rpb", "rpb", "rpb", "rpi"}, tableColumn = {"applicant_id", "principal_id", "create_by", "user_id"})
    List<SysUser> applicantNameFunnel(@Param("reqVo") PermissionParamVo paramVo);

    @DataScope(tableAlias = {"rpb", "rpb", "rpb", "rpi"}, tableColumn = {"applicant_id", "principal_id", "create_by", "user_id"})
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
