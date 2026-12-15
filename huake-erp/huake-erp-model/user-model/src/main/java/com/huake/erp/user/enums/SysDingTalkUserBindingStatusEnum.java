package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 钉钉用户绑定状态枚举
 *
 * @author lwk
 * @since 2026-07-22
 */
@Getter
@AllArgsConstructor
public enum SysDingTalkUserBindingStatusEnum {

    ACTIVE(1, "有效"),
    REMOTE_INACTIVE(2, "外部成员失效暂停"),
    UNBOUND(3, "已解绑");

    private final Integer value;
    private final String description;
}
