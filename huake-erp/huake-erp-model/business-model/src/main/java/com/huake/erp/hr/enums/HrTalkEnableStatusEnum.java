package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 面谈模板/规则启用状态
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
public enum HrTalkEnableStatusEnum {

    /**
     * 启用
     */
    ENABLED(1, "启用"),

    /**
     * 禁用/停用
     */
    DISABLED(2, "禁用");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrTalkEnableStatusEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    /**
     * 按值查枚举
     *
     * @param val 状态值
     * @return 对应枚举，未匹配返回 null
     */
    public static HrTalkEnableStatusEnum getByVal(Integer val) {
        for (HrTalkEnableStatusEnum status : values()) {
            if (Objects.equals(status.getVal(), val)) {
                return status;
            }
        }
        return null;
    }
}
