package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户状态美爵
 *
 * @author heyangyang
 * @since 2023-11-16
 */
@Getter
@AllArgsConstructor
public enum UserStatusEnum {

    /**
     * 正常用户
     */
    NORMAL(0, "正常"),
    /**
     * 禁用用户
     */
    DISABLED(1, "禁用");

    /**
     * 值
     */
    private final Integer value;

    /**
     * 描述
     */
    private final String desc;

}
