package com.huake.erp.product.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 产品条码码制。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
public enum PdBarcodeSymbologyEnum {
    EAN13(1, "EAN-13"),
    ITF14(2, "ITF-14"),
    CODE128(3, "CODE128");

    /** 条码最大长度，与 pd_sku_barcode.barcode 一致 */
    public static final int MAX_LENGTH = 64;
    private static final int EAN13_LENGTH = 13;
    private static final int ITF14_LENGTH = 14;

    private final Integer value;
    private final String label;

    PdBarcodeSymbologyEnum(Integer value, String label) {
        this.value = value;
        this.label = label;
    }

    public static PdBarcodeSymbologyEnum of(Integer value) {
        return Arrays.stream(values()).filter(item -> item.value.equals(value)).findFirst().orElse(null);
    }

    /**
     * 按条码内容推断码制：13 位数字按 EAN-13，14 位数字按 ITF-14，其他按 CODE128。用于没有让人选码制的场景（导入）。
     *
     * @param barcode 条码（已去首尾空格）
     * @return 码制
     */
    public static PdBarcodeSymbologyEnum infer(String barcode) {
        if (barcode != null && barcode.chars().allMatch(Character::isDigit)) {
            if (barcode.length() == EAN13_LENGTH) {
                return EAN13;
            }
            if (barcode.length() == ITF14_LENGTH) {
                return ITF14;
            }
        }
        return CODE128;
    }

    /**
     * 条码是否符合本码制：EAN-13、ITF-14 校验位数和 GTIN 校验位；CODE128 为 1～64 位可见 ASCII 字符。
     *
     * @param barcode 条码（已去首尾空格）
     * @return 是否符合
     */
    public boolean accepts(String barcode) {
        if (barcode == null || barcode.isEmpty() || barcode.length() > MAX_LENGTH) {
            return false;
        }
        if (this == CODE128) {
            return barcode.chars().allMatch(c -> c >= 0x20 && c <= 0x7e);
        }
        int length = this == EAN13 ? EAN13_LENGTH : ITF14_LENGTH;
        return barcode.length() == length && barcode.chars().allMatch(Character::isDigit) && checkGtin(barcode);
    }

    private static boolean checkGtin(String value) {
        int sum = 0;
        for (int i = value.length() - 2, pos = 0; i >= 0; i--, pos++) {
            sum += (value.charAt(i) - '0') * (pos % 2 == 0 ? 3 : 1);
        }
        return (10 - sum % 10) % 10 == value.charAt(value.length() - 1) - '0';
    }
}
