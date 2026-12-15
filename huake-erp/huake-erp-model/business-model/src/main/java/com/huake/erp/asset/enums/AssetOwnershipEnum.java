package com.huake.erp.asset.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 资产权属（asset_info_mgr.ownership）
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@AllArgsConstructor
public enum AssetOwnershipEnum {

    /**
     * 自有资产
     */
    SELF(1, "自有资产"),
    /**
     * 租用资产
     */
    LEASE(2, "租用资产"),
    /**
     * 借入资产
     */
    BORROW(3, "借入资产");

    private static final Map<Integer, AssetOwnershipEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AssetOwnershipEnum::getValue, Function.identity()));

    private final Integer value;
    private final String description;

    /**
     * 按枚举值反查资产权属
     *
     * @param key asset_info_mgr.ownership 值
     * @return 命中的枚举，未命中返回 null
     */
    public static AssetOwnershipEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    /**
     * 资产权属展示文案
     *
     * @param key asset_info_mgr.ownership 值
     * @return 文案，未命中返回空串而不是 null
     */
    public static String getDesc(Integer key) {
        AssetOwnershipEnum ownership = KEY_MAP.get(key);
        return ownership == null ? "" : ownership.getDescription();
    }
}
