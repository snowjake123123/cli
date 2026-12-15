package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 贸易方式枚举 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易 4:跨境电商B2B直接出口
 *
 * @author jiangzc
 * @since 2024-03-19
 */
@Getter
@AllArgsConstructor
public enum BizTradeFormCommerceNameEnum {

    /**
     * 一般贸易
     */
    GENERAL_TRADE(0, "一般贸易"),
    /**
     * 来料加工
     */
    CUSTOMIZED_PROCESSING(1, "来料加工"),
    /**
     * 进料加工
     */
    FEEDSTOCK_PROCESSING(2, "进料加工"),
    /**
     * 其他贸易
     */
    OTHER_TRADE(3, "其他贸易"),
    /**
     * 跨境电商B2B直接出口
     */
    B2B(4, "跨境电商B2B直接出口");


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
                    Collectors.toMap(BizTradeFormCommerceNameEnum::getValue, BizTradeFormCommerceNameEnum::getDesc)
            );
    private static final Map<String, Integer> VALUE_MAP =
            Arrays.stream(values()).collect(
                    Collectors.toMap(BizTradeFormCommerceNameEnum::getDesc, BizTradeFormCommerceNameEnum::getValue)
            );

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        return KEY_MAP.getOrDefault(value, StringUtils.EMPTY);
    }

    /**
     * @param desc 描述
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
