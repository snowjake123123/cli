package com.huake.erp.model.system.enums;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 结算方式应用单据枚举
 *
 * @author kimi
 * @since 2023-12-19
 **/
@Getter
@AllArgsConstructor
public enum UseBillEnum {
    EMPTY("0", "其他"),
    EXPORT("1", "出口订单"),
    DOMESTIC("2", "内销订单"),
    REFUND("3", "还款单");

    private final String value;
    private final String billName;
    private static final Map<String, UseBillEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(UseBillEnum::getValue,
                    Function.identity()));

    public static String getNamesByValues(String values) {
        List<String> valueList = Arrays.stream(values.split(StrPool.COMMA))
                .toList();
        List<String> nameList = valueList.stream().map(UseBillEnum::getNameByValue).collect(Collectors.toList());
        return CollUtil.join(nameList, StrPool.COMMA);
    }

    private static String getNameByValue(String value) {
        return KEY_MAP.getOrDefault(value, EMPTY).getBillName();
    }
}
