package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.resp.trace.BizSaleAfterTraceVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.vo.resp.WmsOutboundFollowerRespVo;
import com.huake.erp.wms.vo.resp.WmsOutboundProductVo;
import com.huake.erp.wms.vo.search.WmsOutboundDeliverySearchVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 出库单基础信息表(WmsOutboundDeliveryBase)表数据库访问层
 *
 * @author sunxk
 * @since 2023-05-04
 */
@Mapper
public interface WmsOutboundDeliveryBaseMapper extends BaseMapper<WmsOutboundDeliveryBase> {

    /**
     * 通过ID查询单条数据
     *
     * @param billId 主键
     * @return 实例对象
     */
    WmsOutboundDeliveryBase queryById(@Param("billId") Long billId);

    /**
     * 查询分页数据
     *
     * @param deliverySearchVo 查询条件
     * @return 对象列表
     */
    @AccessControl
    List<WmsOutboundDeliveryBase> getList(@Param("condition") WmsOutboundDeliverySearchVo deliverySearchVo);

    List<WmsOutboundFollowerRespVo> getListNoPermission(@Param("condition") WmsOutboundDeliverySearchVo deliverySearchVo);

    @AccessControl
    Page<SysUserListVo> funnelPrepared(@Param("condition") WmsOutboundDeliverySearchVo deliverySearchVo,
                                       Page<SysUserListVo> page);

    @AccessControl
    Page<SysUserListVo> funnelCreators(@Param("condition") WmsOutboundDeliverySearchVo deliverySearchVo,
                                       Page<SysUserListVo> page);

    @AccessControl
    Page<SysUserListVo> getSaleCreators(@Param("condition") WmsOutboundDeliverySearchVo deliverySearchVo,
                                        Page<SysUserListVo> page);

    @AccessControl
    Page<SysUser> follower(@Param("condition") WmsOutboundDeliverySearchVo condition, Page<SysUser> page);

    List<WmsOutboundProductVo> getProductsByOutboundIds(@Param("outboundIds") List<Long> outboundIds);

    /**
     * 出运计划单获取对应的已完成出库单
     *
     * @param invoiceIds
     * @return
     */
    List<BizSaleAfterTraceVo.ExcelInfo> getActualReissueNumByInvoiceIds(@Param("invoiceIds") List<Long> invoiceIds);

    /**
     * 根据销售订单获取销售订单的已出库数量
     *
     * @param saleId   销售订单id
     * @param saleType 销售订单类型
     * @return 销售订单的已出库数量
     */
    int countQuantityAlreadyShipped(@Param("orderId") Long saleId, @Param("orderType") Integer saleType);

    @InterceptorIgnore(tenantLine = "true")
    List<WmsOutboundDeliveryBase> getByBillType(@Param("billType") Integer billType, @Param("id") Long id);

    /**
     * 检查是否有全景权限
     *
     * @param permissionVo 权限查询参数
     * @return 是否有全景权限
     */
    boolean isPanoramaPermission(@Param("condition") BizOrderPermissionVo permissionVo);

    /**
     * 按旧状态 CAS 更新出库和审批状态。
     *
     * @param billId 出库单 ID
     * @param oldBillStatus 旧出库状态
     * @param oldApprovalStatus 旧审批状态
     * @param targetBillStatus 目标出库状态
     * @param targetApprovalStatus 目标审批状态
     * @param shippingDate 实际出运日期；为空时不更新
     * @return 更新行数
     */
    int updateStateIfCurrent(@Param("billId") Long billId,
                             @Param("oldBillStatus") Integer oldBillStatus,
                             @Param("oldApprovalStatus") Integer oldApprovalStatus,
                             @Param("targetBillStatus") Integer targetBillStatus,
                             @Param("targetApprovalStatus") Integer targetApprovalStatus,
                             @Param("shippingDate") Date shippingDate);
}
