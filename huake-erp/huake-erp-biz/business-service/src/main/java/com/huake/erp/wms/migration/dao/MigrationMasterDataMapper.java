package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.migration.model.MigrationMasterDataRepairCandidate;
import com.huake.erp.wms.migration.model.MigrationMasterPositionRecord;
import com.huake.erp.wms.migration.model.MigrationMasterSkuRecord;
import com.huake.erp.wms.migration.model.MigrationMasterWarehouseRecord;
import com.huake.erp.wms.migration.model.MigrationScopeRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * ERP 历史迁移主数据只读查询。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationMasterDataMapper {

    /**
     * 查询历史来源实际引用的租户组织。
     */
    List<MigrationScopeRecord> selectMigrationScopes();

    /**
     * 按 SKU 主键游标查询历史动作和余额引用的 SKU 快照。
     *
     * @param lastSkuPdId 上一批最后 SKU ID
     * @param limit       批量大小
     * @return SKU 主数据来源
     */
    List<MigrationMasterSkuRecord> selectMasterSkuRecords(@Param("lastTenantId") Long lastTenantId,
                                                          @Param("lastOrgId") Long lastOrgId,
                                                          @Param("lastSkuPdId") Long lastSkuPdId,
                                                          @Param("limit") Integer limit);

    /**
     * 统计 SKU 主数据候选数量。
     *
     * @return 候选数量
     */
    long countMasterSkuCandidates();

    /**
     * 统计无法闭合产品、SKU 或库存设置的候选数量。
     *
     * @return 未闭合数量
     */
    long countMasterSkuMismatches();

    /**
     * 查询全租户全组织的主数据修复候选。
     *
     * @return 主数据修复候选
     */
    List<MigrationMasterDataRepairCandidate> selectMasterDataRepairCandidates();

    /**
     * 批量补建缺失 SKU 主数据，使用历史 SKU 主键并保持幂等。
     *
     * @param candidates SKU 修复候选
     * @return 写入行数
     */
    int insertRecoveredSkus(@Param("candidates") List<MigrationMasterDataRepairCandidate> candidates);

    /**
     * 批量补建缺失库存设置，使用默认库存检验参数并保持幂等。
     *
     * @param candidates 库存设置修复候选
     * @return 写入行数
     */
    int insertDefaultInventories(@Param("candidates") List<MigrationMasterDataRepairCandidate> candidates);

    /**
     * 按仓库主键游标查询组织全部仓库快照，包含逻辑删除记录。
     *
     * @param lastWarehouseId 上一批最后仓库 ID
     * @param limit           批量大小
     * @return 仓库主数据来源
     */
    List<MigrationMasterWarehouseRecord> selectMasterWarehouseRecords(@Param("lastWarehouseId") Long lastWarehouseId,
                                                                      @Param("limit") Integer limit);

    /**
     * 统计组织全部仓库数量。
     *
     * @return 仓库数量
     */
    long countMasterWarehouses();

    /**
     * 统计字段不完整的仓库数量。
     *
     * @return 未闭合数量
     */
    long countMasterWarehouseMismatches();

    /**
     * 统计尚未生成当前规则条码的仓库数量。
     *
     * @return 待自动补齐条码数量
     */
    long countMasterWarehouseBarcodeMismatches();

    /**
     * 按仓位主键游标查询组织全部仓位及其层级编码。
     *
     * @param lastPositionId 上一批最后仓位 ID
     * @param limit          批量大小
     * @return 仓位主数据来源
     */
    List<MigrationMasterPositionRecord> selectMasterPositionRecords(@Param("lastPositionId") Long lastPositionId,
                                                                    @Param("limit") Integer limit);

    /**
     * 统计组织全部仓位数量。
     *
     * @return 仓位数量
     */
    long countMasterPositions();

    /**
     * 统计无法闭合所属仓库或仓位编码的数量。
     *
     * @return 未闭合数量
     */
    long countMasterPositionMismatches();

    /**
     * 统计尚未生成当前规则条码的仓位数量。
     *
     * @return 待自动补齐条码数量
     */
    long countMasterPositionBarcodeMismatches();
}
