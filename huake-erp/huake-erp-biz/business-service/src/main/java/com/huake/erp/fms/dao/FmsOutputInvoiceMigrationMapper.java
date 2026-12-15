package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.fms.entity.FmsInvoicingOrder;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderCost;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderProduct;
import com.huake.erp.fms.vo.migration.FmsOutputInvoiceMigrationBakVo;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 销项发票历史数据迁移(FmsOutputInvoiceMigration)数据层
 * <p>历史数据迁移涉及跨租户读写（备份表、旧关联表、档案表），查询方法统一忽略租户拦截器；
 * 备份表/旧关联表只读不改，插入仅写新表结构。</p>
 *
 * @author jiangzc
 * @since 2026-09-19
 */
@Mapper
public interface FmsOutputInvoiceMigrationMapper {

    /**
     * 历史销项发票全量（备份表）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsOutputInvoiceMigrationBakVo> getAllInvoices();

    /**
     * 旧开票申请单关联订单（applicationId -> 内销订单，旧结构表）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsInvoicingOrder> getAllInvoicingOrders();

    /**
     * 历史开票明细行-产品（invoice_source=49 销项）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsOutputInvoiceRelationOrderProduct> getAllRelationOrderProducts();

    /**
     * 历史开票明细行-费用（invoice_source=49 销项）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsOutputInvoiceRelationOrderCost> getAllRelationOrderCosts();

    /**
     * 内销订单主表（新发票的关联销售订单快照来源）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizDomesticOrderBase> getDomesticOrdersByIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 内销订单产品明细（开票内容块产品快照来源）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizDomesticOrderProduct> getDomesticOrderProductsByIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 内销订单费用明细（MP服务查询带租户拦截会漏其他租户的费用，迁移专用忽略租户）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizCost> getDomesticOrderCostsByIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 发票存根核销明细按订单汇总的实际核销金额（真实生效的开票/核销台账口径，已开票金额唯一来源）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Map<String, Object>> getStubWrittenOffByOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 已完成但无有效核销明细的历史发票清单（审计用：单号+订单，供业务人工核对补核销）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Map<String, Object>> getCompletedInvoicesWithoutStubDetails();

    /**
     * 用户名称字典（历史单据修改人 -> 姓名，用于填充开票人）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Map<String, Object>> getUserNamesByIds(@Param("userIds") List<Long> userIds);

    /**
     * 已有销项发票的订单（幂等判重：新销项发票表无来源标记列，同一订单不重复生成发票）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsOutputInvoice> getInvoicedSaleOrders();

    /**
     * 税率基础资料字典（用于按税率映射 base_data_id）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysBaseDataPageVo> getTaxRateBaseDataList();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedInvoiceCardDetails();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedInvoiceCards();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedRelCardCosts();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedRelCardProducts();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedRelApplies();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedRelCards();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedInvoices();

    /**
     * 备份核销明细表（CREATE LIKE + INSERT 防重，双语句，与进项迁移共用备份表）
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

}
