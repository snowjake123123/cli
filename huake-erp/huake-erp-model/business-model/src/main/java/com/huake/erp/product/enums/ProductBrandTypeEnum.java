package com.huake.erp.product.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 产品品牌类型枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-01
 */
@Getter
@AllArgsConstructor
public enum ProductBrandTypeEnum {

    /**
     * 产品品牌类型枚举
     */
    DOMESTIC_AUTONOMY(0, "境内自主"),
    NON_BRAND(1, "无品牌"),
    LICENSE_TO_USE(2, "授权使用"),
    DOMESTIC_ACQUISITION(3, "境内收购"),
    OVERSEAS_LICENSING(4, "境外贴牌生产"),
    OTHER(5, "其他");

    private final Integer code;

    private final String desc;

}
