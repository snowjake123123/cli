package com.huake.erp.asset.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 资产入库类型（asset_entry_order.entry_type）
 * <p>
 * 采购入库必须由源单（资产采购单）驱动，其余类型为手工建单且不关联源单。
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@AllArgsConstructor
public enum AssetEntryTypeEnum {

    /**
     * 采购入库
     */
    PURCHASE(1, "采购入库"),
    /**
     * 调拨入库
     */
    TRANSFER(2, "调拨入库"),
    /**
     * 盘盈入库
     */
    STOCK_GAIN(3, "盘盈入库"),
    /**
     * 捐赠入库
     */
    DONATION(4, "捐赠入库");

    private static final Map<Integer, AssetEntryTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AssetEntryTypeEnum::getValue, Function.identity()));

    private final Integer value;
    private final String description;

    /**
     * 按枚举值反查入库类型
     *
     * @param key asset_entry_order.entry_type 值
     * @return 命中的枚举，未命中返回 null
     */
    public static AssetEntryTypeEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    /**
     * 入库类型展示文案
     *
     * @param key asset_entry_order.entry_type 值
     * @return 文案，未命中返回空串而不是 null
     */
    public static String getDesc(Integer key) {
        AssetEntryTypeEnum entryType = KEY_MAP.get(key);
        return entryType == null ? "" : entryType.getDescription();
    }
}
