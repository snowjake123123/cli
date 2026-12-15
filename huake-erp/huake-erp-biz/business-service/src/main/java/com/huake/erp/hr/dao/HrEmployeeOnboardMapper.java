package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrEmployeeOnboardBase;
import com.huake.erp.hr.vo.req.HrEmployeeOnboardPageReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeOnboardPageRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @author jiangzc
 * @since 2026-05-18
 */
@Mapper
public interface HrEmployeeOnboardMapper extends BaseMapper<HrEmployeeOnboardBase> {


    @DataScope(tableAlias = "heob", tableColumn = "create_by")
    Page<HrEmployeeOnboardPageRespVo> getEmployeeOnboardPage(@Param("page") Page<HrEmployeeOnboardPageRespVo> page,
                                                             @Param("reqVo") HrEmployeeOnboardPageReqVo reqVo);

    @DataScope(tableAlias = "heob", tableColumn = "create_by")
    Page<DownListVo> getCreatorFunnel(@Param("page") Page<DownListVo> page,
                                      @Param("reqVo") HrEmployeeOnboardPageReqVo reqVo);

    @DataScope(tableAlias = "heob", tableColumn = "create_by")
    Page<DownListVo> getDeptFunnel(@Param("page") Page<DownListVo> page,
                                   @Param("reqVo") HrEmployeeOnboardPageReqVo reqVo);

    @DataScope(tableAlias = "heob", tableColumn = "create_by")
    Page<DownListVo> getPostFunnel(@Param("page") Page<DownListVo> page,
                                   @Param("reqVo") HrEmployeeOnboardPageReqVo reqVo);

    @DataScope(tableAlias = "heob", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
