package com.huake.erp.system.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.entity.SysWarehousePositionBarcode;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 仓库/仓位位置条码 Mapper。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Mapper
public interface SysWarehousePositionBarcodeMapper extends JhBaseMapper<SysWarehousePositionBarcode> {

    /**
     * 查询历史迁移条码补齐范围内的全部仓库，包含逻辑删除记录。
     *
     * @return 全租户仓库
     */
    List<SysWarehouse> selectAllWarehousesForMigrationBackfill();

    /**
     * 历史迁移废弃时物理清空全部位置条码（全租户口径）。
     * <p>条码行租户字段必填，SQL 按全租户范围条件覆盖全部行（与 selectAllWarehousesForMigrationBackfill 同款）。</p>
     *
     * @return 删除行数
     */
    int physicalDeleteAllForMigrationDiscard();

    /**
     * 批量同步条码状态，并在复用历史条码时绑定到当前对象 ID。
     *
     * @param records 条码恢复记录
     * @param orgId   当前组织 ID
     * @param updateBy 更新人 ID
     * @return 实际更新数量
     */
    int batchSyncStateAndRebind(@Param("records") List<SysWarehousePositionBarcode> records,
                                @Param("orgId") Long orgId,
                                @Param("updateBy") Long updateBy);
}
