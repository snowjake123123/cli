package com.huake.erp.model.edm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 展会届次合作方类型枚举。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@AllArgsConstructor
public enum MarketingExhibitionPartnerTypeEnum {

    ORGANIZER(1, "主办方", "marketing.exhibition.partner.organizer"),

    UNDERTAKER(2, "承办方", "marketing.exhibition.partner.undertaker");

    private final Integer code;

    private final String name;

    private final String i18nKey;

    /**
     * 根据编码获取枚举。
     *
     * @param code 编码
     * @return 合作方类型枚举
     */
    public static MarketingExhibitionPartnerTypeEnum getByCode(Integer code) {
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
