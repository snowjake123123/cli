package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 销售订单收款条件枚举 收款状态: 0 未收款 1 部分收款 2 已收款
 *
 * @author heyangyang
 * @since 2023-09-13
 */
@Getter
@AllArgsConstructor
public enum BizCollectionTermEnum {

    /**
     * 按订单收款
     */
    ORDER_COLLECTION(0, "按订单收款"),
    /**
     * 指定日期收款
     */
    RECEIVED_ON_SPECIFIED_DATE(1, "指定日期收款"),
    /**
     * 按照账期收款
     */
    COLLECTION_DURING_ACCOUNTING_PERIOD(2, "按照账期收款");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, String> KEY_MAP =
            Arrays.stream(values()).collect(
                    Collectors.toMap(BizCollectionTermEnum::getValue, BizCollectionTermEnum::getDesc)
            );

    private static final Map<String, Integer> VALUE_MAP =
            Arrays.stream(values()).collect(
                    Collectors.toMap(BizCollectionTermEnum::getDesc, BizCollectionTermEnum::getValue)
            );

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        return KEY_MAP.getOrDefault(value, StringUtils.EMPTY);
    }

    /**
     * @param desc 名称
     * @return 值
     */
    public static Integer getValueByDesc(String desc) {
        return VALUE_MAP.get(desc);
    }

    /**
     * 判断描述是否存在
     */
    public static boolean exists(String desc) {
        return VALUE_MAP.containsKey(desc);
    }

}
