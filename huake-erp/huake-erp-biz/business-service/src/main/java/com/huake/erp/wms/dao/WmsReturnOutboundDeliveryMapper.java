package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.entity.WmsReturnOutboundDelivery;
import com.huake.erp.wms.vo.req.WmsReturnOutboundDeliveryPageVo;
import com.huake.erp.wms.vo.resp.WmsReturnOutboundDeliveryPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WmsReturnOutboundDeliveryMapper extends BaseMapper<WmsReturnOutboundDelivery> {
    /**
     * 查询退货出库单列表
     *
     * @param delivery 查询条件
     * @return 退货出库单列表
     */
    List<WmsReturnOutboundDelivery> selectList(WmsReturnOutboundDelivery delivery);

    Page<WmsReturnOutboundDeliveryPageRespVo> getPageNoPermission(Page<WmsReturnOutboundDeliveryPageRespVo> page, @Param("reqVo") WmsReturnOutboundDeliveryPageVo reqVo);

    @AccessControl
    Page<WmsReturnOutboundDeliveryPageRespVo> getPage(Page<WmsReturnOutboundDeliveryPageRespVo> page, @Param("reqVo") WmsReturnOutboundDeliveryPageVo searchVo);

    @AccessControl
    List<DownListVo> funnelBusinessType(@Param("reqVo") WmsReturnOutboundDeliveryPageVo reqVo);

    @AccessControl
    Page<SysUser> funnelPrepared(@Param("reqVo") WmsReturnOutboundDeliveryPageVo searchVo,
                                 Page<SysUser> page);

    @AccessControl
    Page<SysUser> funnelCooperation(@Param("reqVo") WmsReturnOutboundDeliveryPageVo searchVo,
                                    Page<SysUser> page);

    @AccessControl
    Page<SysUser> funnelSalePrepared(@Param("reqVo") WmsReturnOutboundDeliveryPageVo searchVo,
                                     Page<SysUser> page);

    @AccessControl
    Page<SysUser> funnelCreator(@Param("reqVo") WmsReturnOutboundDeliveryPageVo searchVo,
                                Page<SysUser> page);

    /**
     * 查询退货入库单是否有全景权限
     *
     * @param permissionVo 权限查询
     * @return 是否有全景权限
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
