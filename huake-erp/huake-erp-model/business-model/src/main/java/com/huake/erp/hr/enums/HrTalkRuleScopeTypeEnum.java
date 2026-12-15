package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 面谈规则适用范围类型（单选 4 类型，GGXM-2771 重构 B7，"指定员工"移除）
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
public enum HrTalkRuleScopeTypeEnum {

    /**
     * 全部员工（单选范围类型之一，不落 scope 行）
     */
    ALL_EMPLOYEE(1, "全部员工"),

    /**
     * 指定部门（员工所属任一部门命中即匹配，B7）
     */
    DEPT(2, "指定部门"),

    /**
     * 指定岗位（员工岗位命中任一已选岗位即匹配）
     */
    POST(3, "指定岗位"),

    /**
     * 指定员工类型（8 值：全职/兼职/实习/劳务派遣/外包/退休返聘/顾问/其他，命中任一即匹配）
     */
    EMPLOYEE_TYPE(4, "指定员工类型");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrTalkRuleScopeTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    /**
     * 按值查枚举
     *
     * @param val 范围类型值
     * @return 对应枚举，未匹配返回 null
     */
    public static HrTalkRuleScopeTypeEnum getByVal(Integer val) {
        for (HrTalkRuleScopeTypeEnum type : values()) {
            if (Objects.equals(type.getVal(), val)) {
                return type;
            }
        }
        return null;
    }
}
