package com.huake.erp.business.enums;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 单据状态
 *
 * @author heyangyang
 * @since 2023-03-09
 */
@Getter
@AllArgsConstructor
public enum BizOrderStatusEnum {
    // 1、未完成 2、执行中 3、已完成 4、已作废
    EMPTY(-99, "空", "BizOrderStatusEnum.EMPTY"),
    TO_CLOSE(-2, "关闭中", "BizOrderStatusEnum.TO_CLOSE"),
    TO_CANCEL(-1, "作废中", "BizOrderStatusEnum.TO_CANCEL"),
    UN_COMPLETED(1, "未完成", "BizOrderStatusEnum.UN_COMPLETED"),
    EXECUTE(2, "执行中", "BizOrderStatusEnum.EXECUTE"),
    COMPLETED(3, "已完成", "BizOrderStatusEnum.COMPLETED"),
    CLOSED(4, "已关闭", "BizOrderStatusEnum.CLOSED"),
    CANCELLED(5, "已作废", "BizOrderStatusEnum.CANCELLED"),
    TO_CLAIM(6, "待认领", "BizOrderStatusEnum.TO_CLAIM"),
    CLAIMED(7, "已认领", "BizOrderStatusEnum.CLAIMED"),
    CHANGE_ING(8, "变更中", "BizOrderStatusEnum.CHANGE_ING");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;
    private final String i18nKey;

    private static final Map<Integer, BizOrderStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizOrderStatusEnum::getValue, Function.identity()));
    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(BizOrderStatusEnum.values()).map(BizOrderStatusEnum::getValue).toList();
    public static final List<Integer> CON_NOT_DELETE_STATUS = CollUtil.toList(CLOSED.value, CANCELLED.value, COMPLETED.value, CHANGE_ING.value);
    public static final List<Integer> CON_NOT_SELECT_STATUS = CollUtil.toList(TO_CLOSE.value, CANCELLED.value, TO_CANCEL.value);
    public static final List<Integer> CANCEL_AND_TO_CANCEL_STATUS = CollUtil.toList(TO_CANCEL.value, CANCELLED.value);
    public static final List<Integer> CLOSE_AND_TO_CLOSE_STATUS = CollUtil.toList(TO_CLOSE.value, CLOSED.value);

    /**
     * 检查枚举合法性
     *
     * @param value 版本
     * @return 是否存在
     */
    public static Boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        if (!checkValue(value)) {
            return null;
        }
        return KEY_MAP.get(value).getDesc();
    }

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value, Integer billType) {
        if (!checkValue(value)) {
            return null;
        }
        BizOrderStatusEnum orderStatusEnum = KEY_MAP.get(value);
        if (orderStatusEnum == UN_COMPLETED
                && (BizSourceBillTypeEnum.SALES_INQUIRY_SHEET.getValue().equals(billType) || BizSourceBillTypeEnum.PURCHASE_INQUIRY_SHEET.getValue().equals(billType))) {
            return "未完成";
        }
        if (orderStatusEnum == EXECUTE && BizSourceBillTypeEnum.SALES_INQUIRY_SHEET.getValue().equals(billType)) {
            return "咨询中";
        }
        if (orderStatusEnum == COMPLETED
                && (BizSourceBillTypeEnum.SALES_INQUIRY_SHEET.getValue().equals(billType) || BizSourceBillTypeEnum.PURCHASE_INQUIRY_SHEET.getValue().equals(billType))) {
            return "已完成";
        }
        return orderStatusEnum.getDesc();
    }

    /**
     * @param value 值
     * @return 名称
     */
    public static BizOrderStatusEnum getEnumByValue(Integer value) {
        return KEY_MAP.get(value);
    }

    /**
     * 根据类型获取i18nKey信息
     */
    public static String getI18nKeyByValue(Integer value, Integer billType) {
        for (BizOrderStatusEnum e : values()) {
            if (e.value.equals(value)) {
                if (e.equals(EXECUTE) && BizSourceBillTypeEnum.SALES_INQUIRY_SHEET.getValue().equals(billType)) {
                    return "BizOrderStatusEnum.COUNSELING";
                }
                return e.i18nKey;
            }
        }
        return null;
    }
}
