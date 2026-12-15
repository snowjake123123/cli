package com.huake.erp.model.edm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 展会纠错类型枚举。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@AllArgsConstructor
public enum MarketingExhibitionCorrectionErrorTypeEnum {

    NAME(1, "展会名称错误", "marketing.exhibition.correction.error.name"),

    TIME(2, "展会时间错误", "marketing.exhibition.correction.error.time"),

    LOCATION(3, "展会地点错误", "marketing.exhibition.correction.error.location"),

    ORGANIZER(4, "主办方信息错误", "marketing.exhibition.correction.error.organizer"),

    PROVIDER(5, "服务方信息错误", "marketing.exhibition.correction.error.provider"),

    CONTACT(6, "联系方式错误", "marketing.exhibition.correction.error.contact"),

    OTHER(7, "其他错误", "marketing.exhibition.correction.error.other");

    private final Integer code;

    private final String name;

    private final String i18nKey;

    /**
     * 根据编码获取枚举。
     *
     * @param code 编码
     * @return 纠错类型枚举
     */
    public static MarketingExhibitionCorrectionErrorTypeEnum getByCode(Integer code) {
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
