package com.huake.erp.product.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author heyangyang
 * @since 2023-02-08
 */
@Getter
@AllArgsConstructor
public enum ProductTypeEnum {

    ON_SALE(0, "在售产品"),
    OFF_SHELF(1, "下架产品"),
    RECYCLE_BIN(2, "回收站产品");

    /**
     * 产品在售状态
     */
    private final Integer type;

    /**
     * 产品描述
     */
    private final String desc;


    /**
     * 根据类型获取详情
     *
     * @param type 类型
     * @return 详情
     */
    public static String getDescByTypeValue(Integer type) {
        for (ProductTypeEnum codes : values()) {
            if (codes.type.equals(type)) {
                return codes.desc;
            }
        }
        return null;
    }
}
