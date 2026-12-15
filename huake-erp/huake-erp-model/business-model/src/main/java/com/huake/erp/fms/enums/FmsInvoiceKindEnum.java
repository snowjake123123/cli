package com.huake.erp.fms.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 发票存根-发票票种枚举
 *
 * @author kimi
 * @since 2026-06-11
 **/
@Getter
public enum FmsInvoiceKindEnum {
    E_INVOICE(1, "数电发票", "FmsInvoiceKindEnum.E_INVOICE"),
    E_INVOICE_PAPER(2, "数电纸质发票", "FmsInvoiceKindEnum.E_INVOICE_PAPER"),
    VAT_E_SPECIAL(3, "增值税电子专用发票", "FmsInvoiceKindEnum.VAT_E_SPECIAL"),
    VAT_E_NORMAL(4, "增值税电子普通发票", "FmsInvoiceKindEnum.VAT_E_NORMAL"),
    VAT_PAPER_SPECIAL(5, "增值税专用发票", "FmsInvoiceKindEnum.VAT_PAPER_SPECIAL"),
    VAT_PAPER_NORMAL(6, "增值税普通发票", "FmsInvoiceKindEnum.VAT_PAPER_NORMAL"),
    OTHER(7, "其他票据", "FmsInvoiceKindEnum.OTHER");

    private static final Map<Integer, FmsInvoiceKindEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(FmsInvoiceKindEnum::getKind, Function.identity()));
    private final Integer kind;
    private final String name;
    private final String i18nKey;

    FmsInvoiceKindEnum(Integer kind, String name, String i18nKey) {
        this.kind = kind;
        this.name = name;
        this.i18nKey = i18nKey;
    }

    /**
     * @param kind 值
     * @return 名称
     */
    public static String getNameByKind(Integer kind) {
        FmsInvoiceKindEnum e = KEY_MAP.get(kind);
        return e == null ? null : e.getName();
    }

    public static String getI18nKeyByKind(Integer kind) {
        FmsInvoiceKindEnum e = KEY_MAP.get(kind);
        return e == null ? null : e.getI18nKey();
    }
}
