package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.vo.req.BizFactoryInvoiceOrderPageReqVo;
import com.huake.erp.business.vo.req.BizFactoryInvoiceUpdateParcelGroup;
import com.huake.erp.business.vo.resp.BizFactoryInvoiceOrderPageRespVo;
import com.huake.erp.business.vo.resp.purchase.BizFactoryInvoiceOrderAndProductVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工厂发货单(biz_factory_invoice_order)表数据库访问
 *
 * @author jiangzc
 * @since 2023-04-03
 */
@Mapper
public interface BizFactoryInvoiceOrderMapper extends BaseMapper<BizFactoryInvoiceOrder> {

    /**
     * 工厂发货单列表
     *
     * @param reqVo 查询参数包装类
     * @param page  分页工具
     * @return 工厂发货单列表
     */
    @AccessControl
    Page<BizFactoryInvoiceOrderPageRespVo> findList(@Param("reqVo") BizFactoryInvoiceOrderPageReqVo reqVo,
                                                    Page<BizFactoryInvoiceOrderPageRespVo> page);

    /**
     * 创建人列表
     *
     * @return 创建人列表
     */
    @AccessControl
    List<SysUser> selectCreators(@Param("reqVo") BizFactoryInvoiceOrderPageReqVo reqVo);

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    @AccessControl
    List<SysUser> selectPrepareds(@Param("reqVo") BizFactoryInvoiceOrderPageReqVo reqVo);

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    @AccessControl
    List<SysUser> selectCoordinators(@Param("reqVo") BizFactoryInvoiceOrderPageReqVo reqVo);

    @AccessControl
    Page<SysUser> follower(@Param("reqVo") BizFactoryInvoiceOrderPageReqVo reqVo,
                           Page<SysUser> page);

    @AccessControl
    List<SysUser> supplierChargeUser(@Param("reqVo") BizFactoryInvoiceOrderPageReqVo reqVo);

    /**
     * 物理删除工厂发货单
     *
     * @param purchaseOrderIds 采购订单id集合
     */
    void physicalDelete(@Param("purchaseOrderIds") List<Long> purchaseOrderIds);

    List<BizFactoryInvoiceUpdateParcelGroup> findParcelByNoticeIdList(@Param("noticeIdList") List<Long> noticeIdList);

    @InterceptorIgnore(tenantLine = "true")
    List<BizFactoryInvoiceOrderAndProductVo> getAllTenantOrder();

    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
