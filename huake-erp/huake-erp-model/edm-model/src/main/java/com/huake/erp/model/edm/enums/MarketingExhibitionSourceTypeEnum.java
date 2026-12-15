package com.huake.erp.model.edm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 展会数据来源枚举。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@AllArgsConstructor
public enum MarketingExhibitionSourceTypeEnum {

    USER(1, "用户创建", "marketing.exhibition.source.user"),

    SYSTEM(2, "平台创建", "marketing.exhibition.source.system");

    private final Integer code;

    private final String name;

    private final String i18nKey;

    /**
     * 根据编码获取枚举。
     *
     * @param code 编码
     * @return 数据来源枚举
     */
    public static MarketingExhibitionSourceTypeEnum getByCode(Integer code) {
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
