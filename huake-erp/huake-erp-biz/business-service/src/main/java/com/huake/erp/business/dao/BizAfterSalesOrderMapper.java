package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.vo.req.BizAfterSalesOrderListReq;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderListResp;
import com.huake.erp.business.vo.resp.trace.BizRefundInfoForSaleAfterTraceVo;
import com.huake.erp.business.vo.resp.trace.BizReturnInfoForSaleAfterTraceVo;
import com.huake.erp.business.vo.resp.trace.BizSaleAfterTraceVo;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.req.FmsOtherReceiptChoiceBillPageVo;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptChoiceBillRespVo;
import com.huake.erp.fms.vo.resp.SourceBillVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 售后服务单(BizAfterSalesOrder)表数据库访问层
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Mapper
public interface BizAfterSalesOrderMapper extends BaseMapper<BizAfterSalesOrder> {

    /**
     * 售后服务单-分页查询
     *
     * @param req    查询条件
     * @param pageVo 分页参数
     * @return 查询结果
     */
    @DataScope(tableAlias = "biz_after_sales_order", tableColumn = "create_by", isSubLastQuota = true)
    Page<BizAfterSalesOrderListResp> pageAll(@Param("req") BizAfterSalesOrderListReq req,
                                             Page<BizAfterSalesOrderListResp> pageVo);

    /**
     * 查询已完成的售后服务单
     *
     * @return 查询结果
     */
    List<SourceBillVo> getCompletedAfterSalesOrders(@Param("orgId") Long orgId);

    /**
     * 查询不可删除的单据
     *
     * @param idList 主键集合
     * @return 单据编号
     */
    List<String> getCannotBeDelete(@Param("idList") List<Long> idList);

    /**
     * 付款申请单选单
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 选单列表
     */
    @DataScope(tableAlias = "biz_after_sales_order", tableColumn = "create_by", isSubLastQuota = true)
    Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page, @Param("reqVo") FmsApplyBillSelectBillReqVO reqVo);

    @DataScope(tableAlias = "biz_after_sales_order", tableColumn = "create_by", isSubLastQuota = true)
    Page<FmsOtherReceiptChoiceBillRespVo> choiceBillForOtherReceipt(Page<FmsOtherReceiptChoiceBillRespVo> page, @Param("reqVo") FmsOtherReceiptChoiceBillPageVo reqVo);


    /**
     * 查询销售订单是否有售后服务单 (退款申请单、销售退货单、采购|生产退货单)
     * ps:售后服务单不查询，销售订单关闭时不判断是否有售后服务单
     *
     * @param sourceOrderIds  单据ID
     * @param sourceOrderType 单据类型
     * @param isClose         是否关闭订单操作 (销售订单关闭时不判断是否有售后服务单)
     * @return long
     */
    long getAfterSaleOrderCount(@Param("sourceOrderIds") List<Long> sourceOrderIds,
                                @Param("sourceOrderType") Integer sourceOrderType,
                                @Param("isClose") Boolean isClose);

    /**
     * 查询销售订单是否有售后记录 （售后服务单、退款申请单、销售退货单）
     *
     * @param sourceOrderIds  单据ID
     * @param sourceOrderType 单据类型
     * @return long
     */
    long getAfterSaleOrderCount4Change(@Param("sourceOrderIds") List<Long> sourceOrderIds, @Param("sourceOrderType") Integer sourceOrderType);


    /**
     * 查询采购订单是否有售后服务单 (采购退货单)
     *
     * @param sourceOrderIds 单据ID
     * @return long
     */
    long getAfterSaleOrderCountByPurchase(@Param("sourceOrderIds") List<Long> sourceOrderIds);


    List<BizSaleAfterTraceVo.ExcelInfo> getUnSubTraceVoBySaleOrderId(@Param("orderId") Long orderId,
                                                                     @Param("orderType") Integer orderType);

    List<BizSaleAfterTraceVo.ExcelInfo> getOtherTraceVoBySaleOrderId(@Param("orderId") Long orderId,
                                                                     @Param("orderType") Integer orderType);

    /**
     * 根据销售订单查询对应的售后服务单-销售退货单
     *
     * @param orderId   销售订单id
     * @param orderType 销售订单类型
     * @return
     */
    List<BizSaleAfterTraceVo.ExcelInfo> getSaleReturnTraceVoBySaleOrderId(@Param("orderId") Long orderId,
                                                                          @Param("orderType") Integer orderType);

    /**
     * 根据销售订单查询对应的售后服务单-出运计划单
     *
     * @param orderId   销售订单id
     * @param orderType 销售订单类型
     * @return
     */
    List<BizSaleAfterTraceVo.ExcelInfo> getSupplyTraceVoBySaleOrderId(@Param("orderId") Long orderId,
                                                                      @Param("orderType") Integer orderType);

    /**
     * 根据销售订单查询对应的售后服务单-退款申请单
     *
     * @param orderId   销售订单id
     * @param orderType 销售订单类型
     * @return
     */
    List<BizSaleAfterTraceVo.ExcelInfo> getRefundApplyTraceVoBySaleOrderId(@Param("orderId") Long orderId,
                                                                           @Param("orderType") Integer orderType);

    List<BizSaleAfterTraceVo.ExcelInfo> getInvoiceTraceVoByAfterSaleOrderId(@Param("afterSalesOrderIds") List<Long> unSubTraceAfterSaleIds);

    List<BizReturnInfoForSaleAfterTraceVo> getReturnInfoByAfterSalesOrderIds(@Param("afterSalesOrderIds") List<Long> afterSalesOrderIds);

    List<BizRefundInfoForSaleAfterTraceVo> getRefundInfoByAfterSalesOrderIds(@Param("afterSalesOrderIds") List<Long> afterSalesOrderIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizAfterSalesOrder> getAllTenantByBillIds(@Param("billIds") List<Long> billIds);

    void updateShippingStatusAndCalcBillStatus(@Param("id") Long id,
                                               @Param("newShippingStatus") Integer newShippingStatus,
                                               @Param("completeStatus1") Integer completeStatus1,
                                               @Param("completeStatus2") Integer completeStatus2,
                                               @Param("billCompleted") Integer billCompleted);
    void updateRefundStatusAndCalcBillStatus(@Param("id") Long id,
                                               @Param("newRefundStatus") Integer newRefundStatus,
                                               @Param("completeStatus1") Integer completeStatus1,
                                               @Param("completeStatus2") Integer completeStatus2,
                                               @Param("billCompleted") Integer billCompleted);

    void updateReceiptInfos(@Param("list") List<BizAfterSalesOrder> bizAfterSalesOrders);

    @DataScope(tableAlias = "biz_after_sales_order", tableColumn = "create_by", isSubLastQuota = true)
    boolean isPanoramaPermission(@Param("req") BizOrderPermissionVo permissionVo);
}
