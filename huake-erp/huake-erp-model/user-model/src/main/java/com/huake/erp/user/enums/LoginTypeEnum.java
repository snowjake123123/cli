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
public enum LoginTypeEnum {

    LOGIN(0, "登录"),

    CHECK_LOGIN(1, "检查登录");

    private final Integer value;
    private final String description;

}
