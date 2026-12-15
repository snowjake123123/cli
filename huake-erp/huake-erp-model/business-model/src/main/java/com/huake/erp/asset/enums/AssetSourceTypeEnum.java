package com.huake.erp.asset.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 资产来源（asset_info_mgr.source_type）
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@AllArgsConstructor
public enum AssetSourceTypeEnum {

    /**
     * 采购
     */
    PURCHASE(1, "采购"),
    /**
     * 期初建账
     */
    INITIAL_ACCOUNT(2, "期初建账"),
    /**
     * 盘盈
     */
    INVENTORY_PROFIT(3, "盘盈"),
    /**
     * 调入
     */
    TRANSFER_IN(4, "调入"),
    /**
     * 租入
     */
    LEASE_IN(5, "租入"),
    /**
     * 捐赠
     */
    DONATION(6, "捐赠"),
    /**
     * 其他
     */
    OTHER(7, "其他");

    private static final Map<Integer, AssetSourceTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AssetSourceTypeEnum::getValue, Function.identity()));

    private final Integer value;
    private final String description;

    /**
     * 按枚举值反查资产来源
     *
     * @param key asset_info_mgr.source_type 值
     * @return 命中的枚举，未命中返回 null
     */
    public static AssetSourceTypeEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    /**
     * 资产来源展示文案
     *
     * @param key asset_info_mgr.source_type 值
     * @return 文案，未命中返回空串而不是 null
     */
    public static String getDesc(Integer key) {
        AssetSourceTypeEnum sourceType = KEY_MAP.get(key);
        return sourceType == null ? "" : sourceType.getDescription();
    }
}
