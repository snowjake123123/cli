package com.huake.erp.business.enums;


import cn.hutool.core.text.CharSequenceUtil;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 采购订单采购类型枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-28
 */
@Getter
public enum PurchaseTypeEnum {

    /**
     * 采购类型枚举
     */
    EXPORT(0, "出口采购", "PurchaseTypeEnum.EXPORT"),
    DOMESTIC(1, "内销采购", "PurchaseTypeEnum.DOMESTIC"),
    INVENTORY(2, "库存采购", "PurchaseTypeEnum.INVENTORY"),
    RESTS(3, "其他采购", "PurchaseTypeEnum.RESTS"),
    MERGE(4, "合并采购", "PurchaseTypeEnum.MERGE");

    /**
     * 采购类型
     */
    private final Integer val;
    /**
     * 类型名称
     */
    private final String desc;
    private final String i18nKey;

    PurchaseTypeEnum(Integer val, String desc, String i18nKey) {
        this.val = val;
        this.desc = desc;
        this.i18nKey = i18nKey;
    }

    private static final List<String> DESC_ENUM_VALUE_LIST =
            Arrays.stream(PurchaseTypeEnum.values()).map(PurchaseTypeEnum::getDesc).toList();

    /**
     * 检查枚举合法性
     *
     * @param desc 版本
     * @return 是否存在
     */
    public static Boolean checkDesc(String desc) {
        return DESC_ENUM_VALUE_LIST.contains(desc);
    }

    private static final Map<Integer, PurchaseTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(
                    Collectors.toMap(PurchaseTypeEnum::getVal, Function.identity()));

    /**
     * @param value 值
     * @return 名称
     */
    public static String getI18nKeyByValue(Integer value) {
        PurchaseTypeEnum en = Arrays.stream(PurchaseTypeEnum.values())
                .filter(e -> Objects.equals(e.getVal(), value))
                .findFirst()
                .orElse(null);
        if (Objects.isNull(en)) {
            return null;
        }
        return en.getI18nKey();
    }

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        PurchaseTypeEnum en = Arrays.stream(PurchaseTypeEnum.values())
                .filter(e -> Objects.equals(e.getVal(), value))
                .findFirst()
                .orElse(null);
        if (Objects.isNull(en)) {
            return null;
        }
        return en.getDesc();
    }

    /**
     * 根据名称获取key
     *
     * @param desc 描述
     * @return key
     */
    public static Integer getValueByDesc(String desc) {
        PurchaseTypeEnum en = Arrays.stream(PurchaseTypeEnum.values())
                .filter(e -> CharSequenceUtil.equals(e.getDesc(), desc))
                .findFirst()
                .orElse(null);
        if (Objects.isNull(en)) {
            return 0;
        }
        return en.getVal();
    }

    public static PurchaseTypeEnum getByValue(Integer value) {
        return KEY_MAP.get(value);
    }
}
