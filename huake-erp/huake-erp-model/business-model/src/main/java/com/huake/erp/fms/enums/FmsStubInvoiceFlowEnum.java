package com.huake.erp.fms.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 发票存根-发票类型枚举（进项/销项/其他）
 *
 * @author kimi
 * @since 2026-06-11
 **/
@Getter
public enum FmsStubInvoiceFlowEnum {

    INPUT_INVOICE(1, "进项发票", "FmsStubInvoiceTypeEnum.INPUT_INVOICE"),
    OUTPUT_INVOICE(2, "销项发票", "FmsStubInvoiceTypeEnum.OUTPUT_INVOICE"),
    OTHER(3, "其他票据", "FmsStubInvoiceTypeEnum.OTHER");

    private static final Map<Integer, FmsStubInvoiceFlowEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(FmsStubInvoiceFlowEnum::getType, Function.identity()));
    private final Integer type;
    private final String name;
    private final String i18nKey;

    FmsStubInvoiceFlowEnum(Integer type, String name, String i18nKey) {
        this.type = type;
        this.name = name;
        this.i18nKey = i18nKey;
    }

    /**
     * @param type 值
     * @return 名称
     */
    public static String getNameByType(Integer type) {
        FmsStubInvoiceFlowEnum e = KEY_MAP.get(type);
        return e == null ? null : e.getName();
    }

    public static String getI18nKeyByType(Integer type) {
        FmsStubInvoiceFlowEnum e = KEY_MAP.get(type);
        return e == null ? null : e.getI18nKey();
    }
}
