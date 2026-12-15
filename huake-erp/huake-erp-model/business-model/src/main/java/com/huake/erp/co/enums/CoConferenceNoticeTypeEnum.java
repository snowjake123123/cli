package com.huake.erp.co.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 会议通知类型枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-04-01
 */
@Getter
@AllArgsConstructor
public enum CoConferenceNoticeTypeEnum {

    /**
     * 会议状态枚举类
     */
    NOT_NOTIFIED(0, "未通知"),
    HAVE_NOTIFIED(1, "已通知");


    private final Integer val;

    private final String desc;

    /**
     * 根据类型值获取类型名称
     *
     * @param val 类型值
     * @return 类型名称
     */
    public static String getDescByVal(Integer val) {
        for (CoConferenceNoticeTypeEnum e : values()) {
            if (e.val.equals(val)) {
                return e.desc;
            }
        }
        return null;
    }

}
