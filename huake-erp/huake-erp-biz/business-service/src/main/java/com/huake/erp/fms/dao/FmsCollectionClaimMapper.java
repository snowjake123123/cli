package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.resp.BizClaimAndArrivesInfosForSaleProfitDTO;
import com.huake.erp.business.vo.resp.trace.BizCollectionRecordTraceVo;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.fms.vo.req.FmsClaimSelOrderReqVo;
import com.huake.erp.fms.vo.req.FmsCollectionClaimReqVo;
import com.huake.erp.fms.vo.resp.FmsCollectionClaimPageVo;
import com.huake.erp.fms.vo.resp.FmsCollectionClaimPublishListVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceReceiveRecordVo;
import com.huake.erp.fms.vo.resp.FmsSaleListVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.vo.resp.SysUserListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 收款认领单基础信息表(FmsCollectionClaim)表数据库访问层
 *
 * @author kimi
 * @since 2023-05-25
 */
@Mapper
public interface FmsCollectionClaimMapper extends BaseMapper<FmsCollectionClaim> {

    /**
     * 根据源单ID集获取数据
     *
     * @param sourceBillIds
     * @return
     */
    List<FmsCollectionClaim> listOrderIdsBySourceBillIds(@Param("sourceBillIds") List<Long> sourceBillIds);

    /**
     * 根据收款认领单ID集统计到账人民币总金额
     *
     * @param orderIds
     * @return
     */
    BigDecimal totalReceivedAmountRmb(@Param("orderIds") List<Long> orderIds);

    /**
     * 收款未完成的销售订单列表
     *
     * @param reqVo 客户销售记录入参
     * @return 收款未完成的销售订单列表
     */
    @AccessControl
    Page<FmsSaleListVo> getSaleList(@Param("reqVo") FmsClaimSelOrderReqVo reqVo,
                                    Page<FmsSaleListVo> page);

    /**
     * 查询分页列表
     *
     * @param reqVo      筛选条件
     * @param objectPage 分页对象
     * @return 查询结果
     */
    @DataScope(tableAlias = {"fcc", "fccr", "fccr"}, tableColumn = {"create_by", "claimant_id", "source_order_create_by"})
    Page<FmsCollectionClaimPageVo> getPage(@Param("reqVo") FmsCollectionClaimReqVo reqVo, Page<FmsCollectionClaimPageVo> objectPage);


    /**
     * 查询详情
     *
     * @param id 主键
     * @return 查询结果
     */
    FmsCollectionClaim getDetailById(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 获取制单人
     *
     * @param orgId 组织id
     * @return 认领人
     */
    @DataScope(tableAlias = {"fcc", "fccr", "fccr"}, tableColumn = {"create_by", "claimant_id", "source_order_create_by"})
    List<SysUserListVo> getCreateUsers(@Param("orgId") Long orgId,
                                       @Param("reqVo") PermissionParamVo permissionParamVo);

    /**
     * 获取认领人
     *
     * @param reqVo      筛选条件
     * @return 查询结果
     */
    @DataScope(tableAlias = {"fcc", "fccr", "fccr"}, tableColumn = {"create_by", "claimant_id", "source_order_create_by"})
    List<SysUserListVo> getClaimantUsers(@Param("reqVo") FmsCollectionClaimReqVo reqVo);

    /**
     * 查询公告栏认领公告
     *
     * @param orgId 组织id
     * @return 查询结果
     */
    List<FmsCollectionClaimPublishListVo> getPublishList(@Param("orgId") Long orgId);

    /**
     * 查询过期水单
     *
     * @param orgId 组织id
     * @param date  时间
     * @return 过期附件
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> getOverdueFiles(@Param("orgId") Long orgId, @Param("date") Date date);

    @DataScope(tableAlias = {"a"}, tableColumn = {"source_order_create_by"})
    List<SysUserListVo> getSaleListCreateUsers(@Param("orgId") Long orgId,
                                               @Param("paramVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = {"a"}, tableColumn = {"source_order_create_by"})
    List<DownListVo> getSaleListCustomers(@Param("orgId") Long orgId,
                                          @Param("paramVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = {"a"}, tableColumn = {"source_order_create_by"})
    List<String> getSaleListCountries(@Param("orgId") Long orgId,
                                      @Param("paramVo") PermissionParamVo permissionParamVo);

    int updateOrderFreezeStatusBySaleId(@Param("saleId") Long saleOrderId, @Param("flag") int flag);

    List<BizClaimAndArrivesInfosForSaleProfitDTO> selectClaimAndArrivesInfosBySaleId(@Param("saleIds") List<Long> saleIds);

    List<BizClaimAndArrivesInfosForSaleProfitDTO> selectReceiptAndArrivesInfosBySaleId(@Param("saleIds") List<Long> saleIds);

    List<BizCollectionRecordTraceVo.CollectionClaimTraceVo> getCollectionClaimTraceVoBySaleOrderId(@Param("orderId") Long orderId,
                                                                                                   @Param("orderType") Integer orderType);

    List<BizCollectionRecordTraceVo.ForeignExchangeToBillTraceVo> getForeignTraceVoBySaleOrderId(@Param("orderId") Long orderId,
                                                                                                 @Param("orderType") Integer orderType);

    List<BizCollectionRecordTraceVo.CollectionTraceVo> getCollectionOrderTraceVoBySaleOrderId(@Param("orderId") Long orderId,
                                                                                              @Param("orderType") Integer orderType);

    long queryCollectedCount(@Param("sourceOrderId") Long sourceOrderId);

    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);

    List<FmsOutputInvoiceReceiveRecordVo> getRelClaimBySaleOrderIds(@Param("saleOrderId") Long saleOrderId, @Param("saleOrderType") Integer saleOrderType);

    List<FmsOutputInvoiceReceiveRecordVo> getRelClaimByOutputInvoices(@Param("pairList")List<FmsOutputInvoice> fmsOutputInvoices);
}

