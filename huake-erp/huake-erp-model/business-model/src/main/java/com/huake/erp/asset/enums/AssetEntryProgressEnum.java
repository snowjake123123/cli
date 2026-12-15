package com.huake.erp.asset.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 采购单入库进度（asset_purchase_order.entry_status），由入库单审核通过回写，人工不可改
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@AllArgsConstructor
public enum AssetEntryProgressEnum {

    /**
     * 未入库
     */
    NONE(0, "未入库"),
    /**
     * 部分入库
     */
    PART(1, "部分入库"),
    /**
     * 全部入库
     */
    ALL(2, "全部入库");

    private static final Map<Integer, AssetEntryProgressEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AssetEntryProgressEnum::getValue, Function.identity()));

    private final Integer value;
    private final String description;

    /**
     * 按枚举值反查入库进度
     *
     * @param key asset_purchase_order.entry_status 值
     * @return 命中的枚举，未命中返回 null
     */
    public static AssetEntryProgressEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    /**
     * 按「已入库数量 / 采购数量」判定进度，数量缺失按未入库处理
     *
     * @param enteredNum 已入库数量
     * @param purchaseNum 采购数量
     * @return 进度
     */
    public static AssetEntryProgressEnum of(int enteredNum, int purchaseNum) {
        if (enteredNum <= 0) {
            return NONE;
        }
        return enteredNum >= purchaseNum ? ALL : PART;
    }

    /**
     * 入库进度展示文案（采购单列表与漏斗回显用）
     *
     * @param key asset_purchase_order.entry_status 值
     * @return 文案，未命中返回空串而不是 null
     */
    public static String getDesc(Integer key) {
        AssetEntryProgressEnum progress = KEY_MAP.get(key);
        return progress == null ? "" : progress.getDescription();
    }

    /**
     * 入库单可关联的采购单进度：未入库与部分入库（全部入库的单据不得再入库）
     *
     * @return 状态码集合
     */
    public static List<Integer> selectableCodes() {
        return Arrays.asList(NONE.getValue(), PART.getValue());
    }
}
