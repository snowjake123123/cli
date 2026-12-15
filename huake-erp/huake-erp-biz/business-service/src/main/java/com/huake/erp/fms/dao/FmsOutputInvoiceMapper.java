package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.fms.vo.req.FmsInvoiceStubSelectQueryVo;
import com.huake.erp.fms.vo.req.FmsOutputInvoiceQueryVo;
import com.huake.erp.fms.vo.req.FmsOutputRelatedSaleOrderFunnelQueryVo;
import com.huake.erp.fms.vo.req.FmsOutputRelatedSaleOrderQueryVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceInfoAmountVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoicePageVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceRelationOrder;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceViewBaseVo;
import com.huake.erp.fms.vo.resp.FmsOutputRelatedDocsEditVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 销项发票(FmsOutputInvoice)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-06-15
 */
@Mapper
public interface FmsOutputInvoiceMapper extends BaseMapper<FmsOutputInvoice> {

    /**
     * 查询报关合同分页列表
     *
     * @param queryReq 筛选条件
     * @param page     分页
     * @return 查询结果
     */
    @DataScope(tableAlias = {"foi", "foi", "ccu"}, tableColumn = {"invoice_by", "sale_order_create_by", "user_id"})
    Page<FmsOutputInvoicePageVo> getInvoicePage(@Param("queryReq") FmsOutputInvoiceQueryVo queryReq,
                                                Page<FmsOutputInvoicePageVo> page);


    @DataScope(tableAlias = {"foi", "foi", "ccu"}, tableColumn = {"invoice_by", "sale_order_create_by", "user_id"})
    Page<SysUser> selectCreators(Page<SysUser> page, @Param("queryReq") FmsOutputInvoiceQueryVo queryReq);

    @DataScope(tableAlias = {"foi", "foi", "ccu"}, tableColumn = {"invoice_by", "sale_order_create_by", "user_id"})
    Page<DownListVo> selectCustomers(Page<DownListVo> page, @Param("queryReq") FmsOutputInvoiceQueryVo queryReq);

    @DataScope(tableAlias = {"foi", "foi", "ccu"}, tableColumn = {"invoice_by", "sale_order_create_by", "user_id"})
    Page<String> selectCurrencies(Page<String> page, @Param("queryReq") FmsOutputInvoiceQueryVo queryReq);


    /**
     * 制单人列表
     *
     * @param queryReq 权限控制
     * @return 制单人列表
     */
    @DataScope(tableAlias = {"foi", "foi", "ccu"}, tableColumn = {"invoice_by", "sale_order_create_by", "user_id"})
    Page<DownListVo> selectInvoiceBy(Page<DownListVo> page, @Param("queryReq") FmsOutputInvoiceQueryVo queryReq);

    /**
     * 已核销发票总金额
     *
     * @param invoiceNums 发票号
     * @param orgId       机构id
     * @return 已核销发票总金额
     */
    List<FmsOutputInvoiceInfoAmountVo> selectTotalWrittenOffAmountWithInvoiceNums(@Param("invoiceNums") List<Long> invoiceNums,
                                                                                  @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsOutputInvoiceRelationOrder> getRelatedOrdersNoTenant();

    @InterceptorIgnore(tenantLine = "true")
    List<FmsOutputInvoice> getOrderNoTenant();

    List<Long> queryByOrderIdList(@Param("orderIdList") List<Long> orderIdList);

    @DataScope(tableAlias = {"foi", "fia"}, tableColumn = {"create_by", "create_by"})
    boolean isPanoramaPermission(@Param("queryReq") BizOrderPermissionVo permissionVo);

    FmsOutputInvoiceViewBaseVo getViewBaseInfo(@Param("invoiceId") Long invoiceId, @Param("orgId") Long orgId);

    List<FmsOutputRelatedDocsEditVo> selectRelOrdersByCustomerId(@Param("query") FmsOutputRelatedSaleOrderQueryVo query);

    Page<DownListVo> selectOrderCurrencyDownList(Page<DownListVo> page,
                                                 @Param("query") FmsOutputRelatedSaleOrderFunnelQueryVo queryVo);

    Page<String> allInvoiceStubDrawerFunnelList(Page<String> page, @Param("query") FmsInvoiceStubSelectQueryVo queryVo);

    Page<String> allInvoiceStubSellerFunnelList(Page<String> page, @Param("query") FmsInvoiceStubSelectQueryVo queryVo);

    Page<String> allInvoiceStubBuyerFunnelList(Page<String> page, @Param("query") FmsInvoiceStubSelectQueryVo queryVo);
}
