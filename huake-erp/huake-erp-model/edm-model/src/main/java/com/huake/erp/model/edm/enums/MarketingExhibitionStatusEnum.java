package com.huake.erp.model.edm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 展会状态枚举。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Getter
@AllArgsConstructor
public enum MarketingExhibitionStatusEnum {

    NOT_STARTED(1, "未开始", "marketing.exhibition.status.not_started"),

    ONGOING(2, "进行中", "marketing.exhibition.status.ongoing"),

    PENDING(3, "待确认", "marketing.exhibition.status.pending"),

    ENDED(4, "已结束", "marketing.exhibition.status.ended");

    private final Integer code;

    private final String name;

    private final String i18nKey;

    /**
     * 根据编码获取枚举。
     *
     * @param code 编码
     * @return 展会状态枚举
     */
    public static MarketingExhibitionStatusEnum getByCode(Integer code) {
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
