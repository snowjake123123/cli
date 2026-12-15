package com.huake.erp.product.enums;

import lombok.Getter;

/**
 * 产品条码来源。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
public enum PdBarcodeSourceTypeEnum {
    MANUFACTURER(1, "厂家条码"),
    INTERNAL(2, "系统生成");

    private final Integer value;
    private final String label;

    PdBarcodeSourceTypeEnum(Integer value, String label) {
        this.value = value;
        this.label = label;
    }
}
