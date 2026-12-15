package com.huake.erp.co.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 会议生成的日程内容枚举常量
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-04-11
 */
@Getter
@AllArgsConstructor
public enum CoConferenceScheduleContentEnum {

    /**
     * 会议生成的日程内容枚举常量
     */
    SAVE_AND_NOTIFY(1, "您有一个{0}的会议待参加，会议主题为【{1}】{2}"),
    /**
     * 补救文案
     */
    REMEDIAL_COPY(2, "您有一个今天开始的会议待参加，会议主题为【{1}】{2}");

    private final Integer val;

    private final String desc;

    /**
     * 根据类型值获取类型名称
     *
     * @param val 类型值
     * @return 类型名称
     */
    public static String getDescByVal(Integer val) {
        for (CoConferenceScheduleContentEnum e : values()) {
            if (e.val.equals(val)) {
                return e.desc;
            }
        }
        return null;
    }

}
