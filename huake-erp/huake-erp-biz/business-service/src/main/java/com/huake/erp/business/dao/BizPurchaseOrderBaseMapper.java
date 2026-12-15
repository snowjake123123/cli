package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.cancel.BizOrderCancelFlowRel;
import com.huake.erp.business.vo.req.BizPurchaseOrderReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquirySheetQueryVo;
import com.huake.erp.business.vo.resp.BizPurchaseGeneratePaymentRespVo;
import com.huake.erp.business.vo.resp.BizPurchaseInfosForSaleProfitDTO;
import com.huake.erp.business.vo.resp.BizPurchaseOrderListVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderPageVo;
import com.huake.erp.business.vo.resp.trace.BizPurchaseEntryTraceVo;
import com.huake.erp.common.vo.BizSaleDirectShipmentsVo;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.req.FmsInputRelOrderPageVo;
import com.huake.erp.fms.vo.req.FmsInvNotifySelBillReqVo;
import com.huake.erp.fms.vo.req.FmsOtherReceiptChoiceBillPageVo;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.FmsInputRelOrderPageRespVo;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptChoiceBillRespVo;
import com.huake.erp.fms.vo.resp.FmsPurchaseListRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DoubleLongVO;
import com.huake.erp.model.base.vo.DownListTypeVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.report.vo.req.purchase.PurchaseExecutionAnalysisReportReqVo;
import com.huake.erp.report.vo.req.purchase.PurchaseOrderAnalysisReportReqVo;
import com.huake.erp.report.vo.req.purchase.PurchaseReconciliationReportReqVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseAnalysisOrderTypeDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseOrderAnalysisReportTotalRespVO;
import com.huake.erp.report.vo.resp.purchase.PurchaseOrderStatusDetailRespRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseOrderStatusPercentRespRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchasePayStatusDetailRespRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchasePayStatusPercentRespRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchasePdCategoryDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchasePdCategoryPercentRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseSupplierAnalysisRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseSupplierAnalysisTotalRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseSupplierProcurementReportParam;
import com.huake.erp.report.vo.resp.purchase.PurchaseSupplierProcurementRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierAfterSalesDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierInquiryDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierInquiryKindRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierOrderDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierOverviewRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierProductDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierSummaryRespVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.vo.req.WmsOutboundSaleSupplyInfoVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-14
 */
@Mapper
public interface BizPurchaseOrderBaseMapper extends BaseMapper<BizPurchaseOrderBase> {

    /**
     * 查询采购订单列表
     *
     * @param page  分页模型
     * @param reqVo 查询条件对象
     * @return 采购订单列表
     */
    @AccessControl
    Page<BizPurchaseOrderListVo> findList(Page<BizPurchaseOrderListVo> page,
                                          @Param("reqVo") BizPurchaseOrderReqVo reqVo);

    /**
     * 查询采购订单子单列表
     *
     * @param orderIds 父采购订单ids
     * @return 子单列表
     */
    List<BizPurchaseOrderPageVo> querySubOrderByParentOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 获取所有制单人信息
     *
     * @param permissionParam 数据权限范围参数
     * @return 制单人信息
     */
    @AccessControl
    List<SysDept> getDepts(@Param("reqVo") BizPurchaseOrderReqVo permissionParam);

    /**
     * 获取所有制单人信息
     *
     * @param permissionParam 数据权限范围参数
     * @return 制单人信息
     */
    @AccessControl
    List<SysUser> getPreparedBy(@Param("reqVo") BizPurchaseOrderReqVo permissionParam);

    /**
     * 获取所有创建人信息
     *
     * @param permissionParam 数据权限范围参数
     * @return 创建人信息
     */
    @AccessControl
    List<SysUser> getFounder(@Param("reqVo") BizPurchaseOrderReqVo permissionParam);

    /**
     * 获取所有协作人信息
     *
     * @param permissionParam 数据权限范围参数
     * @return 协作人信息
     */
    @AccessControl
    List<SysUser> getCooperation(@Param("reqVo") BizPurchaseOrderReqVo permissionParam);

    @AccessControl
    Page<SysUser> follower(@Param("reqVo") BizPurchaseOrderReqVo permissionParam,
                           @Param("page") Page<SysUser> page);

    /**
     * 获取所有供货商分管人信息
     *
     * @param permissionParam 数据权限范围参数
     * @return 供货商分管人信息
     */
    @AccessControl
    List<SysUser> getSupplierChargeUser(@Param("reqVo") BizPurchaseOrderReqVo permissionParam);


    /**
     * 获取生成付款申请单的采购订单部分信息
     *
     * @param ids 采购订单ids
     * @return 采购订单信息
     */
    List<BizPurchaseGeneratePaymentRespVo> listPurchaseGeneratePayment(@Param("ids") List<Long> ids);

