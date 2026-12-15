package com.huake.erp.fms.customs.enums;

import lombok.Getter;

/**
 * 电子报关单匹配状态。
 */
@Getter
public enum CustomsMatchStatusEnum {
    /**
     * 未找到可完成配单的商品行。
     */
    UNMATCHED(0),
    /**
     * 至少一行商品完成配单，但未全部完成。
     */
    PARTIAL(1),
    /**
     * 全部商品行均完成配单。
     */
    COMPLETE(2);

    private final int value;

    CustomsMatchStatusEnum(int value) {
        this.value = value;
    }
}
