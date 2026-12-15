package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 仓库类型
 *
 * @author wangkai
 * @since 2023-09-15
 */
@Getter
@AllArgsConstructor
public enum WarehouseTypeEnum {
    STANDARD(1, "标准仓库", "0003", "WarehouseTypeEnum.STANDARD"),
    GIVEAWAYS(2, "赠品仓库", "0001", "WarehouseTypeEnum.GIVEAWAYS"),
    DEFECTIVE(3, "次品仓库", "0002", "WarehouseTypeEnum.DEFECTIVE"),
    FACTORY_DIRECT(4, "直发仓库", "0004", "WarehouseTypeEnum.FACTORY_DIRECT");

    private final int value;
    private final String description;
    private final String code;
    private final String i18nKey;

    private static final Map<Integer, WarehouseTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(WarehouseTypeEnum::getValue,
                    Function.identity()));

    public static boolean check(Integer type) {
        return KEY_MAP.containsKey(type);
    }

    /**
     * @param type 类型
     * @return 值
     */
    public static String getNameByType(Integer type) {
        return KEY_MAP.get(type).getDescription();
    }

    public static String getI18nKeyByType(Integer type) {
        return KEY_MAP.get(type).getI18nKey();
    }


    /**
     * 获取适配国际化数据的i18nKey
     * 赠品仓库 + 次品仓库 + 直发仓库  标准仓库不进行调整
     *
     * @param type 类型
     * @return 值
     */
    public static String getBuiltInI18nKeyByType(Integer type) {
        WarehouseTypeEnum warehouseType = KEY_MAP.get(type);
        if (Objects.isNull(warehouseType) || Objects.equals(WarehouseTypeEnum.STANDARD.getValue(), type)) {
            return StringUtils.EMPTY;
        }
        return warehouseType.getI18nKey();
    }
}
