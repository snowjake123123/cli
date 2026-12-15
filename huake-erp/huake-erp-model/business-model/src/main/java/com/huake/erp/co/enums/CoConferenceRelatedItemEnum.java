package com.huake.erp.co.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 会议状态枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@AllArgsConstructor
public enum CoConferenceRelatedItemEnum {

    /**
     * 会议状态枚举类
     */
    MEETING_SUMMARY(1, "会议纪要"),
    CONFERENCE_RESOLUTION(2, "会议决议");


    private final Integer val;

    private final String desc;

    /**
     * 根据类型值获取类型名称
     *
     * @param val 类型值
     * @return 类型名称
     */
    public static String getDescByVal(Integer val) {
        for (CoConferenceRelatedItemEnum e : values()) {
            if (e.val.equals(val)) {
                return e.desc;
            }
        }
        return null;
    }

}
