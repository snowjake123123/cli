package com.huake.erp.fms.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 收票状态枚举
 *
 * @author kimi
 * @since 2023-05-25
 **/
@Getter
public enum FmsReceiptedInvoiceStatusEnum {
    /**
     * 尚未收票。
     */
    NOT_RECEIPTED_INVOICE(1, "未收票", "FmsReceiptedInvoiceStatusEnum.NOT_RECEIPTED_INVOICE"),
    /**
     * 已部分收票。
     */
    PART_RECEIPTED_INVOICE(2, "部分收票", "FmsReceiptedInvoiceStatusEnum.PART_RECEIPTED_INVOICE"),
    /**
     * 已全部收票。
     */
    RECEIPTED_INVOICE(3, "已收票", "FmsReceiptedInvoiceStatusEnum.RECEIPTED_INVOICE"),
    /**
     * 零金额采购订单无需收票。
     */
    NO_RECEIPT_REQUIRED(4, "无需收票", "FmsReceiptedInvoiceStatusEnum.NO_RECEIPT_REQUIRED");

    /**
     * 收票状态编码。
     */
    private final Integer status;
    /**
     * 状态中文描述，保留原有返回语义。
     */
    private final String name;
    /**
     * 状态名称国际化资源键。
     */
    private final String i18nKey;

    FmsReceiptedInvoiceStatusEnum(Integer status, String name, String i18nKey) {
        this.status = status;
        this.name = name;
        this.i18nKey = i18nKey;
    }

    private static final Map<Integer, FmsReceiptedInvoiceStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(FmsReceiptedInvoiceStatusEnum::getStatus,
                    Function.identity()));

    /**
     * 按状态编码取得国际化资源键，未知编码返回空。
     *
     * @param status 收票状态编码
     * @return 国际化资源键
     */
    public static String getI18nKeyByStatus(Integer status) {
        FmsReceiptedInvoiceStatusEnum statusEnum = KEY_MAP.get(status);
        return statusEnum == null ? null : statusEnum.getI18nKey();
    }

    /**
     * @param status 值
     * @return 名称
     */
    public static String getNameByStatus(Integer status) {
        return KEY_MAP.get(status).getName();
    }
}
