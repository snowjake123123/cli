package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizSaleOrderPageVo;
import com.huake.erp.business.vo.req.BizSaleProductHistoryReqVo;
import com.huake.erp.business.vo.req.BizSalesReconciliationOtherDetailsReqVo;
import com.huake.erp.business.vo.req.BizSalesReconciliationStatisticsReqVo;
import com.huake.erp.business.vo.resp.BizSaleOrderPageRespVo;
import com.huake.erp.business.vo.resp.BizSalesDirectDeliverySummary;
import com.huake.erp.business.vo.resp.BizSalesReconciliationCollectionDetailRespVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationInvoiceDetailRespVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationOutBoundDetailRespVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationPdUnitPriceVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationStatisticsRespVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.product.vo.resp.ProductSpuListResp;
import com.huake.erp.product.vo.resp.SaleProductListResp;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 销售订单
 *
 * @author heyangyang
 * @version 1.0
 * @since 2023-05-30
 */
@Mapper
public interface BizSaleOrderMapper {
    /**
     * 分页获取销售订单数据
     *
     * @param page      分页数据
     * @param orderPage 查询条件
     * @return 分页后的销售订单
     */
    Page<BizSaleOrderPageRespVo> page(
            @Param("page") Page<BizSaleOrderPageRespVo> page, @Param("sel") BizSaleOrderPageVo orderPage);

    @DataScope(tableAlias = {"base"}, tableColumn = {"create_by"}, isSubLastQuota = true)
    Page<BizSaleOrderPageRespVo> domesticPagePermissionWithCustomerChargeUser(@Param("page") Page<BizSaleOrderPageRespVo> page,
                                                                              @Param("sel") BizSaleOrderPageVo orderPage,
                                                                              @Param("userId") Long userId);

    @DataScope(tableAlias = {"base"}, tableColumn = {"create_by"}, isSubLastQuota = true)
    Page<BizSaleOrderPageRespVo> exportPagePermissionWithCustomerChargeUser(@Param("page") Page<BizSaleOrderPageRespVo> page,
                                                                            @Param("sel") BizSaleOrderPageVo orderPage,
                                                                            @Param("userId") Long userId);

    @DataScope(tableAlias = {"record"}, tableColumn = {"prepared_by"})
    Page<BizSalesReconciliationStatisticsRespVo> salesReconciliation(@Param("reqVo") BizSalesReconciliationStatisticsReqVo reqVo,
                                                                     @Param("page") Page<BizSalesReconciliationStatisticsRespVo> reqPage,
                                                                     @Param("orgId") Long orgId);

    @DataScope(tableAlias = {"record"}, tableColumn = {"prepared_by"})
    List<BizSalesReconciliationStatisticsRespVo> allSalesReconciliation(@Param("reqVo") BizSalesReconciliationStatisticsReqVo reqVo,
                                                                        @Param("orgId") Long orgId);

    /**
     * 出库单（工厂直发产品出库金额查询）
     *
     * @param domesticOrderIds
     * @param exportOrderIds
     * @return
     */
    List<BizSalesDirectDeliverySummary> factoryDirectDeliveryDalculateDirectDeliveryTotalAmount(@Param("domesticOrderIds") List<Long> domesticOrderIds,
                                                                                                @Param("exportOrderIds") List<Long> exportOrderIds);

    List<BizSalesDirectDeliverySummary> unFactoryDirectDeliveryDalculateDirectDeliveryTotalAmount(@Param("domesticOrderIds") List<Long> domesticOrderIds,
                                                                                                  @Param("exportOrderIds") List<Long> exportOrderIds);

    @DataScope(tableAlias = {"record"}, tableColumn = {"user_id"})
    List<SysUser> creators(@Param("orgId") Long orgId,
                           @Param("paramVo") PermissionParamVo paramVo);

    @DataScope(tableAlias = {"record"}, tableColumn = {"prepared_by"})
    List<SysDept> depts(@Param("orgId") Long orgId,
                        @Param("paramVo") PermissionParamVo paramVo);

    Page<BizSalesReconciliationCollectionDetailRespVo> collectionDetail(@Param("page") Page<BizSalesReconciliationCollectionDetailRespVo> reqPage,
                                                                        @Param("reqVo") BizSalesReconciliationOtherDetailsReqVo reqVo);


    List<BizSalesReconciliationCollectionDetailRespVo> collectionDetailList(@Param("record") List<BizSalesReconciliationStatisticsRespVo> allRecord);

    List<BizSalesReconciliationOutBoundDetailRespVo> outBoundDetail(@Param("reqVo") BizSalesReconciliationOtherDetailsReqVo reqVo);

    List<BizSalesReconciliationOutBoundDetailRespVo> outBoundDetailList(@Param("record") List<BizSalesReconciliationStatisticsRespVo> records);

    Page<BizSalesReconciliationInvoiceDetailRespVo> invoiceDetail(@Param("page") Page<BizSalesReconciliationInvoiceDetailRespVo> reqPage,
                                                                  @Param("reqVo") BizSalesReconciliationOtherDetailsReqVo reqVo);

    List<BizSalesReconciliationPdUnitPriceVo> getPdUnitPrice(@Param("orderIds") List<Long> orderIds,
                                                             @Param("pdIds") List<String> pdIds);

    Page<SaleProductListResp> saleHistoryPd(@Param("reqVo") BizSaleProductHistoryReqVo reqVo,
                                            Page<ProductSpuListResp> objectPage);

    List<SaleProductListResp> saleLastPdInfos(@Param("customerId") Long customerId,
                                              @Param("pdIds") List<Long> pdIds,
                                              @Param("sortStr") String sortStr);

    @InterceptorIgnore(tenantLine = "true")
    int countSaleOrder(@Param("customerId") Long customerId);
}
