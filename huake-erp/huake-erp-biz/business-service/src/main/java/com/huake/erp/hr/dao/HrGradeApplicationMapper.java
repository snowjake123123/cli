package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrGradeApplication;
import com.huake.erp.hr.vo.req.HrGradeApplicationReqVo;
import com.huake.erp.hr.vo.resp.HrGradeApplicationDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeApplicationRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 职级申请 Mapper
 *
 * @author lwk
 * @since 2026-07-02
 */
@Mapper
public interface HrGradeApplicationMapper extends BaseMapper<HrGradeApplication> {

    @AccessControl()
    Page<HrGradeApplicationRespVo> getPage(Page<HrGradeApplicationRespVo> page, @Param("reqVo") HrGradeApplicationReqVo reqVo);

    /**
     * 查询申请详情（关联员工、部门、岗位、职级信息）
     */
    HrGradeApplicationDetailRespVo getDetail(@Param("id") Long id, @Param("orgId") Long orgId);

    @AccessControl()
    Page<DownListVo> funnelCreateBy(Page<DownListVo> page, @Param("reqVo") HrGradeApplicationReqVo reqVo);

    @AccessControl()
    Page<DownListVo> funnelDept(Page<DownListVo> page, @Param("reqVo") HrGradeApplicationReqVo reqVo);

    /**
     * 查询是否存在权限
     *
     * @param permissionVo 查询参数
     * @return 是否存在数据权限
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
