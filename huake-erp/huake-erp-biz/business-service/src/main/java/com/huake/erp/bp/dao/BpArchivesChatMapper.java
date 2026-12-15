package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpCategory;
import com.huake.erp.bp.vo.req.BpArchivesChatPageReqVo;
import com.huake.erp.bp.vo.resp.BpArchivesChatPageVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @author jiangzc
 * @since 2025-12-03
 */
@Mapper
public interface BpArchivesChatMapper {

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<BpArchivesChatPageVo> supplierPage(@Param("page") Page<BpArchivesChatPageVo> page,
                                            @Param("reqVo") BpArchivesChatPageReqVo reqVo);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<SysUser> supplierChangeUserFunnel(@Param("page") Page<SysUser> page,
                                           @Param("reqVo") BpArchivesChatPageReqVo reqVo);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<BpCategory> supplierCategoryFunnel(@Param("page") Page<BpCategory> page,
                                            @Param("reqVo") BpArchivesChatPageReqVo reqVo);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<BpArchivesChatPageVo> carrierPage(@Param("page") Page<BpArchivesChatPageVo> page,
                                           @Param("reqVo") BpArchivesChatPageReqVo reqVo);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<SysUser> carrierChangeUserFunnel(@Param("page") Page<SysUser> page,
                                          @Param("reqVo") BpArchivesChatPageReqVo reqVo);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<BpCategory> carrierCategoryFunnel(@Param("page") Page<BpCategory> page,
                                           @Param("reqVo") BpArchivesChatPageReqVo reqVo);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<BpArchivesChatPageVo> dealingsPage(@Param("page") Page<BpArchivesChatPageVo> page,
                                            @Param("reqVo") BpArchivesChatPageReqVo reqVo);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<SysUser> dealingsChangeUserFunnel(@Param("page") Page<SysUser> page,
                                           @Param("reqVo") BpArchivesChatPageReqVo reqVo);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<BpCategory> dealingsCategoryFunnel(@Param("page") Page<BpCategory> page,
                                            @Param("reqVo") BpArchivesChatPageReqVo reqVo);
}
