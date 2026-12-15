package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 职级通道标记枚举
 *
 * @author lwk
 * @since 2026-06-24
 */
@Getter
public enum HrGradeChannelCategoryEnum {

    PROFESSIONAL(1, "专业类", "P"),
    MANAGEMENT(2, "管理类", "M"),
    TECHNICAL(3, "技术类", "T"),
    PARTNER(4, "合伙类", "H");

    private final Integer value;
    private final String desc;
    /** 通道代码（channel_mark），与预置职级通道表 m_grade_channel.channel_mark 对应 */
    private final String mark;

    HrGradeChannelCategoryEnum(Integer value, String desc, String mark) {
        this.value = value;
        this.desc = desc;
        this.mark = mark;
    }

    public static HrGradeChannelCategoryEnum getChannelCategoryByValue(Integer value) {
        if (value == null) {
            return null;
        }
        for (HrGradeChannelCategoryEnum e : HrGradeChannelCategoryEnum.values()) {
            if (e.getValue().equals(value)) {
                return e;
            }
        }
        return null;
    }

    /**
     * 按通道代码查询通道类别，用于预置职级通道初始化（m_grade_channel 无 channel_category 字段）
     *
     * @param mark 通道代码：P-专业类 M-管理类 T-技术类 H-合伙类
     * @return 匹配的枚举；mark 为空或不存在匹配时返回 null
     */
    public static HrGradeChannelCategoryEnum getByMark(String mark) {
        if (mark == null) {
            return null;
        }
        for (HrGradeChannelCategoryEnum e : HrGradeChannelCategoryEnum.values()) {
            if (e.getMark().equals(mark)) {
                return e;
            }
        }
        return null;
    }
}
