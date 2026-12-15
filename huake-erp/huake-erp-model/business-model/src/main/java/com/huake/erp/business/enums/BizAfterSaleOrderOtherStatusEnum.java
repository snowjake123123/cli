package com.huake.erp.business.enums;


import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 售后类型枚举
 *
 * @author lw
 * @version 1.0
 * @since 2024-12-04
 */
@Getter
public enum BizAfterSaleOrderOtherStatusEnum {

    NAN(0, "空"),
    UN_GENERATE(1, "未生成"),
    GENERATED(2, "已生成（未发货/未入库/未付款）"),
    PART(3, "部分"),
    ALL(4, "全部");


    /**
     * 单据状态
     */
    private final Integer code;
    /**
     * 类型名称
     */
    private final String desc;

    BizAfterSaleOrderOtherStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    private static final List<String> DESC_ENUM_VALUE_LIST =
            Arrays.stream(BizAfterSaleOrderOtherStatusEnum.values()).map(BizAfterSaleOrderOtherStatusEnum::getDesc).toList();

    /**
     * 检查枚举合法性
     *
     * @param desc 版本
     * @return 是否存在
     */
    public static Boolean checkDesc(String desc) {
        return DESC_ENUM_VALUE_LIST.contains(desc);
    }

    private static final Map<Integer, BizAfterSaleOrderOtherStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(
                    Collectors.toMap(BizAfterSaleOrderOtherStatusEnum::getCode, Function.identity()));

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(String value) {
        BizAfterSaleOrderOtherStatusEnum en = Arrays.stream(BizAfterSaleOrderOtherStatusEnum.values())
                .filter(e -> Objects.equals(e.getCode(), value))
                .findFirst()
                .orElse(null);
        if (Objects.isNull(en)) {
            return null;
        }
        return en.getDesc();
    }

}
