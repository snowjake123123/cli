package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 库存操作类型
 *
 * @author wangkai
 * @since 2023-10-08
 **/
@Getter
@AllArgsConstructor
public enum WmsInvOperateTypeEnum {
    IBD(1, "入库", "WmsInvOperateTypeEnum.IBD"),
    FRZ(2, "冻结", "WmsInvOperateTypeEnum.FRZ"),
    RLS(3, "解冻", "WmsInvOperateTypeEnum.RLS"),
    BD(4, "绑定", "WmsInvOperateTypeEnum.BD"),
    OBD(5, "出库", "WmsInvOperateTypeEnum.OBD"),
    UBD(6, "解绑", "WmsInvOperateTypeEnum.UBD"),
    IBD_RUSH_BACK(7, "入库冲回", "WmsInvOperateTypeEnum.IBD_RUSH_BACK"),
    OBD_RUSH_BACK(8, "出库冲回", "WmsInvOperateTypeEnum.OBD_RUSH_BACK");

    private final Integer value;
    private final String name;
    private final String i18nKey;
    private static final List<Integer> STATUS_ENUM_VALUE_LIST = Arrays.stream(WmsInvOperateTypeEnum.values()).map(WmsInvOperateTypeEnum::getValue).toList();
    private static final Map<Integer, WmsInvOperateTypeEnum> KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(WmsInvOperateTypeEnum::getValue, Function.identity()));

    /**
     * 检查枚举合法性
     *
     * @param value 类型
     * @return 是否存在
     */
    public static boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }

    /**
     * @param value 类型
     * @return 值
     */
    public static String getNameByValue(Integer value) {
        if (!checkValue(value)) {
            return null;
        }
        return KEY_MAP.get(value).getName();
    }

    public static String getI18nKeyByValue(Integer value) {
        if (!checkValue(value)) {
            return null;
        }
        return KEY_MAP.get(value).getI18nKey();
    }

    /**
     * @param value 类型
     * @return 枚举
     */
    public static WmsInvOperateTypeEnum getEnumByValue(Integer value) {
        return KEY_MAP.get(value);
    }

    public static List<Integer> getStatusEnumValueList() {
        return STATUS_ENUM_VALUE_LIST;
    }
}
