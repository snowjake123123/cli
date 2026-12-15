package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 备货方式  0-库存 1-采购 2-生产
 *
 * @author kimi
 * @since 2023-04-04
 **/
@Getter
@AllArgsConstructor
public enum BizPdSupplyEnum {
    REPERTORY(0, "库存", "BizPdSupplyEnum.REPERTORY"),
    PURCHASE(3, "采购", "BizPdSupplyEnum.PURCHASE"),
    PRODUCTION(7, "生产", "BizPdSupplyEnum.PRODUCTION"),
    OUTSOURCING(112, "委外", "BizPdSupplyEnum.OUTSOURCING");

    private static final Map<Integer, BizPdSupplyEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizPdSupplyEnum::getStockUp,
                    Function.identity()));

    private static final Map<String, Integer> VALUE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizPdSupplyEnum::getStockUpName, BizPdSupplyEnum::getStockUp));

    private final Integer stockUp;

    private final String stockUpName;
    private final String i18nKey;

    /**
     * @param type 类型
     * @return 值
     */
    public static String getNameByType(Integer type) {
        return Optional.ofNullable(KEY_MAP.get(type)).map(BizPdSupplyEnum::getStockUpName).orElse(null);
    }

    /**
     * @param type 类型
     * @return 值
     */
    public static String getI18nKeyByType(Integer type) {
        return Optional.ofNullable(KEY_MAP.get(type)).map(BizPdSupplyEnum::getI18nKey).orElse(null);
    }

    /**
     * @param name 值
     * @return 类型
     */
    public static Integer getTypeByName(String name) {
        return VALUE_MAP.get(name);
    }

    /**
     * 判断描述是否存在
     */
    public static boolean exists(String desc) {
        return VALUE_MAP.containsKey(desc);
    }
}
