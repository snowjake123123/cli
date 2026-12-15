package com.huake.erp.product.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 供应商类别枚举
 *
 * @author kimi
 * @since 2023-02-08
 **/
@Getter
public enum SupplierTypeEnum {
    PURCHASE(0, "采购单位"),
    MANUFACTURER(1, "生产单位"),
    OUTSOURCING(2, "委外单位");
    private final Integer type;
    private final String desc;

    SupplierTypeEnum(Integer type, String desc) {
        this.type = type;
        this.desc = desc;
    }

    /**
     * 获取值集合
     */
    private static final List<Integer> VALUE_LIST =
            Arrays.stream(SupplierTypeEnum.values()).map(SupplierTypeEnum::getType).toList();

    /**
     * 检查枚举合法性
     *
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return VALUE_LIST.contains(value);
    }

}
