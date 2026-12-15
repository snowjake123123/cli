package com.huake.erp.asset.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 资产分类关联宿主类型（asset_category_rel.host_type）
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@AllArgsConstructor
public enum AssetCategoryHostTypeEnum {

    /**
     * 资产标准规格物品
     */
    STANDARD_ITEM(1, "标准规格物品"),
    /**
     * 资产档案
     */
    ASSET_INFO(2, "资产档案"),
    /**
     * 资产采购明细
     */
    PURCHASE_DETAIL(3, "资产采购明细"),
    /**
     * 资产入库明细
     */
    ENTRY_DETAIL(4, "资产入库明细"),
    /**
     * 资产领用明细
     */
    RECEIVE_DETAIL(5, "资产领用明细"),
    /**
     * 资产归还明细
     */
    RETURN_DETAIL(6, "资产归还明细"),
    /**
     * 资产处置明细
     */
    DISPOSE_DETAIL(7, "资产处置明细");

    private static final Map<Integer, AssetCategoryHostTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AssetCategoryHostTypeEnum::getValue, Function.identity()));

    private final Integer value;
    private final String description;

    /**
     * 按枚举值反查宿主类型
     *
     * @param key asset_category_rel.host_type 值
     * @return 命中的枚举，未命中返回 null
     */
    public static AssetCategoryHostTypeEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    /**
     * 宿主类型展示文案
     *
     * @param key asset_category_rel.host_type 值
     * @return 文案，未命中返回空串而不是 null
     */
    public static String getDesc(Integer key) {
        AssetCategoryHostTypeEnum hostType = KEY_MAP.get(key);
        return hostType == null ? "" : hostType.getDescription();
    }
}
