package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.fms.vo.migration.FmsInvoicingApplicationInfoVo;
import com.huake.erp.fms.vo.migration.FmsInvoicingApplicationMigrationBakVo;
import com.huake.erp.fms.vo.migration.FmsInvoicingApplicationOrderVo;
import com.huake.erp.fms.vo.migration.FmsInvoicingApplicationSourceOrderVo;
import com.huake.erp.fms.vo.migration.FmsInvoicingApplicationSourceProductVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 开票申请单历史数据迁移(FmsInvoicingApplicationMigration)数据层
 * <p>历史数据迁移涉及跨租户读写（备份表、老关联订单表、档案表），查询方法统一忽略租户拦截器；
 * 备份表/老表只读不改，插入仅写新表结构。</p>
 *
 * @author jiangzc
 * @since 2026-09-21
 */
@Mapper
public interface FmsInvoicingApplicationMigrationMapper {

    /**
     * 自动发现最新日期的备份表（跨环境兼容：uat3 为 bak_20260803，dev/test 为 bak_20260819，生产为 bak_生产日期）
     *
     * @return 备份表名，不存在返回 null
     */
    @InterceptorIgnore(tenantLine = "true")
    String findLatestBakTable(@Param("tablePrefix") String tablePrefix);

    /**
     * 备份表发票类型值域（用于判断老字典：历史仅 0/1 两种票种）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Integer> getDistinctInvoiceTypes(@Param("bakTable") String bakTable);

    /**
     * 老版本开票申请单（单据状态=未完成1/执行中2/已完成3 参与迁移，已作废5排除）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsInvoicingApplicationMigrationBakVo> getAllApplications(@Param("bakTable") String bakTable);

    /**
     * 老版本开票信息（1 : 1，C5 按同名字段取数）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsInvoicingApplicationInfoVo> getAllInvoicingInfos();

    /**
     * 老版本关联订单行（1 行 → 新版本 1 张关联订单卡片）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsInvoicingApplicationOrderVo> getAllInvoicingOrders();

    /**
     * 内销订单头（源单，取当前最新版本）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsInvoicingApplicationSourceOrderVo> getDomesticOrdersByIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 出口订单头（源单，取当前最新版本）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsInvoicingApplicationSourceOrderVo> getExportOrdersByIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 内销订单产品明细（源单当前最新版本）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsInvoicingApplicationSourceProductVo> getDomesticOrderProductsByIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 出口订单产品明细（源单当前最新版本）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsInvoicingApplicationSourceProductVo> getExportOrderProductsByIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 源单费用明细（含负数费用按现行开票规则处理，不丢弃）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizCost> getSaleOrderCostsByIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 客户主数据（V5：按老客户编码匹配客户主数据，挂接新单客户 ID）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Map<String, Object>> getCustomersByCodes(@Param("codes") List<String> codes);

    /**
     * 新表已有单据编号（幂等判重：老编号原值迁移作为映射键）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<String> getExistingApplicationCodes();

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedApplicationInvoiceCardDetails(@Param("bakTable") String bakTable);

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedApplicationInvoiceCards(@Param("bakTable") String bakTable);

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedApplicationCardCosts(@Param("bakTable") String bakTable);

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedApplicationCardProducts(@Param("bakTable") String bakTable);

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedApplicationRelationOrderCards(@Param("bakTable") String bakTable);

    @InterceptorIgnore(tenantLine = "true")
    int cleanMigratedApplications(@Param("bakTable") String bakTable);
}
