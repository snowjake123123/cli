package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.fms.vo.migration.FmsInvoiceNotificationMigrationBakVo;
import com.huake.erp.fms.vo.migration.FmsInvoiceNotificationProductVo;
import com.huake.erp.fms.vo.migration.FmsInvoiceNotificationRelateVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 开票通知单历史数据迁移(FmsInvoiceNotificationMigration)数据层
 * <p>历史数据迁移涉及跨租户读写（备份表、旧关联表、档案表），查询方法统一忽略租户拦截器；
 * 备份表/旧关联表只读不改，插入仅写新表结构。</p>
 *
 * @author jiangzc
 * @since 2026-09-21
 */
@Mapper
public interface FmsInvoiceNotificationMigrationMapper {

    /**
     * 自动发现最新日期的备份表（跨环境兼容：dev/test 为 bak_20260830，生产为 bak_生产日期）
     *
     * @return 备份表名，不存在返回 null
     */
    @InterceptorIgnore(tenantLine = "true")
    String findLatestBakTable(@Param("tablePrefix") String tablePrefix);

    /**
     * 探测备份表是否存在指定列（区分两代老结构：Gen-1 有 order_code，Gen-2 有 invoice_code）
     */
    @InterceptorIgnore(tenantLine = "true")
    int countColumn(@Param("tableName") String tableName, @Param("columnName") String columnName);

    /**
     * 老版本开票通知单（未完成1/执行中2/已完成3，已作废5不迁移；两代老结构自动兼容）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsInvoiceNotificationMigrationBakVo> getAllNotifications(@Param("bakTable") String bakTable,
                                                                   @Param("gen1") boolean gen1);

    /**
     * 老版本关联单据行（1 行 → 新版本 1 张关联订单卡片）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsInvoiceNotificationRelateVo> getAllRelates();

    /**
     * 老版本收票信息行（方案 A：迁入新卡片「开票明细」）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsInvoiceNotificationProductVo> getAllProducts();

    @InterceptorIgnore(tenantLine = "true")
    List<BizPurchaseOrderBase> getPurchaseOrdersByIds(@Param("orderIds") List<Long> orderIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizPurchaseOrderProduct> getPurchaseOrderProductsByIds(@Param("purchaseIds") List<Long> purchaseIds);

    /**
     * 采购订单费用明细（MP服务查询带租户拦截会漏其他租户的费用，迁移专用忽略租户）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizCost> getPurchaseOrderCostsByIds(@Param("purchaseIds") List<Long> purchaseIds);

    /**
     * 新表已有单据编号（幂等判重：老编号原值迁移作为映射键）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<String> getExistingNotificationCodes();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedNotificationCardDetails();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedNotificationCards();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedNotificationRelCardCosts();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedNotificationRelCardProducts();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedNotificationRelCards();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedNotifications();
}
