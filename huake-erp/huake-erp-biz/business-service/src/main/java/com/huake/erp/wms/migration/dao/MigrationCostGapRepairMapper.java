package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.migration.model.MigrationCostGapRepairRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 迁移专项成本缺口修复专用数据访问（TX-175）：在 TX-162 修复通道外独立补建
 * "归属批次为真实批次、公共层为空批次"场景缺失的专项成本层/池，不触碰
 * MigrationCostStateMapper 与原修复服务。
 *
 * <p>与 TX-162 通道的三点差异：公共层货源允许空批次兜底（精确批次优先）、
 * 专项层幂等口径按归属维度全批次聚合（兼容 TX-162 已补建的空批次专项层）、
 * upsert 层行写入 system_batch_no（补齐幂等破洞）。</p>
 *
 * <p>类级豁免租户行级拦截器，跨租户跨组织处理，行数据显式携带租户组织。</p>
 *
 * @author kimi0614
 * @since 2026-10-14
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationCostGapRepairMapper {

    /**
     * 按归属维度查询全部专项成本层（不限批次，幂等口径兼容空批次与真实批次）。
     *
     * @param skuPdId         SKU 产品 ID
     * @param warehouseType   仓库类型
     * @param ownerBillType   归属订单类型
     * @param ownerBillId     归属订单 ID
     * @param ownerBillLineId 归属订单产品行 ID
     * @return 专项成本层
     */
    List<MigrationCostGapRepairRow> selectSpecialLayersByDimension(@Param("skuPdId") Long skuPdId,
                                                                   @Param("warehouseType") Integer warehouseType,
                                                                   @Param("ownerBillType") Integer ownerBillType,
                                                                   @Param("ownerBillId") Long ownerBillId,
                                                                   @Param("ownerBillLineId") Long ownerBillLineId);

    /**
     * 查询公共成本层货源：归属批次精确匹配优先，空批次（迁移建层）兜底。
     *
     * @param skuPdId       SKU 产品 ID
     * @param warehouseType 仓库类型
     * @param systemBatchNo 归属系统批次号
     * @return 公共成本层（FIFO，余量大于零，精确批次在前）
     */
    List<MigrationCostGapRepairRow> selectPublicLayersWithFallback(@Param("skuPdId") Long skuPdId,
                                                                   @Param("warehouseType") Integer warehouseType,
                                                                   @Param("systemBatchNo") String systemBatchNo);

    /**
     * 按维度查询成本池（公共/专项共用，FIFO 与 MWAM 各一行）。
     *
     * @param skuPdId         SKU 产品 ID
     * @param warehouseType   仓库类型
     * @param costScopeType   成本范围维度
     * @param ownerBillType   归属订单类型
     * @param ownerBillId     归属订单 ID
     * @param ownerBillLineId 归属订单产品行 ID
     * @return 命中的成本池
     */
    List<MigrationCostGapRepairRow> selectPoolsForGapRepair(@Param("skuPdId") Long skuPdId,
                                                            @Param("warehouseType") Integer warehouseType,
                                                            @Param("costScopeType") Integer costScopeType,
                                                            @Param("ownerBillType") Integer ownerBillType,
                                                            @Param("ownerBillId") Long ownerBillId,
                                                            @Param("ownerBillLineId") Long ownerBillLineId);

    /**
     * 批量幂等写入成本层（含 system_batch_no）。
     *
     * @param rows 层行
     * @return 影响行数
     */
    int upsertGapLayers(@Param("rows") List<MigrationCostGapRepairRow> rows);

    /**
     * 批量幂等写入成本池。
     *
     * @param rows 池行
     * @return 影响行数
     */
    int upsertGapPools(@Param("rows") List<MigrationCostGapRepairRow> rows);
}
