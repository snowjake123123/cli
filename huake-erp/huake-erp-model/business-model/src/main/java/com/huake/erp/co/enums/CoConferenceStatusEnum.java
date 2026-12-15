package com.huake.erp.co.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Locale;
import java.util.Objects;

/**
 * 会议状态枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@AllArgsConstructor
public enum CoConferenceStatusEnum {

    /**
     * 会议状态枚举类
     */
    NOT_STARTED(0, "未开始", "Not Started"),
    TOWARD(1, "进行中", "In Progress"),
    CLOSED(2, "已结束", "Ended"),
    FILED_UNDER(3, "已归档", "Filed Under"),
    CANCELED(4, "已取消", "Canceled");

    private final Integer val;

    private final String desc;
    private final String descEn;

    /**
     * 根据类型值获取类型名称
     *
     * @param val 类型值
     * @return 类型名称
     */
    public static String getDescByVal(Integer val, Locale locale) {
        String lang = "zh";
        if (Objects.nonNull(locale)) {
            lang = locale.getLanguage();
        }
        for (CoConferenceStatusEnum e : values()) {
            if (e.val.equals(val)) {
                if (lang.equals("en")) {
                    return e.descEn;
                }
                if (lang.equals("zh")) {
                    return e.desc;
                }
            }
        }
        return null;
    }

}
