package com.huake.erp.risk.config;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 全局注入方法枚举（jh-risk 独立副本，避免依赖 common-config 扫描）
 *
 * @author workbuddy
 * @since 2026-08-10
 */
@Getter
@AllArgsConstructor
public enum RiskJhSqlMethod {
    /**
     * 启用禁用
     */
    ENABLE_OR_DISABLE("enableOrDisable", "根据主键集合启用禁用",
            "<script>\nUPDATE %s %s WHERE %s IN (%s) %s\n</script>"),

    LOGIC_BATCH_DELETE("logicBatchDelete", "根据主键集合逻辑删除",
            "<script>\nUPDATE %s %s WHERE %s IN (%s) %s\n</script>"),

    PHYSICAL_BATCH_DELETE("physicalBatchDelete", "根据主键集合物理删除",
            "<script>\ndelete from %s WHERE %s IN (%s) \n</script>");

    private final String method;
    private final String desc;
    private final String sql;

}