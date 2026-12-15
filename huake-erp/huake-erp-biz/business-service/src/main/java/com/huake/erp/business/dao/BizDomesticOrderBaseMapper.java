package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.vo.req.BizDomesticOrderBaseReqVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderBasePageVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderHistoryPriceRespVo;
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
 * 内销订单基础信息表;(biz_domestic_order_base)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-03-03
 */
@Mapper
public interface BizDomesticOrderBaseMapper extends BaseMapper<BizDomesticOrderBase> {

    /**
     * 内销订单分页-漏斗【部门】
     *
     * @param page  分页信息
     * @param reqVo 查询条件
     * @return
     */
    @AccessControl
    Page<DeptIdName> listDept(@Param("page") Page<DeptIdName> page, @Param("reqVo") BizDomesticOrderBaseReqVo reqVo);

    /**
     * 内销订单分析表部门-漏斗【部门】
     *
     * @return
     */
    @DataScope(tableAlias = "bdob", tableColumn = "prepared_by")
    List<DeptIdName> saleFunnelDept(@Param("reqVo") BizDomesticOrderBaseReqVo reqVo);


    /**
     * 根据客户ID、起始时间、单据类型获取本位币总额累加值
     *
     * @param privateCustomerIds
     * @param beginDate
     * @param endDate
     * @param orderStatus
     * @return
     */
    BigDecimal sumBaseCurrencyOrderAmount(@Param("customerIds") List<Long> privateCustomerIds, @Param("beginDate") Date beginDate, @Param("endDate") Date endDate,
                                          @Param("orderStatus") List<Integer> orderStatus);

    /**
     * 分页查询内销订单列表
     *
     * @param reqVo 筛选条件
     * @param page  分页对象
     * @return 符合条件的列表
     */
    @AccessControl
    Page<BizDomesticOrderBasePageVo> findList(@Param("reqVo") BizDomesticOrderBaseReqVo reqVo,
                                              Page<BizDomesticOrderBasePageVo> page,
                                              @Param("userId") Long userId);

    @AccessControl
    List<BizDomesticOrderBasePageVo> findList(@Param("reqVo") BizDomesticOrderBaseReqVo reqVo,
                                              @Param("userId") Long userId);

    @AccessControl
    List<BizSaleOrderProductCountVo> findAllListNum(@Param("reqVo") BizDomesticOrderBaseReqVo reqVo,
                                                    @Param("userId") Long userId);


    List<BizSaleOrderProductCountVo> findProductNumsByOrderIds(@Param("orderIds") List<Long> orderIds);

    @AccessControl
    Page<SysUser> creators(@Param("page") Page<SysUser> page, @Param("reqVo") BizDomesticOrderBaseReqVo reqVo);

    @AccessControl
    Page<SysUser> prepared(@Param("page") Page<SysUser> page, @Param("reqVo") BizDomesticOrderBaseReqVo reqVo);

    @DataScope(tableAlias = "bdob", tableColumn = "prepared_by")
    List<SysUser> saleFunnelPrepared(@Param("reqVo") BizDomesticOrderBaseReqVo reqVo);

    @AccessControl
    Page<SysUser> cooperation(@Param("page") Page<SysUser> page, @Param("reqVo") BizDomesticOrderBaseReqVo reqVo);

    @AccessControl
    Page<SysUser> follower(@Param("page") Page<SysUser> page, @Param("reqVo") BizDomesticOrderBaseReqVo reqVo);

    @AccessControl
    Page<SysUser> chargeUser(@Param("page") Page<SysUser> page, @Param("reqVo") BizDomesticOrderBaseReqVo reqVo);

    /**
     * 内销订单-产品历史价查询
     *
     * @param id   产品id
     * @param page 分页对象
     * @return 产品历史价
     */
    Page<BizDomesticOrderHistoryPriceRespVo> getHistoryProductPrice(@Param("id") Long id,
                                                                    Page<BizDomesticOrderHistoryPriceRespVo> page);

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

    @AccessControl
    Page<FmsOtherReceiptChoiceBillRespVo> choiceBillOtherReceipt(Page<FmsOtherReceiptChoiceBillRespVo> page,
                                                                 @Param("reqVO") FmsOtherReceiptChoiceBillPageVo pageVo);

    /**
     * 过期提醒
     *
     * @return 过期提醒列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizDomesticOrderBase> expirationReminder();

    /**
     * 过期单据
     *
     * @return 过期单据
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizDomesticOrderBase> expirationOrders();

    /**
     * 过期作废
     *
     * @return 过期作废
     */
    @InterceptorIgnore(tenantLine = "true")
    int expirationCancel(@Param("ids") List<Long> ids);

    @InterceptorIgnore(tenantLine = "true")
    BigDecimal selectTotalAmountByCustomerId(@Param("customerId") Long customerId);

    /**
     * 批量修改内销订单申请开票信息
     *
     * @param updateEntityList
     */
    void updateInvoicingInfos(@Param("list") List<BizDomesticOrderBase> updateEntityList);

    /**
     * 批量修改内销订单开票信息
     *
     * @param updateEntityList
     */
    void updateInvoicedInfos(@Param("list") List<BizDomesticOrderBase> updateEntityList);

    void updateReceiptInfos(@Param("list") List<BizDomesticOrderBase> updateEntityList);

    /**
     * 查询当前客户下的订单所有的产品信息
     *
     * @param customerId 客户id
     * @param orderId    单据id
     * @return 产品信息集合
     */
    List<Long> queryProductByCustomer(@Param("customerId") Long customerId,
                                      @Param("orderId") Long orderId);

    /**
     * 清除提交时间
     *
     * @param formId
     */
    void clearSubmitDate(@Param("orderId") Long formId);

    @AccessControl
    Page<FmsApplyBillSelectBillPageVO> choiceBillForPaymentApply(Page<FmsApplyBillSelectBillPageVO> page,
                                                                 @Param("reqVO") FmsApplyBillSelectBillReqVO reqVO);

    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);

    List<BizSaleFollowerRespVo> querySaleFollower(@Param("saleIds") List<Long> saleIds);

    void batchUpdateInvoiceStatus(@Param("invoicedStatus") Integer invoicedStatus, @Param("idList") List<Long> idList);

    /**
     * 分批查询组织下执行中的内销订单（完成条件参数变更后的存量重算使用，仅含判定所需列）
     *
     * @param orgId    组织id
     * @param lastId   上一批最大的订单id，首批传0
     * @param limit    批次大小
     * @return 订单列表，按订单id升序
     */
    List<BizDomesticOrderBase> selectExecuteOrdersByOrgForRecalc(@Param("orgId") Long orgId, @Param("lastId") Long lastId, @Param("limit") int limit);
}
