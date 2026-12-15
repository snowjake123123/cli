package com.huake.erp.mail.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 邮件读信状态枚举
 *
 * @author 杨海生
 * @since 2026-01-29
 */
@Getter
@AllArgsConstructor
public enum ReadStatusEnum {

    /**
     * 未读
     */
    UNREAD(1, "未读"),

    /**
     * 部分已读
     */
    PARTIAL_READ(2, "部分已读"),

    /**
     * 全部已读
     */
    ALL_READ(3, "全部已读"),

    /**
     * 已读
     */
    READ(4, "已读");

    /**
     * 状态码
     */
    private final Integer code;

    /**
     * 状态描述
     */
    private final String description;

    /**
     * 根据状态码获取枚举
     *
     * @param code 状态码
     * @return 对应的枚举值，未找到返回null
     */
    public static ReadStatusEnum getByCode(Integer code) {
        for (ReadStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }

    /**
     * 判断是否未读
     *
     * @param code 状态码
     * @return true-未读，false-已读
     */
    public static boolean isUnread(Integer code) {
        return UNREAD.getCode().equals(code);
    }

    /**
     * 判断是否全部已读
     *
     * @param code 状态码
     * @return true-全部已读，false-未全部已读
     */
    public static boolean isAllRead(Integer code) {
        return ALL_READ.getCode().equals(code);
    }
}
