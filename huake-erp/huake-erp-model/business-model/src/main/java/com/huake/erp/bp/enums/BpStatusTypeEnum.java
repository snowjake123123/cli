package com.huake.erp.bp.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 业务伙伴档案状态枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-31
 */
@Getter
@AllArgsConstructor
public enum BpStatusTypeEnum {

    /**
     * 档案状态
     */
    ENABLE(0, "启用"),
    DISABLE(1, "禁用"),
    RECYCLE_BIN(2, "回收站");


    private final Integer val;

    private final String desc;


}
