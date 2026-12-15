package com.huake.erp.fms.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 发票类型枚举:  1-数电发票，2-数电纸质发票, 3-增值税电子专用发票, 4-增值税电子普通发票, 5-增值税专用发票, 6-增值税普通发票, 7-其他票据
 *
 * @author kimi
 * @since 2023-05-25
 **/
@Getter
public enum FmsInvoiceTypeEnum {

    DIGITAL_ELECTRONIC_INVOICE(1, "数电发票"),
    DIGITAL_PAPER_INVOICE(2, "数电纸质发票"),
    VAT_E_SPECIAL_INVOICE(3, "增值税电子专用发票"),
    VAT_E_NORMAL_INVOICE(4, "增值税电子普通发票"),
    VAT_SPECIAL_INVOICE(5, "增值税专用发票"),
    VAT_NORMAL_INVOICE(6, "增值税普通发票"),
    OTHER_BILLS(7, "其他票据");


    private final Integer type;
    private final String name;

    FmsInvoiceTypeEnum(Integer type, String name) {
        this.type = type;
        this.name = name;
    }

    private static final Map<Integer, FmsInvoiceTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(FmsInvoiceTypeEnum::getType, Function.identity()));

    public static FmsInvoiceTypeEnum getByType(Integer type) {
        if (type == null) {
            // 默认返回数电发票
            return DIGITAL_ELECTRONIC_INVOICE;
        }
        for (FmsInvoiceTypeEnum item : values()) {
            if (item.getType().equals(type)) {
                return item;
            }
        }
        return DIGITAL_ELECTRONIC_INVOICE;
    }

    /**
     * @param type 值
     * @return 名称
     */
    public static String getNameByType(Integer type) {
        return KEY_MAP.get(type).getName();
    }
}
