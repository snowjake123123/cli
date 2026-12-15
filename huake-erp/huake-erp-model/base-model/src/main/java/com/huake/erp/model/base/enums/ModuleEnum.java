package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 系统模块枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-01
 */
@Getter
@AllArgsConstructor
public enum ModuleEnum {

    /**
     * 模块
     */
    SUPPLIER("GHS", "bp_category", 0),
    CARRIER("CYS", "bp_category", 1),
    DEALINGS("WLDW", "bp_category", 2),
    PRODUCT("CPDA", "pd_category", null);

    private final String prefix;

    private final String tableName;

    private final Integer objType;

}
