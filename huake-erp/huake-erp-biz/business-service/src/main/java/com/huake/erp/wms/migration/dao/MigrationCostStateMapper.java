package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.migration.model.MigrationCostStateRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * ERP 历史成本终态批量物化映射。
 *
 * <p>成本终态按回放结果跨租户幂等物化，归属租户由行数据显式携带，
 * 与当前登录租户无关，因此整个接口显式豁免租户拦截器。</p>
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationCostStateMapper {

    /**
     * 批量幂等写入成本池。
     */
    int upsertPools(@Param("rows") List<MigrationCostStateRow> rows);

    /**
     * 批量幂等写入 FIFO 成本层。
     */
    int upsertLayers(@Param("rows") List<MigrationCostStateRow> rows);

    /**
     * 批量幂等写入会计期间。
     */
    int upsertPeriods(@Param("rows") List<MigrationCostStateRow> rows);

    /**
     * 批量幂等写入成本游标。
     */
    int upsertCursors(@Param("rows") List<MigrationCostStateRow> rows);

    /**
     * 按 SKU 集合批量查询公共成本层（直发专项出库成本层修复专用，跨租户）。
     *
     * <p>不限定仓库类型与批次（批次匹配由服务侧按"层批次为空或等于归属批次"内存判定），
     * 供修复服务一次加载后内存推进拆分，避免逐归属循环查库。</p>
     *
     * @param skuPdIds SKU 产品 ID 集合
     * @return 公共成本层（余量大于零）
     */
    List<MigrationCostStateRow> selectPublicLayersBySkus(@Param("skuPdIds") Collection<Long> skuPdIds);

    /**
     * 按 SKU 集合批量查询专项成本层（直发专项出库成本层修复专用，跨租户）。
     *
     * <p>不限定批次与订单维度（维度匹配由服务侧内存判定），供幂等校验一次加载。</p>
     *
     * @param skuPdIds SKU 产品 ID 集合
     * @return 专项成本层（含余量为零行，供完整维度核对）
     */
    List<MigrationCostStateRow> selectSpecialLayersBySkus(@Param("skuPdIds") Collection<Long> skuPdIds);

    /**
     * 按 SKU 集合批量查询公共与专项成本池（直发专项出库成本层修复专用，跨租户）。
     *
     * @param skuPdIds SKU 产品 ID 集合
     * @return 成本池（scope=0 与 scope=1，FIFO 与 MWAM）
     */
    List<MigrationCostStateRow> selectPoolsBySkus(@Param("skuPdIds") Collection<Long> skuPdIds);

    /**
     * 查询卡在出库成本结转的 Saga 实例（直发专项出库成本层修复专用，跨租户）。
     *
     * <p>口径：非终态（0 执行中/2 待修复/5 结果未知/6 冲突/7 关键事实修复）且最近错误
     * 为成本结转不足的实例——这些出库事实已发生、重试结转时要消耗专项层，其
     * old_state_payload 的 expectedLines 携带精确的卡住数量，供需求补差解析。</p>
     *
     * @return 行：id/payload（old_state_payload）
     */
    List<Map<String, Object>> selectStuckCostSettlementSagas();
}


