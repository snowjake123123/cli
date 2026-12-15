package com.huake.erp.asset.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 处置方式（asset_dispose_detail.dispose_method）
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@AllArgsConstructor
public enum AssetDisposeMethodEnum {

    /**
     * 报废
     */
    SCRAP(1, "报废"),
    /**
     * 调拨
     */
    TRANSFER(2, "调拨"),
    /**
     * 出售
     */
    SALE(3, "出售"),
    /**
     * 捐赠
     */
    DONATION(4, "捐赠"),
    /**
     * 投资出租
     */
    INVESTMENT_LEASE(5, "投资出租"),
    /**
     * 置换
     */
    EXCHANGE(6, "置换");

    private static final Map<Integer, AssetDisposeMethodEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AssetDisposeMethodEnum::getValue, Function.identity()));

    private final Integer value;
    private final String description;

    /**
     * 按枚举值反查处置方式
     *
     * @param key asset_dispose_detail.dispose_method 值
     * @return 命中的枚举，未命中返回 null
     */
    public static AssetDisposeMethodEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    /**
     * 处置方式展示文案
     *
     * @param key asset_dispose_detail.dispose_method 值
     * @return 文案，未命中返回空串而不是 null
     */
    public static String getDesc(Integer key) {
        AssetDisposeMethodEnum disposeMethod = KEY_MAP.get(key);
        return disposeMethod == null ? "" : disposeMethod.getDescription();
    }
}
