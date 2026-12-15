package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.resp.trace.BizSaleAfterTraceVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationEntryInfoRespVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.vo.req.WmsSaleReturnEntryReqVo;
import com.huake.erp.wms.vo.resp.entry.WmsSaleReturnEntryPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 入库单基础信息表(WmsSaleReturnEntry)表数据库访问层
 *
 * @author kimi
 * @since 2023-04-03
 */
@Mapper
public interface WmsSaleReturnEntryMapper extends BaseMapper<WmsSaleReturnEntry> {

    /**
     * 查询app指定行数据
     *
     * @param reqVo 查询条件
     * @return 对象列表
     */
    @AccessControl
    Page<WmsSaleReturnEntryPageVo> getEntryAppList(@Param("req") WmsSaleReturnEntryReqVo reqVo,
                                                   Page<WmsSaleReturnEntryPageVo> page);

    /**
     * 查询指定行数据
     *
     * @param reqVo              查询条件
     * @param wmsEntryPageVoPage 分页对象
     * @return 对象列表
     */
    @AccessControl
    Page<WmsSaleReturnEntryPageVo> getEntryList(@Param("req") WmsSaleReturnEntryReqVo reqVo,
                                                Page<WmsSaleReturnEntryPageVo> wmsEntryPageVoPage);

    Page<WmsSaleReturnEntryPageVo> getEntryListNoPermission(@Param("req") WmsSaleReturnEntryReqVo reqVo,
                                                            Page<WmsSaleReturnEntryPageVo> wmsEntryPageVoPage);

    /**
     * 根据仓库id查询入库单数量
     *
     * @param warehouseId 仓库id
     * @return 入库单数量
     */
    Long selectCountByWarehouseId(@Param("warehouseId") Long warehouseId);

    @AccessControl
    Page<SysUserListVo> getPrepared(@Param("req") WmsSaleReturnEntryReqVo reqVo,
                                    Page<SysUserListVo> page);

    @AccessControl
    Page<SysUserListVo> getSourceCreate(@Param("req") WmsSaleReturnEntryReqVo reqVo,
                                        Page<SysUserListVo> page);

    @AccessControl
    Page<SysUserListVo> cooper(@Param("req") WmsSaleReturnEntryReqVo reqVo,
                               Page<SysUserListVo> page);

    @AccessControl
    Page<SysUserListVo> creator(@Param("req") WmsSaleReturnEntryReqVo reqVo,
                                Page<SysUserListVo> page);

    List<BizSaleAfterTraceVo.ExcelInfo> getActualReturnsNumBySaleReturnIds(@Param("returnIds") List<Long> returnIds);

    List<PurchaseReconciliationEntryInfoRespVo> listEntryBasesByPurchaseOrderIds(@Param("orderIds") Set<Long> orderIds);

    /**
     * 查询是否是全景权限
     *
     * @param permissionVo 权限Vo
     * @return 是否是全景权限
     */
    boolean isPanoramaPermission(@Param("req") BizOrderPermissionVo permissionVo);

    /**
     * 跨租户扫描批次明细缺失的已完成退货入库单（TX-100 后续：销售退货批次明细重建专用）。
     *
     * <p>条件：已完成(3)、有源退货单、且源退货单在批次明细表无任何批次行。</p>
     *
     * @return 候选退货入库单列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsSaleReturnEntry> selectCompletedWithoutBatchRows();

    /**
     * 跨租户按源退货单 ID 集合查询未完成/执行中的退货入库单（TX-100 后续：待入库单批次重建专用），
     * 用于批次明细重建后回填入库产品行溯源字段。
     *
     * @param sourceBillIds 源销售退货单 ID 集合
     * @return 未完成(1)/执行中(2)退货入库单列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsSaleReturnEntry> selectPendingBySourceBillIdsIgnoreTenant(
            @Param("sourceBillIds") List<Long> sourceBillIds);
}
