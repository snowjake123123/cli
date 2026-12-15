package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 销售方式枚举类
 *
 * @author heyangyang
 * @since 2023-10-08
 */
@Getter
@AllArgsConstructor
public enum BizOrderSaleMethodEnum {

    /**
     * 赊销
     */
    CREDIT_SALES(1, "赊销"),
    /**
     * 现销
     */
    CURRENT_SALES(2, "现销"),
    /**
     * 受托代销
     */
    ENTRUSTED_SALES(3, "受托代销"),
    /**
     * 分期收款
     */
    INSTALLMENT_PAYMENT(4, "分期收款"),
    /**
     * 委托代销
     */
    GOOD_COMMISSIONED(5, "委托代销");

    private final Integer value;

    private final String desc;

    private static final Map<Integer, String> KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderSaleMethodEnum::getValue, BizOrderSaleMethodEnum::getDesc));

    private static final Map<String, Integer> VALUE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderSaleMethodEnum::getDesc, BizOrderSaleMethodEnum::getValue));

    /**
     * @param saleType 值
     * @return 名称
     */
    public static String getDescByValue(Integer saleType) {
        return KEY_MAP.getOrDefault(saleType, StringUtils.EMPTY);
    }

    /**
     * @param desc 值
     * @return 名称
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
