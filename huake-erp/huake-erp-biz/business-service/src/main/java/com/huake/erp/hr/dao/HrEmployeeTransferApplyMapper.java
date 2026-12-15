package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrEmployeeTransferApply;
import com.huake.erp.hr.vo.req.HrEmployeeTransferPageReqVo;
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
public interface HrEmployeeTransferApplyMapper extends BaseMapper<HrEmployeeTransferApply> {

    @DataScope(tableAlias = "tea", tableColumn = "create_by")
    Page<HrEmployeeTransferApply> page(Page<HrEmployeeTransferApply> page, @Param("reqVo") HrEmployeeTransferPageReqVo reqVo);

    @DataScope(tableAlias = "tea", tableColumn = "create_by")
    Page<DownListVo> applicantFunnel(Page<DownListVo> page, @Param("reqVo") HrEmployeeTransferPageReqVo reqVo);

    @DataScope(tableAlias = "tea", tableColumn = "create_by")
    Page<DownListVo> employeeFunnel(Page<DownListVo> page, @Param("reqVo") HrEmployeeTransferPageReqVo reqVo);

    @DataScope(tableAlias = "tea", tableColumn = "create_by")
    Page<DownListVo> beforeDeptFunnel(Page<DownListVo> page, @Param("reqVo") HrEmployeeTransferPageReqVo reqVo);

    @DataScope(tableAlias = "tea", tableColumn = "create_by")
    Page<DownListVo> afterDeptFunnel(Page<DownListVo> page, @Param("reqVo") HrEmployeeTransferPageReqVo reqVo);

    @DataScope(tableAlias = "tea", tableColumn = "create_by")
    Page<DownListVo> beforePostFunnel(Page<DownListVo> page, @Param("reqVo") HrEmployeeTransferPageReqVo reqVo);

    @DataScope(tableAlias = "tea", tableColumn = "create_by")
    Page<DownListVo> afterPostFunnel(Page<DownListVo> page, @Param("reqVo") HrEmployeeTransferPageReqVo reqVo);

    @InterceptorIgnore(tenantLine = "true")
    List<HrEmployeeTransferApply> listNeedEffect(@Param("today") Date today);

    @InterceptorIgnore(tenantLine = "true")
    int updateEffectedById(@Param("id") Long id, @Param("flowStatus") Integer flowStatus,
                           @Param("effectStatus") Integer effectStatus);

    @InterceptorIgnore(tenantLine = "true")
    HrEmployeeTransferApply getById(@Param("id") Long id);

    @DataScope(tableAlias = "tea", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
