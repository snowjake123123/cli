package com.huake.erp.model.edm.enums.umail;


import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 发送状态枚举
 *
 * @author xiaokang
 * @since 2026-03-27
 */
public enum EdmUmailSendStatusEnum {

    WAIT_SEND(0, "等待发送"),
    WAIT_START_SEND(1, "等待启动发送"),
    SENDING(2, "正在发送"),
    SEND_FINISHED(3, "发送完成"),
    TASK_STOPPED(4, "任务停止"),

    NOT_SEND(-1, "暂不发送"),
    PAUSED(-2, "暂停发送"),
    CANCELED(-3, "取消发送"),
    SEND_ERROR(-4, "发送出错"),
    WAIT_STORAGE_START(-5, "等待入库启动");

    private final int code;
    private final String desc;

    EdmUmailSendStatusEnum(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    // ====== 高效反查（推荐）======
    private static final Map<Integer, EdmUmailSendStatusEnum> CODE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(EdmUmailSendStatusEnum::getCode, e -> e));

    public static EdmUmailSendStatusEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        return CODE_MAP.get(code);
    }

    // ====== 可选：安全获取（带默认值）======
    public static EdmUmailSendStatusEnum getByCodeOrDefault(Integer code, EdmUmailSendStatusEnum defaultEnum) {
        return getByCode(code) == null ? defaultEnum : getByCode(code);
    }

    // ====== 可选：判断是否终态 ======
    public boolean isFinalStatus() {
        return this == SEND_FINISHED
                || this == TASK_STOPPED
                || this == CANCELED
                || this == SEND_ERROR;
    }
}