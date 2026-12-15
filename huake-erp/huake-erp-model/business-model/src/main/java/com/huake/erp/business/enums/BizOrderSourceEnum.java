package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 单据状态
 *
 * @author heyangyang
 * @since 2023-03-16
 */
@Getter
@AllArgsConstructor
public enum BizOrderSourceEnum {

    /**
     * 新建
     */
    CREATE(0, "新建"),
    /**
     * 生成
     */
    GENERATE(1, "生成"),
    /**
     * 导入
     */
    IMPORT(2, "导入");


    /**
     * 来源信息
     */
    private final Integer value;

    /**
     * 来源描述
     */
    private final String desc;

}