    /**
     * 根据母单id获取子单部分信息
     *
     * @param ids 母单id
     * @return 采购订单信息
     */
    List<BizPurchaseGeneratePaymentRespVo> listPurchaseGeneratePaymentByMasterIds(@Param("ids") List<Long> ids);

    /**
     * 根据采购订单查询采购单id
     *
     * @param orderSelVo 采购订单查询条件
     * @return 采购单id集合
     */
    @AccessControl
    List<Long> listPurchaseBySelVo(@Param("reqVo") BizPurchaseOrderReqVo orderSelVo);

    List<WmsOutboundSaleSupplyInfoVo> findPurchasePdInfosBySaleIds(@Param("saleIds") List<Long> saleIds,
                                                                   @Param("pdIds") List<Long> pdIds);

    DownListVo getBpIdByOrderId(@Param("moduleId") Long moduleId);

    String getRelationSupplierName(@Param("id") Long id);

    List<Long> listSupplierIdsByPurchaseIds(@Param("relationIds") List<Long> relationIds);

    /**
     * 清除提交时间
     */
    void clearSubmitDate(@Param("orderId") Long id);

    List<BizPurchaseInfosForSaleProfitDTO> selectSupplierBySaleIds(@Param("orderIds") List<Long> saleIds);

    List<BizPurchaseInfosForSaleProfitDTO> selectSupplierCostsBySaleIds(@Param("orderIds") List<Long> saleIds);

    /**
     * 批量修改取消作废后的单据状态
     *
     * @param cancelFlowRelList 作废前状态对象
     */
    int updateBatchStatus(@Param("cancelFlowRelList") List<BizOrderCancelFlowRel> cancelFlowRelList);

    /**
     * 根据源单id查询对应采购订单和入库单信息
     *
     * @param sourceOrderIds 来源单据 ID 集合
     * @return #{@link List<BizPurchaseEntryTraceVo>}
     */
    List<BizPurchaseEntryTraceVo> getPurchaseEntriesBySourceOrderIds(@Param("sourceOrderIds") List<Long> sourceOrderIds);

    List<BizPurchaseOrderBase> getPurchaseAnalysisOrderData(@Param("reqVo") PurchaseOrderAnalysisReportReqVo reqVo);

    Page<PurchaseAnalysisOrderTypeDetailRespVo> listOrderTypeDetail(Page<PurchaseAnalysisOrderTypeDetailRespVo> page,
                                                                    @Param("reqVo") PurchaseOrderAnalysisReportReqVo reqVo);

    List<DownListVo> funnelCreateBy(@Param("reqVo") PurchaseOrderAnalysisReportReqVo reqVo);

    List<DownListVo> funnelDept(@Param("orgId") Long orgId);

    List<BizSaleDirectShipmentsVo> querySalesOrderDirectInfo(@Param("saleIds") Set<Long> saleIds);

    @DataScope(tableAlias = "bpob", tableColumn = "prepared_by")
    Page<PurchaseReconciliationDetailRespVo> getPurchaseReconciliationOrderData(Page<PurchaseReconciliationDetailRespVo> page,
                                                                                @Param("reqVo") PurchaseReconciliationReportReqVo reqVo);

    @DataScope(tableAlias = "bpob", tableColumn = "prepared_by")
    @AccessControl
    List<PurchaseReconciliationDetailRespVo> getPurchaseReconciliationOrderData(@Param("reqVo") PurchaseReconciliationReportReqVo reqVo);

    @DataScope(tableAlias = "bpob", tableColumn = "prepared_by")
    List<DownListVo> getPurchaseReconciliationOrderCreator(@Param("orgId") Long orgId, @Param("reqVo") PermissionParamVo paramVo);

    @DataScope(tableAlias = "bpob", tableColumn = "prepared_by")
    List<DeptIdName> getPurchaseReconciliationOrderDeptInfo(@Param("orgId") Long orgId, @Param("reqVo") PermissionParamVo paramVo);

    @DataScope(tableAlias = "bpob", tableColumn = "prepared_by")
    Page<PurchaseSupplierProcurementRespVo> reportList(Page<PurchaseSupplierProcurementReportParam> page,
                                                       @Param("reqVo") PurchaseSupplierProcurementReportParam param);

    /**
     * 供货商汇总分页，三类业务先聚合后关联。
     *
     * @param page  数据库分页参数
     * @param param 已由后端覆盖组织、用户和数据范围的条件
     * @param query 原采购询价团队权限上下文
     * @return 供货商汇总分页，三类业务先聚合后关联结果
     */
    Page<SupplierSummaryRespVo> supplierSummaryList(
            Page<PurchaseSupplierProcurementReportParam> page,
            @Param("reqVo") PurchaseSupplierProcurementReportParam param,
            @Param("query") InqPurInquirySheetQueryVo query);

