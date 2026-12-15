package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizInventoryReminderOrder;
import com.huake.erp.business.entity.BizInventoryReminderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.vo.resp.BizInventoryReminderOrderPageReqVo;
import com.huake.erp.business.vo.resp.BizInventoryReminderOrderPageRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 入库提醒单(biz_receipt_notice_order)表数据库访问
 *
 * @author jiangzc
 * @since 2023-04-03
 */
@Mapper
public interface BizInventoryReminderOrderMapper extends BaseMapper<BizInventoryReminderOrder> {

    /**
     * 入库提醒单列表
     *
     * @return 入库提醒单列表
     */
    @AccessControl
    Page<BizInventoryReminderOrderPageRespVo> findList(Page<BizInventoryReminderOrderPageRespVo> page,
                                                       @Param("reqVo") BizInventoryReminderOrderPageReqVo reqVo);

    @AccessControl
    List<SysUser> selectPrepare(@Param("reqVo") BizInventoryReminderOrderPageReqVo reqVo);

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    @AccessControl
    List<SysUser> selectCreators(@Param("reqVo") BizInventoryReminderOrderPageReqVo reqVo);

    @AccessControl
    List<SysUser> selectCooperation(@Param("reqVo") BizInventoryReminderOrderPageReqVo reqVo);

    @AccessControl
    Page<SysUser> follower(@Param("reqVo") BizInventoryReminderOrderPageReqVo reqVo, Page<SysUser> page);

    @AccessControl
    List<SysUser> supplierChargeUser(@Param("reqVo") BizInventoryReminderOrderPageReqVo reqVo);

    /**
     * 接收人列表
     *
     * @return 接收人列表
     */
    @AccessControl
    List<SysUser> selectRecipients(@Param("reqVo") BizInventoryReminderOrderPageReqVo reqVo);

    /**
     * 物理删除入库提醒单
     *
     * @param purchaseOrderIds 采购订单id集合
     */
    void physicalDelete(@Param("purchaseOrderIds") List<Long> purchaseOrderIds);

    /**
     * 批量新增或更新
     *
     * @param list
     */
    void batchInsertOrUpdate(@Param("list") List<BizInventoryReminderOrder> list);

    /**
     * 入库提醒单列表(迭代 发版 之后可以删除)
     *
     * @return 入库提醒单列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizInventoryReminderOrder> receiptNoticeOrderList();

    /**
     * 入库提醒单列表(迭代 发版 之后可以删除)
     *
     * @return 入库提醒单列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizPurchaseOrderProduct> purchaseOrderProductsList(@Param("sourceOrderIds") List<Long> sourceOrderIds);

    /**
     * 查询产品数据(迭代 发版 之后可以删除)
     *
     * @return 入库提醒单列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizInventoryReminderProduct> receiptNoticeProductList(@Param("noticeIds") List<Long> noticeIds);

    /**
     * wms_order 表 类型 6 变更 10
     *
     * @return 入库提醒单列表(迭代 发版 之后可以删除)
     */
    @InterceptorIgnore(tenantLine = "true")
    void synOrderTrace(@Param("noticeIds") List<Long> noticeIds);

    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
