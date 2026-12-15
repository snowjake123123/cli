package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import com.huake.erp.pm.vo.req.PmProductionEntryReqVo;
import com.huake.erp.pm.vo.resp.PmProductionEntryPageRespVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.vo.req.WmsOrderProductSelVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 生产入库单基础信息表(PmProductionEntry)表数据库访问层
 *
 * @author kimi
 * @since 2025-07-10
 */
@Mapper
public interface PmProductionEntryMapper extends BaseMapper<PmProductionEntry> {

    /**
     * 查询指定行数据
     *
     * @param wmsProductionEntry 查询条件
     * @return 对象列表
     */
    @AccessControl
    Page<PmProductionEntryPageRespVo> getWmsProductionEntryList(@Param("req") PmProductionEntryReqVo wmsProductionEntry,
                                                                Page<PmProductionEntryPageRespVo> page);

    Page<PmProductionEntryProduct> selectPd(@Param("reqVo") WmsOrderProductSelVo selVo, Page<PmProductionEntryProduct> page);

    @AccessControl
    List<SysUserListVo> getPrepared(@Param("req") PmProductionEntryReqVo wmsProductionEntry);

    @AccessControl
    List<SysUserListVo> getSourceCreate(@Param("req") PmProductionEntryReqVo wmsProductionEntry);

    @AccessControl
    List<SysUserListVo> cooper(@Param("req") PmProductionEntryReqVo wmsProductionEntry);

    @AccessControl
    List<SysUserListVo> creator(@Param("req") PmProductionEntryReqVo wmsProductionEntry);

    boolean isPanoramaPermission(@Param("req") BizOrderPermissionVo permissionVo);
}

