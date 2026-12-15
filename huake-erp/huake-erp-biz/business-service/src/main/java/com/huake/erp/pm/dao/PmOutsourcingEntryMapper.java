package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import com.huake.erp.pm.vo.req.PmOutsourcingEntryReqVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingEntryPageRespVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.vo.req.WmsOrderProductSelVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 委外入库单基础信息表(PmOutsourcingEntry)表数据库访问层
 *
 * @author kimi
 * @since 2025-08-01
 */
@Mapper
public interface PmOutsourcingEntryMapper extends BaseMapper<PmOutsourcingEntry> {


    /**
     * 查询指定行数据
     *
     * @return 对象列表
     */
    @AccessControl
    Page<PmOutsourcingEntryPageRespVo> getOutsourcingEntryByList(@Param("req") PmOutsourcingEntryReqVo entryReqVo,
                                                                 Page<PmOutsourcingEntryPageRespVo> page);

    Page<PmOutsourcingEntryProduct> selectPd(@Param("reqVo") WmsOrderProductSelVo selVo, Page<PmOutsourcingEntryProduct> page);

    @AccessControl
    List<SysUserListVo> getPrepared(@Param("req") PmOutsourcingEntryReqVo wmsProductionEntry);

    @AccessControl
    List<SysUserListVo> getSourceCreate(@Param("req") PmOutsourcingEntryReqVo wmsProductionEntry);

    @AccessControl
    List<SysUserListVo> cooper(@Param("req") PmOutsourcingEntryReqVo wmsProductionEntry);

    @AccessControl
    List<SysUserListVo> creator(@Param("req") PmOutsourcingEntryReqVo wmsProductionEntry);

    boolean isPanoramaPermission(@Param("req") BizOrderPermissionVo permissionVo);
}

