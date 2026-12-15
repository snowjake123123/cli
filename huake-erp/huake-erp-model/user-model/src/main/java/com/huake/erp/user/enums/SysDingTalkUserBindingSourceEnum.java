package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 钉钉用户绑定来源枚举
 *
 * @author lwk
 * @since 2026-07-22
 */
@Getter
@AllArgsConstructor
public enum SysDingTalkUserBindingSourceEnum {

    ADMIN_MANUAL(1, "管理员手工"),
    AUTO_MATCH(2, "自动匹配");

    private final Integer value;
    private final String description;
}
