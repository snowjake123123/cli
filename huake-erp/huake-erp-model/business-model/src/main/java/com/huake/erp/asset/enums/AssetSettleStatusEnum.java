package com.huake.erp.asset.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 处置单收款状态（asset_dispose_order.settle_status），由源其他收款单审核通过后按已收金额与处置金额重算
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@AllArgsConstructor
public enum AssetSettleStatusEnum {

    /**
     * 未收款
     */
    NONE(0, "未收款"),
    /**
     * 部分收款
     */
    PART(1, "部分收款"),
    /**
     * 全部收款
     */
    ALL(2, "全部收款");

    private static final Map<Integer, AssetSettleStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AssetSettleStatusEnum::getValue, Function.identity()));

    private final Integer value;
    private final String description;

    /**
     * 按枚举值反查收款状态
     *
     * @param key asset_dispose_order.settle_status 值
     * @return 命中的枚举，未命中返回 null
     */
    public static AssetSettleStatusEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    /**
     * 收款状态展示文案
     *
     * @param key asset_dispose_order.settle_status 值
     * @return 文案，未命中返回空串而不是 null
     */
    public static String getDesc(Integer key) {
        AssetSettleStatusEnum settleStatus = KEY_MAP.get(key);
        return settleStatus == null ? "" : settleStatus.getDescription();
    }
}
