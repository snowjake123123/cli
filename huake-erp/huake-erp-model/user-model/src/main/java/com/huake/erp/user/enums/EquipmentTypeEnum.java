package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 按钮类型
 *
 * @author wangkai
 * @since 2023-10-09
 */

@Getter
@AllArgsConstructor
public enum EquipmentTypeEnum {

    PC(0, "(Pc)"),

    MOBILE(1, "(Mobile)");

    private final Integer value;
    private final String description;

}
