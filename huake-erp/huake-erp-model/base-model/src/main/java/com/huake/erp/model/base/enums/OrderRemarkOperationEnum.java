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

/**
 * 传递备注日志表操作类型
 *
 * @author xiaokang
 * @since 2023-04-04
 */
@Getter
@AllArgsConstructor
public enum OrderRemarkOperationEnum {

    ADD(1, "新增"),
    UPDATE(2, "修改"),
    DELETE(3, "删除");

    /**
     * 值
     */
    private final Integer value;

    /**
     * 描述
     */
    private final String desc;
    private static final Map<Integer, OrderRemarkOperationEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(OrderRemarkOperationEnum::getValue, Function.identity()));
    private static final List<Integer> TYPE_ENUM_VALUE_LIST =
            Arrays.stream(OrderRemarkOperationEnum.values()).map(OrderRemarkOperationEnum::getValue).toList();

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
        OrderRemarkOperationEnum en = Arrays.stream(OrderRemarkOperationEnum.values())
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
    public static OrderRemarkOperationEnum getByValue(Integer value) {
        return KEY_MAP.get(value);
    }
}