    /**
     * 采购产品按编码归并分页。
     *
     * @param page  数据库分页参数
     * @param param 已由后端覆盖组织、用户和数据范围的条件
     * @return 采购产品按编码归并分页结果
     */
    Page<SupplierProductDetailRespVo> supplierProductDetailList(
            Page<PurchaseSupplierProcurementReportParam> page,
            @Param("reqVo") PurchaseSupplierProcurementReportParam param);

    /**
     * 采购主单与售后单直接聚合。
     *
     * @param param 已由后端覆盖组织、用户和数据范围的条件
     * @return 采购主单与售后单直接聚合结果
     */
    PurchaseSupplierAnalysisTotalRespVo getSupplierAnalysisTotal(
            @Param("reqVo") PurchaseSupplierProcurementReportParam param);

    /**
     * 供货商摘要复用汇总数据集。
     *
     * @param param 已由后端覆盖组织、用户和数据范围的条件
     * @param query 原采购询价团队权限上下文
     * @return 供货商摘要复用汇总数据集结果
     */
    SupplierOverviewRespVo supplierOverview(
            @Param("reqVo") PurchaseSupplierProcurementReportParam param,
            @Param("query") InqPurInquirySheetQueryVo query);

    /**
     * 有效采购订单一单一行。
     *
     * @param page  数据库分页参数
     * @param param 已由后端覆盖组织、用户和数据范围的条件
     * @return 有效采购订单一单一行结果
     */
    Page<SupplierOrderDetailRespVo> supplierOrderDetail(
            Page<PurchaseSupplierProcurementReportParam> page,
            @Param("reqVo") PurchaseSupplierProcurementReportParam param);

    /**
     * 当前可见询价报价记录一条一行。
     *
     * @param page  数据库分页参数
     * @param param 已由后端覆盖组织、用户和数据范围的条件
     * @param query 原采购询价团队权限上下文
     * @return 当前可见询价报价记录一条一行结果
     */
    Page<SupplierInquiryDetailRespVo> supplierInquiryDetail(
            Page<PurchaseSupplierProcurementReportParam> page,
            @Param("reqVo") PurchaseSupplierProcurementReportParam param,
            @Param("query") InqPurInquirySheetQueryVo query);

    /**
     * 询价产品按编码归并分页。
     *
     * @param page  数据库分页参数
     * @param param 已由后端覆盖组织、用户和数据范围的条件
     * @param query 原采购询价团队权限上下文
     * @return 询价产品按编码归并分页结果
     */
    Page<SupplierInquiryKindRespVo> supplierInquiryProductDetail(
            Page<PurchaseSupplierProcurementReportParam> page,
            @Param("reqVo") PurchaseSupplierProcurementReportParam param,
            @Param("query") InqPurInquirySheetQueryVo query);

    /**
     * 售后SKU产品记录分页。
     *
     * @param page  数据库分页参数
     * @param param 已由后端覆盖组织、用户和数据范围的条件
     * @return 售后SKU产品记录分页结果
     */
    Page<SupplierAfterSalesDetailRespVo> supplierAfterSalesDetail(
            Page<PurchaseSupplierProcurementReportParam> page,
            @Param("reqVo") PurchaseSupplierProcurementReportParam param);

    /**
     * 供货商启用的全部默认业务联系人。
     *
     * @param param 已由后端覆盖组织、用户和数据范围的条件
     * @return 供货商启用的全部默认业务联系人结果
     */
    List<String> supplierBusinessContacts(
            @Param("reqVo") PurchaseSupplierProcurementReportParam param);

    @DataScope(tableAlias = "b", tableColumn = "prepared_by")
    Page<DownListVo> groupPdNameList(Page<PurchaseSupplierProcurementReportParam> page, @Param("reqVo") PurchaseSupplierProcurementReportParam param);

    @DataScope(tableAlias = "b", tableColumn = "prepared_by")
    Page<DownListVo> supplierList(Page<PurchaseSupplierProcurementReportParam> page, @Param("reqVo") PurchaseSupplierProcurementReportParam param);

    @DataScope(tableAlias = "b", tableColumn = "prepared_by")
    List<DownListVo> groupPdNameList(@Param("reqVo") PurchaseSupplierProcurementReportParam param);

    @DataScope(tableAlias = "b", tableColumn = "prepared_by")
    List<DownListVo> supplierList(@Param("reqVo") PurchaseSupplierProcurementReportParam param);

