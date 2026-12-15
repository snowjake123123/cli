package com.huake.erp.message.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户消息偏好键，只存与默认值不同的设置
 *
 * @author kian
 * @since 2026-10-27
 */
@Getter
@AllArgsConstructor
public enum MessagePreferenceEnum {

    SHOW_UNREAD_BADGE("true", "页眉是否显示未读数字");

    private final String defaultValue;
    private final String desc;
}
