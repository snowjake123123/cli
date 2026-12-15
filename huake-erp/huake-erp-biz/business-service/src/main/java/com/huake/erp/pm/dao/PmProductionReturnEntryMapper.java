package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.pm.entity.PmProductionReturnEntry;
import com.huake.erp.pm.vo.req.PmProductionReturnEntryReqVo;
import com.huake.erp.pm.vo.resp.PmProductionReturnEntryVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.vo.resp.SysUserListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 生产退料入库单表(PmProductionReturnEntry)Mapper
 *
 * @author xiaokang
 * @since 2025-07-18 16:30:34
 */
@Mapper
public interface PmProductionReturnEntryMapper extends BaseMapper<PmProductionReturnEntry> {

    /**
     * 查询源制单人列表
     *
     * @param reqVo 查询条件
     */
    @AccessControl
    List<SysUserListVo> getSourceCreator(@Param("condition") PmProductionReturnEntryReqVo reqVo);

    /**
     * 查询制单人列表
     *
     * @param reqVo 查询条件
     */
    @AccessControl
    List<SysUserListVo> getPrepared(@Param("condition") PmProductionReturnEntryReqVo reqVo);

    /**
     * 查询协作人列表
     *
     * @param reqVo 查询条件
     */
    @AccessControl
    List<SysUserListVo> getCooperation(@Param("condition") PmProductionReturnEntryReqVo reqVo);

    /**
     * 查询退料部门列表
     *
     * @param reqVo 查询条件
     */
    @AccessControl
    List<DownListVo> getDept(@Param("condition") PmProductionReturnEntryReqVo reqVo);

    /**
     * 分页查询
     *
     * @param reqVo 查询条件
     */
    @AccessControl
    Page<PmProductionReturnEntryVo> getPage(Page<PmProductionReturnEntryVo> reqPage, @Param("condition") PmProductionReturnEntryReqVo reqVo);

    /**
     * 查询详情
     *
     * @param entryId 查询条件
     */
    PmProductionReturnEntryVo queryByEntryId(@Param("entryId") Long entryId, @Param("orgId") Long orgId);


    /**
     * 查询退料人列表
     *
     * @param reqVo 查询条件
     */
    @AccessControl
    List<SysUserListVo> getReturner(@Param("condition") PmProductionReturnEntryReqVo reqVo);

    /**
     * 查询创建人列表
     *
     * @param reqVo 查询条件
     */
    @AccessControl
    List<SysUserListVo> getCreator(@Param("condition") PmProductionReturnEntryReqVo reqVo);

    /**
     * 判断是否有全景权限
     *
     * @param permissionVo 权限信息
     */
    boolean isPanoramaPermission(@Param("condition") BizOrderPermissionVo permissionVo);
}

