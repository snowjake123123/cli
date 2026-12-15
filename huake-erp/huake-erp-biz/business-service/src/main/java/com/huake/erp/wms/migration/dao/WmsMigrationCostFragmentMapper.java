package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationCostFragment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * ERP 历史迁移成本分片数据访问接口。
 *
 * <p>成本分片归属全局迁移批次（{@code tenant_id=0/org_id=0}），幂等查询和状态更新不能按
 * 当前登录租户过滤，因此整个接口显式豁免租户拦截器。</p>
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface WmsMigrationCostFragmentMapper extends BaseMapper<WmsMigrationCostFragment> {

    /**
     * 按批次、分片类型和分片号查询不可变成本分片。
     *
     * @param migrationBatchId ERP 迁移批次 ID
     * @param fragmentType     分片类型
     * @param fragmentNo       分片号
     * @return 成本分片
     */
    WmsMigrationCostFragment selectByBatchTypeNo(@Param("migrationBatchId") Long migrationBatchId,
                                                 @Param("fragmentType") Integer fragmentType,
                                                 @Param("fragmentNo") Long fragmentNo);

    /**
     * 按批次、分片类型、scope 业务租户/组织和分片号查询不可变成本事实分片。
     *
     * <p>成本事实按 scope 冻结，各 scope 的分片号独立编号，本地固化键必须携带 scope 维度（TX-024）。</p>
     *
     * @param migrationBatchId ERP 迁移批次 ID
     * @param fragmentType     分片类型
     * @param scopeTenantId    scope 业务租户 ID
     * @param scopeOrgId       scope 业务组织 ID
     * @param fragmentNo       分片号
     * @return 成本分片
     */
    WmsMigrationCostFragment selectByBatchTypeNoAndScope(@Param("migrationBatchId") Long migrationBatchId,
                                                         @Param("fragmentType") Integer fragmentType,
                                                         @Param("scopeTenantId") Long scopeTenantId,
                                                         @Param("scopeOrgId") Long scopeOrgId,
                                                         @Param("fragmentNo") Long fragmentNo);

    /**
     * 按稳定操作号查询成本分片，供结果未知恢复复用。
     *
     * @param operationId 稳定操作号
     * @return 成本分片
     */
    WmsMigrationCostFragment selectByOperation(@Param("operationId") String operationId);

    /**
     * 查询批次指定类型的全部成本分片，按分片号稳定排序。
     *
     * @param migrationBatchId ERP 迁移批次 ID
     * @param fragmentType     分片类型
     * @return 成本分片列表
     */
    List<WmsMigrationCostFragment> selectByBatchType(@Param("migrationBatchId") Long migrationBatchId,
                                                     @Param("fragmentType") Integer fragmentType);

    /**
     * 批量插入成本分片。
     *
     * @param fragments 成本分片
     * @return 插入行数
     */
    int insertBatch(@Param("fragments") List<WmsMigrationCostFragment> fragments);
}


