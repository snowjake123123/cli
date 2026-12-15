package com.huake.erp.asset.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 领用单归还状态（asset_receive_order.return_status），由归还单审核通过后按明细累计数量重算，人工不可改
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@AllArgsConstructor
public enum AssetReturnStatusEnum {

    /**
     * 未归还
     */
    NONE(0, "未归还"),
    /**
     * 部分归还
     */
    PART(1, "部分归还"),
    /**
     * 全部归还
     */
    ALL(2, "全部归还");

    private static final Map<Integer, AssetReturnStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AssetReturnStatusEnum::getValue, Function.identity()));

    private final Integer value;
    private final String description;

    /**
     * 按枚举值反查归还状态
     *
     * @param key asset_receive_order.return_status 值
     * @return 命中的枚举，未命中返回 null
     */
    public static AssetReturnStatusEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    /**
     * 归还状态展示文案
     *
     * @param key asset_receive_order.return_status 值
     * @return 文案，未命中返回空串而不是 null
     */
    public static String getDesc(Integer key) {
        AssetReturnStatusEnum returnStatus = KEY_MAP.get(key);
        return returnStatus == null ? "" : returnStatus.getDescription();
    }
}
