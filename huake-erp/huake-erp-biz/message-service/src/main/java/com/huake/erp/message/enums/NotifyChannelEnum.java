package com.huake.erp.message.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * 消息提醒渠道
 *
 * @author kian
 * @since 2026-10-27
 */
@Getter
@AllArgsConstructor
public enum NotifyChannelEnum {

    POPUP("系统弹窗"),
    APP("手机推送"),
    EMAIL("邮件（预留）");

    private final String desc;

    /**
     * 一期“接收提醒”开关同时控制的渠道；后续按渠道拆分开关时直接复用已存数据
     */
    public static final List<NotifyChannelEnum> REMIND_CHANNELS = List.of(POPUP, APP);
}
