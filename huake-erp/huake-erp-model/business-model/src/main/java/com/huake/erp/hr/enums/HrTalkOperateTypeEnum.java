package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 面谈任务操作记录类型（GGXM-2771 重构 R-08）
 *
 * <p>i18nKey 复用通用 OperateTypeEnum 既有资源键（enum_zh/en.properties），避免重复维护。
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
public enum HrTalkOperateTypeEnum {

    /**
     * 新增（手动新增或自动生成）
     */
    ADD(1, "新增", "OperateTypeEnum.ADD"),

    /**
     * 修改（基本信息/记录/参与人/附件/关联项/高风险/需签字/状态变化；取消与驳回原因入操作原因）
     */
    UPDATE(2, "修改", "OperateTypeEnum.EDIT"),

    /**
     * 删除（物理删除留痕）
     */
    DELETE(3, "删除", "OperateTypeEnum.DEL");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    /**
     * 国际化资源键（复用通用操作类型键）
     */
    private final String i18nKey;

    HrTalkOperateTypeEnum(Integer val, String desc, String i18nKey) {
        this.val = val;
        this.desc = desc;
        this.i18nKey = i18nKey;
    }

    /**
     * 按值查枚举
     *
     * @param val 操作类型值
     * @return 对应枚举，未匹配返回 null
     */
    public static HrTalkOperateTypeEnum getByVal(Integer val) {
        for (HrTalkOperateTypeEnum type : values()) {
            if (Objects.equals(type.getVal(), val)) {
                return type;
            }
        }
        return null;
    }
}
