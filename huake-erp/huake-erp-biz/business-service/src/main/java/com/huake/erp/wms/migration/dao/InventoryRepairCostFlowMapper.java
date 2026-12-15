package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 成本移交的负向证明查询；仅由原根认证和编排锁内调用。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface InventoryRepairCostFlowMapper {
    /**
     * 核对旧根从未创建过成本后继，包含终态和逻辑删除记录。
     *
     * @param rootId 原库存根
     * @return 所有关联成本子任务或阶段九及之后记录数
     */
    long tailTasks(@Param("rootId") Long rootId);

    /**
     * 不以意图已确认或逻辑删除排除已经产生过的成本执行事实。
     *
     * @param rootId 原库存根
     * @return 全状态成本意图数
     */
    long intents(@Param("rootId") Long rootId);
}
