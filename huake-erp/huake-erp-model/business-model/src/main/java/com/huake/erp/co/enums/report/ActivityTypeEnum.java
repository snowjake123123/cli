package com.huake.erp.co.enums.report;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 报告动态类型枚举（co_wr_record_activity.activity_type）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Getter
@AllArgsConstructor
public enum ActivityTypeEnum {

    /**
     * 提交
     */
    SUBMIT(1, "提交"),

    /**
     * 撤回
     */
    WITHDRAW(2, "撤回"),

    /**
     * 退回
     */
    RETURN_BACK(3, "退回"),

    /**
     * 审阅
     */
    REVIEW(4, "审阅"),

    /**
     * 已读
     */
    READ(5, "已读"),

    /**
     * 评论
     */
    COMMENT(6, "评论"),

    /**
     * 归档
     */
    ARCHIVE(7, "归档"),

    /**
     * 解除归档
     */
    UNARCHIVE(8, "解除归档");

    /**
     * 动态类型编码
     */
    private final Integer code;

    /**
     * 动态类型名称
     */
    private final String desc;

    /**
     * 按编码解析枚举
     *
     * @param code 动态类型编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static ActivityTypeEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (ActivityTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
