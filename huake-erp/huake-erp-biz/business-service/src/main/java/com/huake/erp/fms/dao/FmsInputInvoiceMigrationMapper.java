package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizAfterSalesOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.BizSupplyReturn;
import com.huake.erp.business.entity.BizSaleReturnOrder;
import com.huake.erp.business.entity.BizSaleReturnProductSku;
import com.huake.erp.fms.entity.FmsApplyBillRelationExpense;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.fms.entity.FmsExpenseApplyTravel;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelItem;
import com.huake.erp.fms.entity.FmsInputInvoice;
import com.huake.erp.fms.entity.FmsInputInvoiceRelationOrder;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderCost;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderProduct;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.vo.migration.FmsInputInvoiceMigrationBakVo;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.entity.WmsSettlementRelateOrders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 进项发票历史数据迁移(FmsInputInvoiceMigration)数据层
 * <p>历史数据迁移涉及跨租户读写（备份表、旧关联表、档案表），查询方法统一忽略租户拦截器；
 * 备份表/旧关联表只读不改，插入仅写新表结构。</p>
 *
 * @author jiangzc
 * @since 2026-09-05
 */
@Mapper
public interface FmsInputInvoiceMigrationMapper {

    @InterceptorIgnore(tenantLine = "true")
    List<FmsInputInvoiceRelationOrder> getAllRelationOrders();

    /**
     * 已迁移生成的进项发票关联单据（幂等判重：source=-1 的迁移记录）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsInputInvoice> getMigratedRelOrders();

    @InterceptorIgnore(tenantLine = "true")
    List<FmsInputInvoiceMigrationBakVo> getAllInvoices();

    @InterceptorIgnore(tenantLine = "true")
    List<FmsOutputInvoiceRelationOrderProduct> getAllRelationOrderProducts();

    @InterceptorIgnore(tenantLine = "true")
    List<FmsOutputInvoiceRelationOrderCost> getAllRelationOrderCosts();

    /**
     * 发票存根核销明细按源单汇总的实际核销金额（真实生效的收票/核销台账，已收票金额唯一口径）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Map<String, Object>> getStubWrittenOffByOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 已完成但无有效核销明细的历史进项发票清单（审计用：源单+发票单号，供业务人工核对补核销）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Map<String, Object>> getCompletedInvoicesWithoutStubDetails();

    @InterceptorIgnore(tenantLine = "true")
    List<BizPurchaseOrderBase> getPurchaseOrdersByIds(@Param("orderIds") List<Long> orderIds);

    @InterceptorIgnore(tenantLine = "true")
    List<WmsSettlementBase> getWmsSettlementsByIds(@Param("settlementIds") List<Long> settlementIds);

    @InterceptorIgnore(tenantLine = "true")
    List<WmsSettlementRelateOrders> getSettlementRelateOrdersByIds(@Param("settlementIds") List<Long> settlementIds);

    @InterceptorIgnore(tenantLine = "true")
    List<Long> getTravelItemIdsWithInvoices(@Param("itemIds") List<Long> itemIds, @Param("objType") Integer objType);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsExpenseApply> getExpenseAppliesByIds(@Param("applyIds") List<Long> applyIds);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsPaymentApplyBillBase> getPaymentApplyBillsByIds(@Param("billIds") List<Long> billIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizAfterSalesOrder> getAfterSalesOrdersByIds(@Param("orderIds") List<Long> orderIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizSaleReturnOrder> getSaleReturnOrdersByIds(@Param("orderIds") List<Long> orderIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplyReturn> getReturnOrdersByIds(@Param("orderIds") List<Long> orderIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizPurchaseOrderProduct> getPurchaseOrderProductsByIds(@Param("purchaseIds") List<Long> purchaseIds);

    /**
     * 采购订单费用明细（MP服务查询带租户拦截会漏其他租户的费用，迁移专用忽略租户）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizCost> getPurchaseOrderCostsByIds(@Param("purchaseIds") List<Long> purchaseIds);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsExpenseApplyItem> getExpenseApplyItemsByIds(@Param("applyIds") List<Long> applyIds);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsExpenseApplyTravel> getExpenseApplyTravelsByIds(@Param("applyIds") List<Long> applyIds);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsExpenseApplyTravelItem> getExpenseApplyTravelItemsByIds(@Param("applyIds") List<Long> applyIds);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsApplyBillRelationExpense> getApplyBillRelationExpensesByIds(@Param("billIds") List<Long> billIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizAfterSalesOrderProduct> getAfterSalesOrderProductsByIds(@Param("billIds") List<Long> billIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizSaleReturnProductSku> getSaleReturnProductSkusByIds(@Param("billIds") List<Long> billIds);

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedInvoiceCardDetails();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedInvoiceCards();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedRelCardProducts();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedRelCardCosts();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedRelCards();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedInvoices();

    /**
     * 备份核销明细表（CREATE LIKE + INSERT 防重，双语句）
     * <p>必须忽略 BlockAttack 插件：其按分号拆分多条语句逐条分发，
     * INSERT 语句会进入未被覆写的基类 processInsert 直接抛 UnsupportedOperationException</p>
     */
    @InterceptorIgnore(tenantLine = "true", blockAttack = "true")
    int backupWriteOffDetail();

    @InterceptorIgnore(tenantLine = "true")
    int restoreMisMappedWriteOffSourceInvoiceId();

    @InterceptorIgnore(tenantLine = "true")
    int countRepairableWriteOffDetails();

    @InterceptorIgnore(tenantLine = "true")
    int repairWriteOffSourceInvoiceId();

    @InterceptorIgnore(tenantLine = "true")
    List<SysBaseDataPageVo> getTaxRateBaseDataList();

    /**
     * 用户名称字典（历史单据修改人 -> 姓名，用于填充收票人）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Map<String, Object>> getUserNamesByIds(@Param("userIds") List<Long> userIds);

}
