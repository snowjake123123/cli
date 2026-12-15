package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.migration.model.InventoryRepairScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 全库补修范围发现；只读跨租户查询，不改业务数据。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface HistoricalInventoryRepairScopeMapper {
    /**
     * 使用租户组织二元游标读取实际存在数据的范围。
     *
     * @param afterTenantId 上页最后租户
     * @param afterOrgId    上页最后组织
     * @param pageSize      每页最多一百
     * @return 有序且去重的范围
     */
    List<InventoryRepairScope> selectScopes(@Param("afterTenantId") Long afterTenantId,
                                            @Param("afterOrgId") Long afterOrgId, @Param("pageSize") int pageSize);
}
