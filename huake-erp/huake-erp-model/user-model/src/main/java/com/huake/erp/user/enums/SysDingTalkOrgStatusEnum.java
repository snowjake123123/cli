package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 钉钉组织绑定状态枚举
 *
 * @author lwk
 * @since 2026-07-22
 */
@Getter
@AllArgsConstructor
public enum SysDingTalkOrgStatusEnum {

    UNBOUND(1, "未绑定"),
    PENDING_VERIFY(2, "待验证"),
    ACTIVE(3, "生效"),
    CREDENTIAL_INVALID(4, "凭证失效"),
    UNBOUND_MANUAL(5, "手动解绑");

    private final Integer value;
    private final String description;
}
