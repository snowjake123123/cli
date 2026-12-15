package com.huake.erp.fms.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 发票来源枚举
 *
 * @author kimi
 * @since 2026-06-11
 **/
@Getter
public enum FmsInvoiceSourceEnum {

    ELECTRONIC_INVOICE_PLATFORM(1, "电子发票服务平台", "FmsInvoiceSourceEnum.ELECTRONIC_INVOICE_PLATFORM"),
    VAT_INVOICE_SYSTEM(2, "增值税发票管理系统", "FmsInvoiceSourceEnum.VAT_INVOICE_SYSTEM"),
    OTHER(3, "其他", "FmsInvoiceSourceEnum.OTHER");

    private static final Map<Integer, FmsInvoiceSourceEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(FmsInvoiceSourceEnum::getValue, Function.identity()));
    private final Integer value;
    private final String name;
    private final String i18nKey;

    FmsInvoiceSourceEnum(Integer value, String name, String i18nKey) {
        this.value = value;
        this.name = name;
        this.i18nKey = i18nKey;
    }

    /**
     * @param value 值
     * @return 名称
     */
    public static String getNameByValue(Integer value) {
        FmsInvoiceSourceEnum e = KEY_MAP.get(value);
        return e == null ? null : e.getName();
    }

    public static String getI18nKeyByValue(Integer value) {
        FmsInvoiceSourceEnum e = KEY_MAP.get(value);
        return e == null ? null : e.getI18nKey();
    }
}
