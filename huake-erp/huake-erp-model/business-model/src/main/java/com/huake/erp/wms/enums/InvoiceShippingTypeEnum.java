package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 发货类型枚举
 *
 * @author heyangyang
 * @since 2024-07-06
 */
@Getter
@AllArgsConstructor
public enum InvoiceShippingTypeEnum {

    /**
     * 工厂直接发货。
     */
    FACTORY_DIRECT(1, "工厂直发", "InvoiceShippingTypeEnum.FACTORY_DIRECT"),

    /**
     * 非工厂直接发货。
     */
    NOT_FACTORY_DIRECT(2, "非工厂直发", "InvoiceShippingTypeEnum.NOT_FACTORY_DIRECT"),

    /**
     * 多单合并发货。
     */
    MERGE(3, "合并发货", "InvoiceShippingTypeEnum.MERGE"),

    /**
     * 单独发货。
     */
    NOT_MERGE(4, "非合并发货", "InvoiceShippingTypeEnum.NOT_MERGE");

    /**
     * 发货类型编码，保持现有 1～4 的取值。
     */
    private final Integer value;

    /**
     * 中文说明，供现有调用方兼容使用。
     */
    private final String desc;

    /**
     * 发货类型共享国际化资源键。
     */
    private final String i18nKey;
}
