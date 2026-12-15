package com.huake.erp.model.edm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 展会届次季节枚举。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@AllArgsConstructor
public enum MarketingExhibitionSeasonEnum {

    SPRING(1, "春季", "marketing.exhibition.season.spring"),

    SUMMER(2, "夏季", "marketing.exhibition.season.summer"),

    AUTUMN(3, "秋季", "marketing.exhibition.season.autumn"),

    WINTER(4, "冬季", "marketing.exhibition.season.winter");

    private final Integer code;

    private final String name;

    private final String i18nKey;

    /**
     * 根据编码获取枚举。
     *
     * @param code 编码
     * @return 季节枚举
     */
    public static MarketingExhibitionSeasonEnum getByCode(Integer code) {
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
