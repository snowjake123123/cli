package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsConfirmedInvoiceInfo;
import com.huake.erp.fms.entity.FmsInputInvoice;
import com.huake.erp.fms.entity.FmsInputInvoiceOld;
import com.huake.erp.fms.entity.FmsInputInvoiceRelationOrder;
import com.huake.erp.fms.vo.req.FmsInputInvoiceQueryVo;
import com.huake.erp.fms.vo.req.FmsInputRelatedDocsQueryVo;
import com.huake.erp.fms.vo.req.FmsInputRelatedOrderFunnelQueryVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoicePageVo;
import com.huake.erp.fms.vo.resp.FmsInputRelatedDocsEditVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceInfoAmountVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListTypeVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationInvoiceInfoRespVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 进项发票(FmsInputInvoice)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-06-19
 */
@Mapper
public interface FmsInputInvoiceMapper extends BaseMapper<FmsInputInvoice> {

    /**
     * 查询进项发票分页列表
     * orgId 由 service 层塞入 queryReq；数据权限暂未接入，后续接入时参照销项 getInvoicePage
     * 补充 @DataScope 注解并在 XML 末尾追加 ${queryReq.params.dataScope}
     *
     * @param queryReq 筛选条件
     * @param page     分页
     * @return 查询结果
     */
    @DataScope(tableAlias = {"fii", "fii", "fii", "bcu"}, tableColumn = {"rel_order_create_by", "create_by", "receiver_id", "user_id"})
    Page<FmsInputInvoicePageVo> getInvoicePage(@Param("queryReq") FmsInputInvoiceQueryVo queryReq,
                                               Page<FmsInputInvoicePageVo> page);

    /**
     * 制单人列表
     *
      * @param queryReq 查询条件
     * @return 制单人列表
     */
    @DataScope(tableAlias = {"fii", "fii", "fii", "bcu"}, tableColumn = {"rel_order_create_by", "create_by", "receiver_id", "user_id"})
    Page<SysUser> selectCreators(Page<SysUser> page,
                                 @Param("queryReq") FmsInputInvoiceQueryVo queryReq);

    /**
     * 源单币别漏斗
     * @param page
     * @param queryReq
     * @return
     */
    @DataScope(tableAlias = {"fii", "fii", "fii", "bcu"}, tableColumn = {"rel_order_create_by", "create_by", "receiver_id", "user_id"})
    Page<String> selectCurrencies(Page<String> page,
                                  @Param("queryReq") FmsInputInvoiceQueryVo queryReq);

    @DataScope(tableAlias = {"fii", "fii", "fii", "bcu"}, tableColumn = {"rel_order_create_by", "create_by", "receiver_id", "user_id"})
    Page<SysUser> receiverFunnel(Page<SysUser> page, @Param("queryReq") FmsInputInvoiceQueryVo queryReq);

    @DataScope(tableAlias = {"fii", "fii", "fii", "bcu"}, tableColumn = {"rel_order_create_by", "create_by", "receiver_id", "user_id"})
    Page<DownListTypeVo> sourceTypeFunnel(Page<DownListTypeVo> page, @Param("queryReq") FmsInputInvoiceQueryVo queryReq);


    /**
     * 根据发票号查询已核销金额
     *
     * @param invoiceNums
     * @param orgId
     * @param type
     * @return
     */
    List<FmsOutputInvoiceInfoAmountVo> selectTotalWrittenOffAmountWithInvoiceNums(@Param("invoiceNums") List<String> invoiceNums,
                                                                                  @Param("orgId") Long orgId,
                                                                                  @Param("type") Integer type);

    /**
     * 根据发票号查询发票信息
     *
     * @param invoiceNum
     * @param orgId
     * @return
     */
    List<FmsConfirmedInvoiceInfo> selectInvoiceInfo(@Param("invoiceNum") String invoiceNum,
                                                    @Param("orgId") Long orgId);

    @DataScope(tableAlias = "fii", tableColumn = "create_by")
    List<String> selectBusinessPartners(@Param("paramVo") PermissionParamVo permissionParamVo,
                                        @Param("orgId") Long orgId);

