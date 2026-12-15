package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrEmployeeLeaveApply;
import com.huake.erp.hr.vo.req.HrEmployeeLeavePageReqVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * @author lwk
 * @since 2026-05-18
 */
@Mapper
public interface HrEmployeeLeaveApplyMapper extends BaseMapper<HrEmployeeLeaveApply> {

    @DataScope(tableAlias = "lea", tableColumn = "create_by")
    Page<HrEmployeeLeaveApply> page(Page<HrEmployeeLeaveApply> page, @Param("reqVo") HrEmployeeLeavePageReqVo reqVo);

    @DataScope(tableAlias = "lea", tableColumn = "create_by")
    Page<DownListVo> applicantFunnel(Page<DownListVo> page, @Param("reqVo") HrEmployeeLeavePageReqVo reqVo);

    @DataScope(tableAlias = "lea", tableColumn = "create_by")
    Page<DownListVo> employeeFunnel(Page<DownListVo> page, @Param("reqVo") HrEmployeeLeavePageReqVo reqVo);

    @DataScope(tableAlias = "lea", tableColumn = "create_by")
    Page<DownListVo> deptFunnel(Page<DownListVo> page, @Param("reqVo") HrEmployeeLeavePageReqVo reqVo);

    @DataScope(tableAlias = "lea", tableColumn = "create_by")
    Page<DownListVo> postFunnel(Page<DownListVo> page, @Param("reqVo") HrEmployeeLeavePageReqVo reqVo);

    @InterceptorIgnore(tenantLine = "true")
    List<HrEmployeeLeaveApply> listNeedEffect(@Param("today") Date today);

    @InterceptorIgnore(tenantLine = "true")
    int updateLeaveStatusById(@Param("id") Long id, @Param("flowStatus") Integer flowStatus,
                              @Param("expectedLeaveStatus") Integer expectedLeaveStatus,
                              @Param("leaveStatus") Integer leaveStatus);

    @InterceptorIgnore(tenantLine = "true")
    HrEmployeeLeaveApply getById(@Param("id") Long id);

    @DataScope(tableAlias = "lea", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
