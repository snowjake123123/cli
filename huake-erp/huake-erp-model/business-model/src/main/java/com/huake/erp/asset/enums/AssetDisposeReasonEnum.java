package com.huake.erp.asset.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 处置原因（asset_dispose_detail.dispose_reason）
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@AllArgsConstructor
public enum AssetDisposeReasonEnum {

    /**
     * 长期闲置
     */
    IDLE(1, "长期闲置"),
    /**
     * 资产老化
     */
    AGED(2, "资产老化"),
    /**
     * 资产报废
     */
    SCRAPPED(3, "资产报废"),
    /**
     * 其他
     */
    OTHER(4, "其他");

    private static final Map<Integer, AssetDisposeReasonEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AssetDisposeReasonEnum::getValue, Function.identity()));

    private final Integer value;
    private final String description;

    /**
     * 按枚举值反查处置原因
     *
     * @param key asset_dispose_detail.dispose_reason 值
     * @return 命中的枚举，未命中返回 null
     */
    public static AssetDisposeReasonEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    /**
     * 处置原因展示文案
     *
     * @param key asset_dispose_detail.dispose_reason 值
     * @return 文案，未命中返回空串而不是 null
     */
    public static String getDesc(Integer key) {
        AssetDisposeReasonEnum disposeReason = KEY_MAP.get(key);
        return disposeReason == null ? "" : disposeReason.getDescription();
    }
}
