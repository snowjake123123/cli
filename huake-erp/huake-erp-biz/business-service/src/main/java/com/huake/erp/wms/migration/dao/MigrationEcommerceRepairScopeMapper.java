package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import com.huake.erp.wms.migration.model.MigrationEcommerceAnchorRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 按明确租户组织及游标读取电商修数映射，保留歧义供对象审计。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationEcommerceRepairScopeMapper {
    /**
     * 先数据库分页100条SKU行，再查询产品和出库映射，禁止联查行截断歧义。
     *
     * @param q 任务范围及SKU行游标
     * @return 包含缺失与多值关系的映射行
     */
    List<MigrationEcommerceAnchorRow> selectPageMappings(@Param("q") InventoryRepairBatchReqDto q);

    /**
     * 按WMS给定的有界原冻结身份查询真实冻结生命周期和所有行锚候选。
     *
     * @param q       认证范围
     * @param origins 待核实的原FRZ身份，不允许截断多候选
     * @return 原库冻结、绑定、出库和订单行证据
     */
    List<Map<String, Object>> selectAllocationOrigins(@Param("q") InventoryRepairBatchReqDto q,
                                                      @Param("origins") List<Map<String, Object>> origins);
}
