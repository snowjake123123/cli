package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.DocumentRepairChange;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 销售退货引用的SKU快照归属证据及完整前像批量CAS。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationSkuSnapshotScopeRepairMapper {
    /**
     * 按本页直接引用ID取完整快照及独立身份旁证。
     *
     * @param ids 本页已限定的快照ID
     * @return 完整原值与归属旁证
     */
    List<Map<String, Object>> snapshots(@Param("ids") List<Long> ids);

    /**
     * 批量取所有已覆盖业务表的反向引用，无法解析父范围时保留空值。
     *
     * @param ids 本页快照ID
     * @return 最多10001行，超限交调用方拒绝
     */
    List<Map<String, Object>> references(@Param("ids") List<Long> ids);

    /**
     * 读取引用表元数据，新增未覆盖的业务表必须先人工评审。
     *
     * @return 含sku_snapshot_id的在线表名
     */
    List<String> referenceTables();

    /**
     * 仅纠正证据一致且原值未变化的快照租户。
     *
     * @param task 操作范围
     * @param rows 去重后的完整前像及目标租户
     * @return 实际修订快照数
     */
    int updateSnapshots(@Param("task") InventoryRepairTask task, @Param("rows") List<DocumentRepairChange> rows);

}
