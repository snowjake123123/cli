package com.huake.erp.product.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * 产品指导价枚举
 *
 * @author kimi
 * @since 2023-02-09
 **/
@Getter
@AllArgsConstructor
public enum PdPriceTypeEnum {
    SAMPLE_PRICE(0, "样品价格"),
    SMALL_LOT_PRICE(1, "小批量价"),
    BULK_PRICE(2, "大批量价");
    private final Integer value;
    private final String priceType;

    /**
     * 根据值获取类型
     *
     * @return 类型
     */
    public static String getByValue(Integer value) {
        for (PdPriceTypeEnum code : values()) {
            if (Objects.equals(value, code.getValue())) {
                return code.getPriceType();
            }
        }
        return null;
    }

    /**
     * 根据类型获取值
     *
     * @param priceType priceType
     * @return 类型
     */
    public static Integer getByPriceType(String priceType) {
        for (PdPriceTypeEnum code : values()) {
            if (Objects.equals(priceType, code.getPriceType())) {
                return code.getValue();
            }
        }
        return null;
    }

}
