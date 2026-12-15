package com.huake.erp.model.edm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 展会纠错邮件发送状态枚举。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@AllArgsConstructor
public enum MarketingExhibitionCorrectionMailStatusEnum {

    WAIT_SEND(1, "待发送", "marketing.exhibition.correction.mail.wait_send"),

    SENT(2, "已发送", "marketing.exhibition.correction.mail.sent"),

    FAILED(3, "发送失败", "marketing.exhibition.correction.mail.failed");

    private final Integer code;

    private final String name;

    private final String i18nKey;

    /**
     * 根据编码获取枚举。
     *
     * @param code 编码
     * @return 纠错邮件发送状态枚举
     */
    public static MarketingExhibitionCorrectionMailStatusEnum getByCode(Integer code) {
        return Arrays.stream(values()).filter(item -> item.getCode().equals(code)).findFirst().orElse(null);
    }

    /**
     * 判断编码是否存在。
     *
     * @param code 编码
     * @return true：存在
     */
    public static boolean contains(Integer code) {
        return getByCode(code) != null;
    }
}
