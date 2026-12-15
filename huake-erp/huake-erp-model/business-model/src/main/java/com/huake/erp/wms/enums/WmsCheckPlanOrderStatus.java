package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 库存盘点计划单生成状态枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Getter
@AllArgsConstructor
public enum WmsCheckPlanOrderStatus {

    NOT_GENERATE(1, "未生成"),

    GENERATED(2, "已生成");

    /**
     * 采购类型
     */
    private final Integer val;
    /**
     * 类型名称
     */
    private final String desc;


}