    @DataScope(tableAlias = "b", tableColumn = "prepared_by")
    Page<DownListVo> groupPdModelList(Page<PurchaseSupplierProcurementReportParam> page, @Param("reqVo") PurchaseSupplierProcurementReportParam param);

    @DataScope(tableAlias = "bpob", tableColumn = "prepared_by")
    List<PurchaseSupplierAnalysisRespVo> groupOrdersByMonthList(@Param("reqVo") PurchaseSupplierProcurementReportParam param);

    List<BizPurchaseOrderBase> getPurchaseExecutionAnalysisOrderData(@Param("reqVo") PurchaseExecutionAnalysisReportReqVo reqVo);

    List<PurchasePdCategoryPercentRespVo> getPurchaseExecutionByPdCategory(@Param("reqVo") PurchaseExecutionAnalysisReportReqVo reqVo);

    List<PurchaseOrderStatusPercentRespRespVo> getPurchaseExecutionByOrderStatus(@Param("reqVo") PurchaseExecutionAnalysisReportReqVo reqVo);

    List<PurchasePayStatusPercentRespRespVo> getPurchaseExecutionByPayStatus(@Param("reqVo") PurchaseExecutionAnalysisReportReqVo reqVo);

    Set<String> getAllPurchasePdCategory(@Param("reqVo") PurchaseExecutionAnalysisReportReqVo reqVo);

    List<PurchasePdCategoryDetailRespVo> getPurchasePdCategoryDetail(@Param("reqVo") PurchaseExecutionAnalysisReportReqVo reqVo);

    Page<PurchaseOrderStatusDetailRespRespVo> getPurchaseOrderStatusDetail(Page<PurchaseExecutionAnalysisReportReqVo> page,
                                                                           @Param("reqVo") PurchaseExecutionAnalysisReportReqVo reqVo);

    Page<PurchasePayStatusDetailRespRespVo> getPurchasePayStatusDetail(Page<PurchaseExecutionAnalysisReportReqVo> page,
                                                                       @Param("reqVo") PurchaseExecutionAnalysisReportReqVo reqVo);

    List<DoubleLongVO> queryFactoryShipmentsByOrderIds(@Param("orderIds") List<Long> orderIds);

    List<DownListVo> queryInventoryReminderByOrderIds(@Param("orderIds") List<Long> orderIds);

    PurchaseOrderAnalysisReportTotalRespVO getPurchaseOrderAnalysisReportTotal(@Param("reqVo") PurchaseOrderAnalysisReportReqVo reqVo);

    @AccessControl
    Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page,
                                                  @Param("reqVO") FmsApplyBillSelectBillReqVO reqVO);

    /**
     * 查询当前用户权限范围内采购订单关联的来源销售订单id
     *
     * @param reqVO         选单查询参数（权限字段由切面填充）
     * @param saleOrderType 来源销售订单类型
     * @return 来源销售订单id集合
     */
    @AccessControl
    List<Long> listPermittedSourceSaleOrderIds(@Param("reqVO") FmsApplyBillSelectBillReqVO reqVO,
                                               @Param("saleOrderType") Integer saleOrderType);

    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);

    @AccessControl
    Page<BizPurchaseOrderListVo> findListByBillType(Page<BizPurchaseOrderListVo> page,
                                                    @Param("reqVo") BizPurchaseOrderReqVo orderReqVo);

    @AccessControl
    Page<FmsOtherReceiptChoiceBillRespVo> choiceBillOtherReceipt(Page<FmsOtherReceiptChoiceBillRespVo> page,
                                                                 @Param("reqVO") FmsOtherReceiptChoiceBillPageVo pageVo);

    void physicsDeleteBatchIds(@Param("purchaseIds") List<Long> purchaseIds);

    @AccessControl
    Page<FmsInputRelOrderPageRespVo> selectPurchaseOrderForInputInvoice(Page<FmsInputRelOrderPageRespVo> page,
                                                                        @Param("reqVo") FmsInputRelOrderPageVo pageVo);

    @AccessControl
    Page<SysUser> selectPurchaseOrderCreatorForInputInvoice(Page<SysUser> page, @Param("reqVo") FmsInputRelOrderPageVo pageVo);

    List<DownListTypeVo> getSourceSaleOrderDeclareCustom(@Param("purchaseIds") List<Long> purchaseIds);

    @AccessControl
    Page<FmsPurchaseListRespVo> selectPurchaseOrderForInvoiceNotification(Page<FmsPurchaseListRespVo> page,
                                                                          @Param("reqVo") FmsInvNotifySelBillReqVo reqVo);
    @AccessControl
    Page<SysUser> selectPurchaseOrderCreatorForInvoiceNotification(Page<SysUser> page,
                                                                   @Param("reqVo") FmsInvNotifySelBillReqVo reqVo);
}
