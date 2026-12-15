package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 板块枚举
 *
 * @author kimi
 * @since 2023-02-08
 **/
@Getter
@AllArgsConstructor
public enum PlateNameEnum {
    BASE(0, "基础信息", "base"),
    DETAIL(1, "详细信息", "detail"),
    CONTACT(2, "联系人", "contact"),
    SIGNET(3, "电子印章", "signet"),
    RECEIVE(4, "收件信息", "receive");
    private final Integer value;
    private final String plateName;
    private final String i18nKey;
    /**
     * 获取值集合
     */
    private static final List<Integer> PD_PLATE_NAMEENUM_VALUE_LIST =
            Arrays.stream(PlateNameEnum.values()).map(PlateNameEnum::getValue).toList();


    /**
     * 检查枚举合法性
     *
     * @param value 板块类型
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return PD_PLATE_NAMEENUM_VALUE_LIST.contains(value);
    }

    /**
     * 根据类型获取i18nKey信息
     */
    public static String getI18nKeyByName(String plateName) {
        for (PlateNameEnum e : values()) {
            if (e.plateName.equals(plateName)) {
                return e.i18nKey;
            }
        }
        return null;
    }

    public static String getI18nKeyByValue(String plateType) {
        for (PlateNameEnum e : values()) {
            if (e.getValue().equals(Integer.valueOf(plateType))) {
                return e.i18nKey;
            }
        }
        return "";
    }
}
