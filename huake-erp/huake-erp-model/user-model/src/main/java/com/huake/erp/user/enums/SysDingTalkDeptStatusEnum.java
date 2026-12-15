package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 钉钉部门快照状态枚举
 *
 * @author lwk
 * @since 2026-07-22
 */
@Getter
@AllArgsConstructor
public enum SysDingTalkDeptStatusEnum {

    ACTIVE(1, "有效"),
    INACTIVE(2, "失效");

    private final Integer value;
    private final String description;
}
