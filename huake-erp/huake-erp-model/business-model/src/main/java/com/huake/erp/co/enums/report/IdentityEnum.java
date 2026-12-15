package com.huake.erp.co.enums.report;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 报告收件人身份枚举（co_wr_record_recipient.identity）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Getter
@AllArgsConstructor
public enum IdentityEnum {

    /**
     * 负责审阅
     */
    REVIEWER(1, "负责审阅"),

    /**
     * 接收（汇报链非审阅）
     */
    RECEIVER(2, "接收"),

    /**
     * 抄送
     */
    CC(3, "抄送");

    /**
     * 身份编码
     */
    private final Integer code;

    /**
     * 身份名称
     */
    private final String desc;

    /**
     * 按编码解析枚举
     *
     * @param code 身份编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static IdentityEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (IdentityEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
