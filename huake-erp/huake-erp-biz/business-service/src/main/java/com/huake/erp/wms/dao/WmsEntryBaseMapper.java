package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationEntryInfoRespVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.vo.req.WmsEntryBaseReqVo;
import com.huake.erp.wms.vo.req.WmsEntryPageReqVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryBaseVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryFollowerRespVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryPageRespVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 入库单基础信息表(WmsEntryBase)表数据库访问层
 *
 * @author kimi
 * @since 2023-04-03
 */
@Mapper
public interface WmsEntryBaseMapper extends BaseMapper<WmsEntryBase> {

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    WmsEntryBaseVo getWmsEntryInfoById(@Param("id") Long id);

    /**
     * 查询app指定行数据
     *
     * @param reqVo              查询条件
     * @param wmsEntryPageVoPage 分页对象
     * @return 对象列表
     */
    @AccessControl
    Page<WmsEntryPageVo> getWmsEntryAppList(@Param("req") WmsEntryBaseReqVo reqVo,
                                            Page<WmsEntryPageVo> wmsEntryPageVoPage);

    /**
     * 查询指定行数据
     *
     * @param reqVo              查询条件
     * @param wmsEntryPageVoPage 分页对象
     * @return 对象列表
     */
    @AccessControl
    Page<WmsEntryPageVo> getWmsEntryBaseList(@Param("req") WmsEntryBaseReqVo reqVo,
                                             Page<WmsEntryPageVo> wmsEntryPageVoPage);

    Page<WmsEntryFollowerRespVo> getWmsEntryBaseListNoPermission(@Param("req") WmsEntryBaseReqVo reqVo,
                                                                 Page<WmsEntryPageVo> wmsEntryPageVoPage);

    /**
     * 根据仓库id查询入库单数量
     *
     * @param warehouseId 仓库id
     * @return 入库单数量
     */
    Long selectCountByWarehouseId(@Param("warehouseId") Long warehouseId);

    /**
     * 查询制单人
     *
     * @return 制单人
     */
    @AccessControl
    Page<SysUserListVo> getPrepared(@Param("req") WmsEntryBaseReqVo reqVo,
                                    Page<SysUserListVo> page);

    /**
     * 物流结算单获取入库单
     *
     * @param page  分页数据
     * @param reqVo 查询条件
     * @return 物流结算单
     */
    Page<WmsEntryPageRespVo> pageOrder(@Param("page") Page<WmsEntryPageRespVo> page,
                                       @Param("sel") WmsEntryPageReqVo reqVo);

    /**
     * 查询源制单人
     *
     * @param reqVo 查询条件
     * @return 制单人
     */
    @AccessControl
    Page<SysUserListVo> getSourceCreate(@Param("req") WmsEntryBaseReqVo reqVo,
                                        Page<SysUserListVo> page);

    List<PurchaseReconciliationEntryInfoRespVo> listEntryBasesByPurchaseOrderIds(@Param("orderIds") Set<Long> orderIds);

    /**
     * 跟单员列表
     *
     * @param req  查询参数
     * @param page 分页参数
     * @return 跟单员列表
     */

    @AccessControl
    Page<SysUser> follower(@Param("req") WmsEntryBaseReqVo req, Page<SysUser> page);


    @AccessControl
    Page<SysUserListVo> funnelCreator(@Param("req") WmsEntryBaseReqVo reqVo,
                                      Page<SysUserListVo> page);

    /**
     * 查询是否是全景权限
     *
     * @param permissionVo 权限Vo
     * @return 是否是全景权限
     */
    boolean isPanoramaPermission(@Param("req") BizOrderPermissionVo permissionVo);
}
