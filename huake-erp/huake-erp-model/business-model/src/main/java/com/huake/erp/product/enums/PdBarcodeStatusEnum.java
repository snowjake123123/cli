package com.huake.erp.product.enums;

import lombok.Getter;

/**
 * 产品条码状态。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
public enum PdBarcodeStatusEnum {
    ENABLED(0, "启用"),
    DISABLED(1, "停用");

    private final Integer value;
    private final String label;

    PdBarcodeStatusEnum(Integer value, String label) {
        this.value = value;
        this.label = label;
    }
}
