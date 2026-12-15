package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 面谈场景（11 值整体替换，GGXM-2771 重构 B8①）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
public enum HrTalkSceneEnum {

    /**
     * 入职指导
     */
    ONBOARDING_GUIDE(1, "入职指导"),

    /**
     * 试用复盘
     */
    PROBATION_REVIEW(2, "试用复盘"),

    /**
     * 转正面谈
     */
    REGULAR_TALK(3, "转正面谈"),

    /**
     * 绩效面谈
     */
    PERFORMANCE_TALK(4, "绩效面谈"),

    /**
     * 绩改面谈（自动规则禁选，B8②）
     */
    PERFORMANCE_IMPROVE_TALK(5, "绩改面谈"),

    /**
     * 晋升面谈
     */
    PROMOTION_TALK(6, "晋升面谈"),

    /**
     * 调岗面谈
     */
    POST_TRANSFER_TALK(7, "调岗面谈"),

    /**
     * 降职面谈
     */
    DEMOTION_TALK(8, "降职面谈"),

    /**
     * 离职面谈
     */
    RESIGNATION_TALK(9, "离职面谈"),

    /**
     * 合同续约面谈
     */
    CONTRACT_RENEWAL_TALK(10, "合同续约面谈"),

    /**
     * 员工关怀面谈
     */
    EMPLOYEE_CARE_TALK(11, "员工关怀面谈");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrTalkSceneEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    /**
     * 按值查枚举
     *
     * @param val 场景值
     * @return 对应枚举，未匹配返回 null
     */
    public static HrTalkSceneEnum getByVal(Integer val) {
        for (HrTalkSceneEnum scene : values()) {
            if (Objects.equals(scene.getVal(), val)) {
                return scene;
            }
        }
        return null;
    }
}
