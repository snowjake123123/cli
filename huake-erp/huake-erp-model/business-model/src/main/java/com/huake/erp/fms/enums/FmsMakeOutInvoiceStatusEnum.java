package com.huake.erp.fms.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 开票状态枚举
 *
 * @author kimi
 * @since 2023-05-25
 **/
@Getter
public enum FmsMakeOutInvoiceStatusEnum {
    NOT_MAKE_OUT_INVOICE(1, "未开票"),
    PART_MAKE_OUT_INVOICE(2, "部分开票"),
    MAKE_OUT_INVOICE(3, "已开票");
    private final Integer status;
    private final String name;

    FmsMakeOutInvoiceStatusEnum(Integer status, String name) {
        this.status = status;
        this.name = name;
    }

    private static final Map<Integer, FmsMakeOutInvoiceStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(FmsMakeOutInvoiceStatusEnum::getStatus,
                    Function.identity()));

    /**
     * @param status 值
     * @return 名称
     */
    public static String getNameByStatus(Integer status) {
        return KEY_MAP.get(status).getName();
    }
}
