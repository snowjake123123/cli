package com.huake.erp.co.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 仅会议关联、取消关联操作判断类型使用枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-04-07
 */
@Getter
@AllArgsConstructor
public enum CoConferenceRelevanceTypeEnum {

    /**
     * 关联文件类型
     */
    MEETING(0, "会议"),
    SUMMARY_RESOLUTION(1, "纪要、决议、复盘"),
    TASK(2, "任务"),
    PLAN(3, "计划"),
    OBJ(4, "目标"),
    FILE(5, "附件");


    private final Integer val;

    private final String desc;

    /**
     * 根据类型值获取类型名称
     *
     * @param val 类型值
     * @return 类型名称
     */
    public static String getDescByVal(Integer val) {
        for (CoConferenceRelevanceTypeEnum e : values()) {
            if (e.val.equals(val)) {
                return e.desc;
            }
        }
        return null;
    }


}
