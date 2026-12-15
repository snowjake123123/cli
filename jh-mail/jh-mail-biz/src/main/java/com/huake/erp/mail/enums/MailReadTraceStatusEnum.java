package com.huake.erp.mail.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 邮件读信追踪状态枚举（对方视角）
 *
 * @author 杨海生
 * @since 2026-01-29
 */
@Getter
@AllArgsConstructor
public enum MailReadTraceStatusEnum {

    /**
     * 对方未读
     */
    UNREAD(0, "对方未读", 60600),

    /**
     * 对方已读
     */
    READ(1, "对方已读", 60601);

    /**
     * 状态码
     */
    @EnumValue
    private final Integer code;

    /**
     * 状态描述（默认值）
     */
    private final String description;

    /**
     * 国际化编码
     */
    private final Integer i18nCode;

    /**
     * 根据状态码获取枚举
     *
     * @param code 状态码
     * @return 对应的枚举值，未找到返回null
     */
    public static MailReadTraceStatusEnum getByCode(Integer code) {
        for (MailReadTraceStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }

    /**
     * 判断是否未读
     */
    public static boolean isUnread(Integer code) {
        return UNREAD.getCode().equals(code);
    }

    /**
     * 判断是否已读
     */
    public static boolean isRead(Integer code) {
        return READ.getCode().equals(code);
    }
}

