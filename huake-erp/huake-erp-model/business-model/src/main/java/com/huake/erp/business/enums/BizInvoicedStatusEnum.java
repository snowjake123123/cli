package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 实际开票状态
 *
 * @author jiangzc
 * @since 2024-03-30
 */
@Getter
@AllArgsConstructor
public enum BizInvoicedStatusEnum {

    UN_INVOICED(0, "未开票"),
    PART_INVOICED(1, "部分开票"),
    ALL_INVOICED(2, "已开票"),
    NEED_NOT_INVOICED(3, "无需开票");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, BizInvoicedStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizInvoicedStatusEnum::getValue, Function.identity()));

    /**
     * 按值取描述；未知值返回空串而不是 NPE（存量数据可能出现代码尚未升级到的值）
     *
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        BizInvoicedStatusEnum statusEnum = KEY_MAP.get(value);
        return statusEnum == null ? "" : statusEnum.getDesc();
    }
}
