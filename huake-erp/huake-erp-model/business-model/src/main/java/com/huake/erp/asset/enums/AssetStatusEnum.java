package com.huake.erp.asset.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 资产状态（asset_info_mgr.asset_status），统计卡的数量口径与此一致
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@AllArgsConstructor
public enum AssetStatusEnum {

    /**
     * 在库
     */
    IN_STOCK(1, "在库"),
    /**
     * 在用
     */
    IN_USE(2, "在用"),
    /**
     * 维修中
     */
    REPAIRING(3, "维修中"),
    /**
     * 已处置
     */
    DISPOSED(4, "已处置");

    private static final Map<Integer, AssetStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AssetStatusEnum::getValue, Function.identity()));

    private final Integer value;
    private final String description;

    /**
     * 按枚举值反查资产状态
     *
     * @param key asset_info_mgr.asset_status 值
     * @return 命中的枚举，未命中返回 null
     */
    public static AssetStatusEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    /**
     * 资产状态展示文案（列表、统计卡、导出回显用）
     *
     * @param key asset_info_mgr.asset_status 值
     * @return 文案，未命中返回空串而不是 null
     */
    public static String getDesc(Integer key) {
        AssetStatusEnum assetStatus = KEY_MAP.get(key);
        return assetStatus == null ? "" : assetStatus.getDescription();
    }
}
