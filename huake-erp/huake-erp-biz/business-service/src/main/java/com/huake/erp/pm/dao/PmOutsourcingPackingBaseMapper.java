package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingPageReqVo;
import com.huake.erp.pm.vo.resp.PmOutsourcePackingPageVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-08-21
 */
@Mapper
public interface PmOutsourcingPackingBaseMapper extends BaseMapper<PmOutsourcingPackingBase> {
    /**
     * 获取分页列表
     * @param page
     * @param reqVo
     * @return
     */
    @AccessControl
    Page<PmOutsourcePackingPageVo> getPage(@Param("page") Page<PmOutsourcePackingPageVo> page,
                                           @Param("reqVo") PmOutsourcingPackingPageReqVo reqVo);
    @AccessControl
    List<SysUser> funnelPrepared(@Param("reqVo") PmOutsourcingPackingPageReqVo reqVo);
    @AccessControl
    List<SysUser> funnelCoordinator(@Param("reqVo") PmOutsourcingPackingPageReqVo reqVo);
    @AccessControl
    List<SysUser> funnelSourcePrepared(@Param("reqVo") PmOutsourcingPackingPageReqVo reqVo);
    @AccessControl
    List<SysUser> funnelCreator(@Param("reqVo") PmOutsourcingPackingPageReqVo reqVo);
    @AccessControl
    List<BpCarrierArchivesBase> funnelOutsourcingCarrier(@Param("reqVo") PmOutsourcingPackingPageReqVo reqVo);

    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
