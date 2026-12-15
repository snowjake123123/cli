package com.huake.erp.asset.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 保养周期（asset_info_mgr.maintain_cycle）
 *
 * @author heyangyang
 * @since 2026-11-09
 */
@Getter
@AllArgsConstructor
public enum AssetMaintainCycleEnum {

    /**
     * 每季度
     */
    QUARTERLY(1, "每季度"),
    /**
     * 每半年
     */
    SEMI_ANNUALLY(2, "每半年"),
    /**
     * 每年
     */
    ANNUALLY(3, "每年"),
    /**
     * 无需保养
     */
    NONE(4, "无需保养");

    private static final Map<Integer, AssetMaintainCycleEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AssetMaintainCycleEnum::getValue, Function.identity()));

    private final Integer value;
    private final String description;

    /**
     * 按枚举值反查保养周期
     *
     * @param key asset_info_mgr.maintain_cycle 值
     * @return 命中的枚举，未命中返回 null
     */
    public static AssetMaintainCycleEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    /**
     * 保养周期展示文案
     *
     * @param key asset_info_mgr.maintain_cycle 值
     * @return 文案，未命中返回空串而不是 null
     */
    public static String getDesc(Integer key) {
        AssetMaintainCycleEnum cycle = KEY_MAP.get(key);
        return cycle == null ? "" : cycle.getDescription();
    }
}