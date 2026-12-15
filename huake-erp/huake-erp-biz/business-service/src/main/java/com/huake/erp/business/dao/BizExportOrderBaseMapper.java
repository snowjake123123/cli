package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.vo.req.BizExportOrderHistoryPriceReqVo;
import com.huake.erp.business.vo.req.BizExportOrderSelVo;
import com.huake.erp.business.vo.resp.BizExportOrderHistoryPriceRespVo;
import com.huake.erp.business.vo.resp.BizExportOrderVo;
import com.huake.erp.business.vo.resp.BizSaleFollowerRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductCountVo;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.req.FmsOtherReceiptChoiceBillPageVo;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptChoiceBillRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 出口订单基础信息 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Mapper
public interface BizExportOrderBaseMapper extends BaseMapper<BizExportOrderBase> {

    @AccessControl
    Page<DeptIdName> listDept(@Param("page") Page<DeptIdName> page, @Param("record") BizExportOrderSelVo orderSelVo);


    @DataScope(tableAlias = "beob", tableColumn = "prepared_by")
    List<DeptIdName> saleFunnelDept(@Param("record") BizExportOrderSelVo orderSelVo);

    /**
     * 根据客户ID、起始时间、单据类型获取本位币总额累加值
     *
     * @param customerIds
     * @param beginDate
     * @param endDate
     * @param documentStatus
     * @return
     */
    BigDecimal sumBaseCurrencyOrderAmount(@Param("customerIds") List<Long> customerIds, @Param("beginDate") Date beginDate, @Param("endDate") Date endDate,
                                          @Param("documentStatus") List<Integer> documentStatus);

    /**
     * 分页抽口订单获取
     *
     * @param page       分页信息
     * @param orderSelVo 查询条件
     * @return 分页返回的数据
     */
    @AccessControl
    Page<BizExportOrderVo> pageExportOrder(@Param("page") Page<BizExportOrderVo> page,
                                           @Param("record") BizExportOrderSelVo orderSelVo);

    @AccessControl
    List<BizSaleOrderProductCountVo> findAllListNum(@Param("record") BizExportOrderSelVo reqVo,
                                                    @Param("userId") Long userId);

    List<BizSaleOrderProductCountVo> findProductNumsByOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 出口订单-产品历史价查询
     *
     * @param page              分頁信息
     * @param historyPriceReqVo 产品历史价查询条件
     * @return 产品历史价
     */
    Page<BizExportOrderHistoryPriceRespVo> getHistoryProductPrice(
            @Param("page") Page<BizExportOrderHistoryPriceRespVo> page,
            @Param("record") BizExportOrderHistoryPriceReqVo historyPriceReqVo);

    /**
     * 获取产品所在报价单id集合
     *
     * @param historyPriceReqVo 产品历史价查询条件
     * @return 出口订单id集合
     */
    List<Long> getHistoryExportIds(@Param("record") BizExportOrderHistoryPriceReqVo historyPriceReqVo);

    /**
     * 退款申请单选单
     *
     * @param page    分页模型
     * @param keyword 单据编号
     * @param orgId   组织id
     * @return 选单列表
     */
    Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page,
                                                  @Param("keyword") String keyword,
                                                  @Param("orgId") Long orgId);

    /**
     * 根据条件获取出口订单信息
     *
     * @param orderSelVo 查询条件
     * @return 出口订单id
     */
    @AccessControl
    List<Long> listExportIdByBizExportOrderSelVo(@Param("record") BizExportOrderSelVo orderSelVo);

    /**
     * 过期提醒
     *
     * @return 过期提醒
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizExportOrderBase> expirationReminder();

    /**
     * 制单人列表获取
     *
     * @param page       分页信息
     * @param orderSelVo 查询条件
     * @return 制单人列表
     */
    @AccessControl
    Page<SysUser> creators(@Param("page") Page<SysUser> page, @Param("record") BizExportOrderSelVo orderSelVo);

    /**
     * 出口订单分析表-漏斗【制单人】
     *
     * @param orderSelVo 查询条件
     * @return 制单人列表
     */
    @DataScope(tableAlias = "beob", tableColumn = "prepared_by")
    List<SysUser> saleFunnelCreator(@Param("record") BizExportOrderSelVo orderSelVo);

    /**
     * 创建人列表获取
     *
     * @param page       分页信息
     * @param orderSelVo 查询条件
     * @return 创建人列表
     */
    @AccessControl
    Page<SysUser> findFounder(@Param("page") Page<SysUser> page, @Param("record") BizExportOrderSelVo orderSelVo);

    /**
     * 客户分管人列表获取
     *
     * @param page       分页信息
     * @param orderSelVo 查询条件
     * @return 客户分管人列表
     */
    @AccessControl
    Page<SysUser> customerChargeUser(@Param("page") Page<SysUser> page, @Param("record") BizExportOrderSelVo orderSelVo);

    /**
     * 协作人
     *
     * @param page       分页信息
     * @param orderSelVo 查询条件
     * @return 协作人列表
     */
    @AccessControl
    Page<SysUser> cooperation(@Param("page") Page<SysUser> page, @Param("record") BizExportOrderSelVo orderSelVo);

    @AccessControl
    Page<SysUser> follower(@Param("page") Page<SysUser> page, @Param("record") BizExportOrderSelVo orderSelVo);

    void updateReceiptInfos(@Param("list") List<BizExportOrderBase> updateEntityList);


    /**
     * 查询当前客户下的订单所有的产品信息
     *
     * @param customerId 客户id
     * @param id         当前单据id
     */
    List<Long> queryProductByCustomer(@Param("customerId") Long customerId,
                                      @Param("id") Long id);

    /**
     * 查询过期订单
     *
     * @return 查询过期订单
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizExportOrderBase> expirationOrders();

    /**
     * 过期作废
     *
     * @return 过期作废
     */
    @InterceptorIgnore(tenantLine = "true")
    int expirationCancel(@Param("ids") List<Long> ids);

    /**
     * 清除提交时间
     *
     * @param id
     */
    void clearSubmitDate(@Param("orderId") Long id);

    @AccessControl
    Page<FmsApplyBillSelectBillPageVO> choiceBillForPaymentApply(Page<FmsApplyBillSelectBillPageVO> page,
                                                                 @Param("reqVO") FmsApplyBillSelectBillReqVO reqVO);

    @AccessControl
    Page<FmsOtherReceiptChoiceBillRespVo> choiceBillOtherReceipt(Page<FmsOtherReceiptChoiceBillRespVo> page,
                                                                 @Param("reqVO") FmsOtherReceiptChoiceBillPageVo pageVo);


    /**
     * 获取权限
     *
     * @param permissionVo 根据参数获取数据
     * @return 查询到的数据数量
     */
    boolean isPanoramaPermission(@Param("record") BizOrderPermissionVo permissionVo);

    List<BizSaleFollowerRespVo> querySaleFollower(@Param("saleIds") List<Long> saleIds);

    /**
     * 分批查询组织下执行中的出口订单（完成条件参数变更后的存量重算使用，仅含判定所需列）
     *
     * @param orgId    组织id
     * @param lastId   上一批最大的订单id，首批传0
     * @param limit    批次大小
     * @return 订单列表，按订单id升序
     */
    List<BizExportOrderBase> selectExecuteOrdersByOrgForRecalc(@Param("orgId") Long orgId, @Param("lastId") Long lastId, @Param("limit") int limit);

    void batchUpdateInvoiceStatus(@Param("invoicedStatus") Integer invoicedStatus, @Param("idList") List<Long> idList);
}
