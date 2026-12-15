package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrEmployeeRegularApplyBase;
import com.huake.erp.hr.vo.req.HrEmployeeRegularApplyPageReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeRegularApplyPageRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-05-19
 */
@Mapper
public interface HrEmployeeRegularApplyMapper extends BaseMapper<HrEmployeeRegularApplyBase> {
    @DataScope(tableAlias = "herab", tableColumn = "create_by")
    Page<HrEmployeeRegularApplyPageRespVo> getEmployeeRegularApplyPageList(@Param("page") Page<HrEmployeeRegularApplyPageRespVo> page,
                                                                           @Param("reqVo") HrEmployeeRegularApplyPageReqVo reqVo);

    @DataScope(tableAlias = "herab", tableColumn = "create_by")
    Page<DownListVo> getCreatorFunnel(@Param("page") Page<DownListVo> page,
                                      @Param("reqVo") HrEmployeeRegularApplyPageReqVo reqVo);

    @DataScope(tableAlias = "herab", tableColumn = "create_by")
    Page<DownListVo> getEmployeeFunnel(@Param("page") Page<DownListVo> page,
                                       @Param("reqVo") HrEmployeeRegularApplyPageReqVo reqVo);

    @DataScope(tableAlias = "herab", tableColumn = "create_by")
    Page<DownListVo> getDeptFunnel(@Param("page") Page<DownListVo> page,
                                   @Param("reqVo") HrEmployeeRegularApplyPageReqVo reqVo);

    @DataScope(tableAlias = "herab", tableColumn = "create_by")
    Page<DownListVo> getPostFunnel(@Param("page") Page<DownListVo> page,
                                   @Param("reqVo") HrEmployeeRegularApplyPageReqVo reqVo);

    @InterceptorIgnore(tenantLine = "true")
    List<HrEmployeeRegularApplyBase> listNeedEffect(@Param("today") Date now);

    @InterceptorIgnore(tenantLine = "true")
    void updateRegularApplyBatch(@Param("list") List<HrEmployeeRegularApplyBase> list);

    @DataScope(tableAlias = "herab", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
