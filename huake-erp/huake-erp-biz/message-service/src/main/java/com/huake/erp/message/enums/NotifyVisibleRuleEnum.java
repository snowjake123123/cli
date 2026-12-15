package com.huake.erp.message.enums;

import com.huake.erp.security.model.SecurityUserInfo;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.function.Predicate;

/**
 * 通知配置项显示附加条件（菜单权限之外，按角色或租户版本判定），与菜单权限同时满足才显示
 *
 * @author kian
 * @since 2026-10-28
 */
@Getter
@AllArgsConstructor
public enum NotifyVisibleRuleEnum {

    GENERAL_MANAGER("仅组织总经理", SecurityUserInfo::isOrgGeneralManager),
    NOT_BASE_VERSION("基础版租户不显示", user -> !user.isBaseVersion());

    private final String desc;

    private final Predicate<SecurityUserInfo> matcher;

    /**
     * 用户是否满足显示条件：空表示不限；未知条件不显示，避免配置写错时误放开
     *
     * @param rule 条件编码
     * @param user 当前用户
     * @return 是否满足
     */
    public static boolean matches(String rule, SecurityUserInfo user) {
        if (rule == null || rule.isBlank()) {
            return true;
        }
        return Arrays.stream(values())
                .filter(value -> value.name().equals(rule.trim()))
                .findFirst()
                .map(value -> value.matcher.test(user))
                .orElse(false);
    }
}
