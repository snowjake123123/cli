package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * @author kimi
 * @since 2023-02-08
 **/
@Getter
@AllArgsConstructor
public enum OperateTypeEnum {
    EDIT(0, "修改", "OperateTypeEnum.EDIT"),
    ADD(1, "新增", "OperateTypeEnum.ADD"),
    DEL(2, "删除", "OperateTypeEnum.DEL"),
    PERMANENT_DEL(12, "彻底删除", "OperateTypeEnum.PERMANENT_DEL"),
    RELEASE(3, "释放", "OperateTypeEnum.RELEASE"),
    MERGE(4, "合并", "OperateTypeEnum.MERGE"),
    RECEIVE(5, "领取", "OperateTypeEnum.RECEIVE"),
    MOVE_CUSTOMER_POOL(6, "移至静默客户", "OperateTypeEnum.MOVE_CUSTOMER_POOL"),
    MOVE_BLACKLIST(7, "移至黑名单", "OperateTypeEnum.MOVE_BLACKLIST"),
    IMPORT(8, "导入", "OperateTypeEnum.IMPORT"),
    ALLOT(10, "分配", "OperateTypeEnum.ALLOT"),
    MOVE_OPEN_POOL(11, "移至公海客户", "OperateTypeEnum.MOVE_OPEN_POOL");

    public static final List<Integer> CRM_OPERATION_RECORD_VISIBLE_TYPE_VALUES =
            Stream.of(ADD, DEL, PERMANENT_DEL, RELEASE, RECEIVE, ALLOT, MERGE, IMPORT, MOVE_OPEN_POOL, MOVE_CUSTOMER_POOL, MOVE_BLACKLIST)
                    .map(OperateTypeEnum::getValue).toList();
    /**
     * 获取值集合
     */
    private static final List<Integer> OPERATE_TYPE_ENUM_VALUE_LIST =
            Arrays.stream(OperateTypeEnum.values()).map(OperateTypeEnum::getValue).toList();
    private final Integer value;
    private final String operateType;
    private final String i18nKey;

    /**
     * 检查枚举合法性
     *
     * @param value 操作类型
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return OPERATE_TYPE_ENUM_VALUE_LIST.contains(value);
    }

    /**
     * 根据类型获取i18nKey信息
     */
    public static String getI18nKeyByValue(Integer value) {
        for (OperateTypeEnum e : values()) {
            if (e.value.equals(value)) {
                return e.i18nKey;
            }
        }
        return "";
    }

}
