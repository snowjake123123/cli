package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单收款状态 收款状态: 0 未收款 1 部分收款 2 已收款
 *
 * @author xiaokang
 * @since 2023-05-25
 */
@Getter
@AllArgsConstructor
public enum BizOrderCollectionStatusEnum {

    UN_COLLECTION(0, "未收款", "BizOrderCollectionStatusEnum.UN_COLLECTION"),
    PART_COLLECTION(1, "部分收款", "BizOrderCollectionStatusEnum.PART_COLLECTION"),
    ALL_COLLECTION(2, "已收款", "BizOrderCollectionStatusEnum.ALL_COLLECTION");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    /**
     * 国际化key
     */
    private final String i18nKey;

    private static final Map<Integer, BizOrderCollectionStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(
                    Collectors.toMap(BizOrderCollectionStatusEnum::getValue, Function.identity()));

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        BizOrderCollectionStatusEnum orderCollectionStatusEnum = KEY_MAP.get(value);
        return orderCollectionStatusEnum == null ? null : orderCollectionStatusEnum.getDesc();
    }

    /**
     * @param value 值
     * @return 国际化key
     */
    public static String getI18nKeyByValue(Integer value) {
        BizOrderCollectionStatusEnum orderCollectionStatusEnum = KEY_MAP.get(value);
        return orderCollectionStatusEnum == null ? null : orderCollectionStatusEnum.getI18nKey();
    }
}
