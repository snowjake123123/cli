package com.huake.erp.co.enums.report;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 适用范围类型枚举（co_wr_rule_scope.scope_type / co_wr_template_scope.scope_type）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Getter
@AllArgsConstructor
public enum ScopeTypeEnum {

    /**
     * 部门
     */
    DEPT(1, "部门"),

    /**
     * 岗位
     */
    POST(2, "岗位"),

    /**
     * 角色
     */
    ROLE(3, "角色"),

    /**
     * 人员
     */
    USER(4, "人员");

    /**
     * 范围类型编码
     */
    private final Integer code;

    /**
     * 范围类型名称
     */
    private final String desc;

    /**
     * 按编码解析枚举
     *
     * @param code 范围类型编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static ScopeTypeEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (ScopeTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
