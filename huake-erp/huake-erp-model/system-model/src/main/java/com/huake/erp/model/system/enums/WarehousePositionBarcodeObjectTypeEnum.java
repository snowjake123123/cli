package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 仓库仓位位置条码对象类型。
 *
 * @author 杨海生
 * @since 2026-08-14
 */
@Getter
@AllArgsConstructor
public enum WarehousePositionBarcodeObjectTypeEnum {

    /** 仓库 */
    WAREHOUSE(1),

    /** 仓位 */
    POSITION(2);

    private static final Set<Integer> VALUES = Arrays.stream(values())
            .map(WarehousePositionBarcodeObjectTypeEnum::getValue)
            .collect(Collectors.toSet());

    private final int value;

    /**
     * 判断对象类型是否合法。
     *
     * @param value 对象类型值
     * @return 是否合法
     */
    public static boolean checkValue(Integer value) {
        return VALUES.contains(value);
    }
}
