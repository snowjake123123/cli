package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 回收站类型
 *
 * @author heyangyang
 * @since 2023-07-28
 */
@Getter
@AllArgsConstructor
public enum RecycleTypeEnum {

    /**
     * 正常数据
     */
    NORMAL(0, "正常数据"),
    /**
     * 回收站数据
     */
    RECYCLE(1, "回收站数据"),
    /**
     * 回收站数据,不能恢复
     */
    RECYCLE_CANNOT_RECOVER(2, "回收站数据,不能恢复");

    /**
     * 数据类型
     */
    private final Integer type;

    /**
     * 数据描述
     */
    private final String desc;

}
