package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 销售类型枚举类
 *
 * @author heyangyang
 * @since 2023-10-07
 */
@Getter
@AllArgsConstructor
public enum BizOrderSaleTypeEnum {
    /**
     * 样品单
     */
    SAMPLE_ORDER(1, "样品订单", "BizOrderSaleTypeEnum.SAMPLE_ORDER"),
    /**
     * 新签订单
     */
    NEWLY_SIGNED_ORDERS(2, "新签订单", "BizOrderSaleTypeEnum.NEWLY_SIGNED_ORDERS"),
    /**
     * 复购订单
     */
    REPURCHASE_ORDER(3, "复购订单", "BizOrderSaleTypeEnum.REPURCHASE_ORDER"),
    /**
     * 赠品单
     */
    GIFT_LIST(4, "赠品订单", "BizOrderSaleTypeEnum.GIFT_LIST");

    private final Integer value;

    private final String desc;
    private final String i18nKey; // 新增：国际化配置键

    private static final Map<Integer, String> KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderSaleTypeEnum::getValue, BizOrderSaleTypeEnum::getDesc));

    private static final Map<String, Integer> VALUE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderSaleTypeEnum::getDesc, BizOrderSaleTypeEnum::getValue));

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
