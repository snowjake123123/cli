package com.huake.erp.product.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 产品枚举
 *
 * @author kimi
 * @since 2024-09-05
 **/
@Getter
@AllArgsConstructor
public enum PdSpuSkuEnum {

    SPU(0, "SPU"),
    SKU(1, "SKU");

    private final Integer type;

    private final String desc;

}
