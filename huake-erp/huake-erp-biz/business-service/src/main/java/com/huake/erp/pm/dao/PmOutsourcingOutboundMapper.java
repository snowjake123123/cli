package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import com.huake.erp.pm.vo.req.PmOutsourcingOutboundPageReqVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOutboundPageRespVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 委外出库单-基础信息 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-08-23
 */
@Mapper
public interface PmOutsourcingOutboundMapper extends BaseMapper<PmOutsourcingOutbound> {

    /**
     * 委外出库单-分页查询
     *
     * @param page  分页
     * @param reqVo 查询条件
     * @return
     */
    @AccessControl
    Page<PmOutsourcingOutboundPageRespVo> page(@Param("page") Page<PmOutsourcingOutboundPageRespVo> page, @Param("reqVo") PmOutsourcingOutboundPageReqVo reqVo);

    /**
     * 委外出库单-制单人漏斗筛选
     *
     * @param reqVo 查询条件
     * @return
     */
    @AccessControl
    List<SysUser> funnelPrepared(@Param("reqVo") PmOutsourcingOutboundPageReqVo reqVo);

    /**
     * 委外出库单-协作人漏斗
     *
     * @param reqVo 查询条件
     * @return
     */
    @AccessControl
    List<SysUser> funnelCooperation(@Param("reqVo") PmOutsourcingOutboundPageReqVo reqVo);

    /**
     * 委外出库单-委外拣配制单人漏斗
     *
     * @param reqVo 查询条件
     * @return
     */
    @AccessControl
    List<SysUser> funnelSourcePrepared(@Param("reqVo") PmOutsourcingOutboundPageReqVo reqVo);

    /**
     * 委外出库单-销售制单人漏斗
     *
     * @param reqVo 查询条件
     * @return
     */
    @AccessControl
    List<SysUser> funnelSalePrepared(@Param("reqVo") PmOutsourcingOutboundPageReqVo reqVo);

    /**
     * 委外出库单-创建人漏斗
     *
     * @param reqVo 查询条件
     * @return
     */
    @AccessControl
    List<SysUser> funnelCreator(@Param("reqVo") PmOutsourcingOutboundPageReqVo reqVo);

    Page<PmOutsourcingOutbound> getListNoPermission(@Param("reqVo") PmOutsourcingOutboundPageReqVo searchVo,
                                                    Page<PmOutsourcingOutbound> pmOutsourcingOutboundPage);

    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
