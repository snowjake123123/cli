package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 收款状态
 *
 * @author jiangzc
 * @since 2024-03-30
 */
@Getter
@AllArgsConstructor
public enum BizReceiptStatusEnum {

    UN_RECEIPT(0, "未收款"),
    PART_RECEIPT(1, "部分收款"),
    RECEIPTED(2, "已收款"),
    NEED_NOT_RECEIPT(3, "无需收款");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, BizReceiptStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizReceiptStatusEnum::getValue, Function.identity()));

    /**
     * 按值取描述；未知值返回空串而不是 NPE（存量数据可能出现代码尚未升级到的值）
     *
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        BizReceiptStatusEnum statusEnum = KEY_MAP.get(value);
        return statusEnum == null ? "" : statusEnum.getDesc();
    }
}
