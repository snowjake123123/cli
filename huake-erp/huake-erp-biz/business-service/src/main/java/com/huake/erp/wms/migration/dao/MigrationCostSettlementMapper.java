package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * ERP 历史成本结转事实持久化 Mapper。
 *
 * <p>历史成本结转证据按回放批次跨租户删除和重建，删除条件只依赖 {@code replay_batch_id}，
 * 不能叠加当前登录租户条件，因此整个接口显式豁免租户拦截器；
 * 结转行的归属租户由插入 SQL 显式携带。</p>
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationCostSettlementMapper {

    /**
     * 按 ERP 迁移回放批次删除成本结转证据。
     *
     * @param batchId ERP 迁移批次 ID
     * @return 删除行数
     */
    int deleteByReplayBatchId(@Param("batchId") Long batchId);

    /**
     * 批量幂等保存历史 FIFO/MWAM 结转结果。
     *
     * @param records            成本结果
     * @param batchId            迁移批次 ID
     * @param operatorId         操作人 ID
     * @param selectedCostMethod 组织选中的成本核算方法（COST_CAL_TYPE：true=FIFO/1，否则 MWAM/0）
     * @return 影响行数
     */
    int insertBatch(@Param("records") List<MigrationCostResultDto> records,
                    @Param("batchId") Long batchId,
                    @Param("operatorId") Long operatorId,
                    @Param("selectedCostMethod") Integer selectedCostMethod);
}