    List<FmsInputInvoiceRelationOrder> getCompletedRelationOrders(@Param("ids") List<Long> ids,
                                                                  @Param("orgId") Long orgId);

    List<PurchaseReconciliationInvoiceInfoRespVo> getPurchaseReconciliationInvoiceData(@Param("orderIds") Set<Long> orderIds);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsInputInvoiceOld> getOrdersNoTenant();

    @DataScope(tableAlias = {"fii", "fiiro"}, tableColumn = {"create_by", "source_create_by"})
    boolean isPanoramaPermission(@Param("queryReq") BizOrderPermissionVo permissionVo);

    /**
     * 相关单据-根据业务伙伴查询已生成进项发票的采购订单
     *
     * @param query 查询入参（业务伙伴id、组织id等）
     * @return 相关单据列表
     */
    @DataScope(tableAlias = {"fii", "fii", "fii", "bcu"}, tableColumn = {"rel_order_create_by", "create_by", "receiver_id", "user_id"})
    List<FmsInputRelatedDocsEditVo> selectRelPurchaseOrdersBySupplierId(@Param("query") FmsInputRelatedDocsQueryVo query);

    /**
     * 相关单据-根据承运商查询未生成进项发票的物流结算单
     *
     * @param query 查询入参（业务伙伴id、组织id等）
     * @return 相关单据列表
     */
    @DataScope(tableAlias = {"fii", "fii", "fii", "bcu"}, tableColumn = {"rel_order_create_by", "create_by", "receiver_id", "user_id"})
    List<FmsInputRelatedDocsEditVo> selectRelWmsSettlementsByCarrierId(@Param("query") FmsInputRelatedDocsQueryVo query);

    /**
     * 相关单据-根据收款账户查询未生成进项发票的付款申请单
     *
     * @param query 查询入参（业务伙伴id、组织id等）
     * @return 相关单据列表
     */
    @DataScope(tableAlias = {"fii", "fii", "fii", "bcu"}, tableColumn = {"rel_order_create_by", "create_by", "receiver_id", "user_id"})
    List<FmsInputRelatedDocsEditVo> selectRelPaymentApplyBillsByAccountId(@Param("query") FmsInputRelatedDocsQueryVo query);

    /**
     * 相关单据-根据收款账户名查询未生成进项发票的费用/差旅报销单
     *
     * @param query 查询入参（业务伙伴名称、组织id等）
     * @return 相关单据列表
     */
    @DataScope(tableAlias = {"fii", "fii", "fii", "bcu"}, tableColumn = {"rel_order_create_by", "create_by", "receiver_id", "user_id"})
    List<FmsInputRelatedDocsEditVo> selectRelExpenseAppliesByAccountName(@Param("query") FmsInputRelatedDocsQueryVo query);

    /**
     * 新增收票-供货商下拉列表（逻辑与 getBusinessPartners 供货商部分一致）
     *
     * @param keyword 名称关键字（可空）
     * @param orgId   组织id
     * @return 供货商下拉列表
     */
    Page<DownListVo> selectSupplierDownList(@Param("page") Page<DownListVo> page,
                                            @Param("reqVo") PageVO reqVo,
                                            @Param("orgId") Long orgId);

    /**
     * 新增收票-承运商下拉列表（逻辑与 getBusinessPartners 承运商部分一致）
     *
     * @param keyword 名称关键字（可空）
     * @param orgId   组织id
     * @return 承运商下拉列表
     */
    Page<DownListVo> selectCarrierDownList(@Param("page") Page<DownListVo> page,
                                           @Param("reqVo") PageVO reqVo,
                                           @Param("orgId") Long orgId);

    List<FmsInputRelatedDocsEditVo> serRelatedPurchaseDocs(@Param("relOrderType") Integer relOrderType,
                                                           @Param("invoiceIds") List<Long> invoiceIdList);

    Page<DownListVo> selectOrderCurrencyDownList(Page<DownListVo> page,
                                                 @Param("query") FmsInputRelatedOrderFunnelQueryVo queryVo);

}
