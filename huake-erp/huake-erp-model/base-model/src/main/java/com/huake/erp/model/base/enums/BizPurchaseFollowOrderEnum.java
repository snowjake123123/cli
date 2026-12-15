package com.huake.erp.model.base.enums;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Getter
@AllArgsConstructor
public enum BizPurchaseFollowOrderEnum {
    NONE_FOLLOW_ORDER(1, "无跟单"),
    PURCHASE_FOLLOW_ORDER(2, "采购跟单"),
    SUPPLY_FOLLOW_ORDER(3, "供货商跟单");
    private static final Map<Integer, BizPurchaseFollowOrderEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizPurchaseFollowOrderEnum::getValue, Function.identity()));
    private static final List<Integer> TYPE_ENUM_VALUE_LIST =
            Arrays.stream(BizPurchaseFollowOrderEnum.values()).map(BizPurchaseFollowOrderEnum::getValue).toList();
    private Integer value;
    private String desc;

    /**
     * 检查枚举合法性
     *
     * @param value 版本
     * @return 是否存在
     */
    public static Boolean checkValue(Integer value) {
        return TYPE_ENUM_VALUE_LIST.contains(value);
    }

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        if (Boolean.FALSE.equals(checkValue(value))) {
            return null;
        }
        return KEY_MAP.get(value).getDesc();
    }

    /**
     * 根据名称获取key
     *
     * @param desc 描述
     * @return key
     */
    public static Integer getValueByDesc(String desc) {
        BizPurchaseFollowOrderEnum en = Arrays.stream(BizPurchaseFollowOrderEnum.values())
                .filter(e -> CharSequenceUtil.equals(e.getDesc(), desc))
                .findFirst()
                .orElse(null);
        if (Objects.isNull(en)) {
            return 0;
        }
        return en.getValue();
    }

    /**
     * 获取枚举
     *
     * @param value 值
     * @return 枚举
     */
    public static BizPurchaseFollowOrderEnum getByValue(Integer value) {
        return KEY_MAP.get(value);
    }

    public static List<String> getDescListByValues(List<String> values) {
        return values.stream().map(Integer::valueOf).map(BizPurchaseFollowOrderEnum::getDescByValue).toList();
    }
}
