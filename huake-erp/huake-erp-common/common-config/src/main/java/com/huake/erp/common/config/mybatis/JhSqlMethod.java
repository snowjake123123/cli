package com.huake.erp.common.config.mybatis;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 全局注入方法枚举
 *
 * @author kimi
 * @since 2023-03-03
 **/
@Getter
@AllArgsConstructor
public enum JhSqlMethod {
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
