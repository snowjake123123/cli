package com.huake.erp.mail.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 消息处理状态枚举
 *
 * @author 杨海生
 * @since 2025-8-23
 */
@Getter
@AllArgsConstructor
public enum MessageProcessStatusEnum {

    /**
     * 未处理或处理失败，允许处理
     */
    PENDING(0, "未处理"),

    /**
     * 正在处理中，防止重复处理
     */
    PROCESSING(1, "处理中"),

    /**
     * 处理成功完成
     */
    COMPLETED(2, "已完成");

    /**
     * 状态码
     */
    private final int code;

    /**
     * 状态描述
     */
    private final String description;

    /**
     * 根据状态码获取枚举
     *
     * @param code 状态码
     * @return 对应的枚举值
     */
    public static MessageProcessStatusEnum getByCode(int code) {
        for (MessageProcessStatusEnum status : values()) {
            if (status.getCode() == code) {
                return status;
            }
        }
        return PENDING; // 默认返回未处理状态
    }

    /**
     * 判断是否可以处理
     *
     * @param code 状态码
     * @return true-可以处理，false-不可以处理
     */
    public static boolean canProcess(int code) {
        return code == PENDING.getCode();
    }

    /**
     * 判断是否正在处理中
     *
     * @param code 状态码
     * @return true-正在处理中，false-不在处理中
     */
    public static boolean isProcessing(int code) {
        return code == PROCESSING.getCode();
    }

    /**
     * 判断是否已完成
     *
     * @param code 状态码
     * @return true-已完成，false-未完成
     */
    public static boolean isCompleted(int code) {
        return code == COMPLETED.getCode();
    }
}
