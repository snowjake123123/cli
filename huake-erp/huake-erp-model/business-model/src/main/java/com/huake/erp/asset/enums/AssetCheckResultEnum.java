package com.huake.erp.asset.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 归还验收结果（asset_return_detail.check_result）
 * <p>
 * 损坏、丢失只作记录并提示建议后续动作，本期不自动生成维保单或处置单。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@AllArgsConstructor
public enum AssetCheckResultEnum {

    /**
     * 正常
     */
    NORMAL(1, "正常"),
    /**
     * 损坏
     */
    DAMAGED(2, "损坏"),
    /**
     * 丢失
     */
    LOST(3, "丢失");

    private static final Map<Integer, AssetCheckResultEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AssetCheckResultEnum::getValue, Function.identity()));

    private final Integer value;
    private final String description;

    /**
     * 按枚举值反查验收结果
     *
     * @param key asset_return_detail.check_result 值
     * @return 命中的枚举，未命中返回 null
     */
    public static AssetCheckResultEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    /**
     * 验收结果展示文案
     *
     * @param key asset_return_detail.check_result 值
     * @return 文案，未命中返回空串而不是 null
     */
    public static String getDesc(Integer key) {
        AssetCheckResultEnum checkResult = KEY_MAP.get(key);
        return checkResult == null ? "" : checkResult.getDescription();
    }
}
