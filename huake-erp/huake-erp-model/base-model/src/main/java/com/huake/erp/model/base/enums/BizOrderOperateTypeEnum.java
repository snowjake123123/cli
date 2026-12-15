package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author kimi
 * @since 2023-02-08
 **/
@Getter
@AllArgsConstructor
public enum BizOrderOperateTypeEnum {
    GENERATED(0, "生成", "BizOrderOperateTypeEnum.GENERATED"),
    INSERT(1, "新增", "BizOrderOperateTypeEnum.ADD"),
    UPDATE(2, "修改", "BizOrderOperateTypeEnum.EDIT"),
    SUBMIT(3, "提交", "BizOrderOperateTypeEnum.SUBMIT"),
    CLOSED(4, "关闭", "BizOrderOperateTypeEnum.CLOSED"),
    CANCEL(5, "作废", "BizOrderOperateTypeEnum.CANCEL"),
    TO_CANCEL(6, "发起作废", "BizOrderOperateTypeEnum.TO_CANCEL"),
    REVOKE(7, "撤回", "BizOrderOperateTypeEnum.REVOKE"),
    TO_CLOSE(8, "发起关闭", "BizOrderOperateTypeEnum.TO_CLOSE"),
    START_APPROVAL(9, "发起审核", "BizOrderOperateTypeEnum.START_APPROVAL"),
    APPROVAL_AGREE(10, "审核通过", "BizOrderOperateTypeEnum.APPROVAL_AGREE"),
    APPROVAL_REJECT(11, "审核驳回", "BizOrderOperateTypeEnum.APPROVAL_REJECT"),
    COMPLETE_ORDER(12, "订单完成", "BizOrderOperateTypeEnum.COMPLETE_ORDER"),
    QUOTATION(13, "报价", "BizOrderOperateTypeEnum.QUOTATION"),
    REJECT_CANCEL(14, "驳回作废", "BizOrderOperateTypeEnum.REJECT_CANCEL"),
    REJECT_CLOSE(15, "驳回关闭", "BizOrderOperateTypeEnum.REJECT_CLOSE"),
    REVOKE_CANCEL(16, "撤回作废", "BizOrderOperateTypeEnum.REVOKE_CANCEL"),
    REVOKE_CLOSE(17, "撤回关闭", "BizOrderOperateTypeEnum.REVOKE_CLOSE"),
    DELETE(18, "删除", "BizOrderOperateTypeEnum.DELETE"),
    CHANGE(19, "变更", "BizOrderOperateTypeEnum.CHANGE"),
    MERGE(20, "合并", "BizOrderOperateTypeEnum.MERGE");

    private final Integer value;

    private final String operateType;

    private final String i18nKey;


    private static final Map<Integer, BizOrderOperateTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizOrderOperateTypeEnum::getValue, Function.identity()));

    /**
     * 获取值集合
     */
    private static final List<Integer> OPERATE_TYPE_ENUM_VALUE_LIST =
            Arrays.stream(BizOrderOperateTypeEnum.values()).map(BizOrderOperateTypeEnum::getValue).toList();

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
     * 是否属于关闭操作
     *
     * @return 是否属于关闭操作
     */
    public boolean isClose() {
        return this.value.equals(CLOSED.value);
    }

    /**
     * 是否属于作废操作
     *
     * @return 是否属于关闭操作
     */
    public Boolean isCancel() {
        return this.value.equals(CANCEL.value);
    }


    /**
     * @param value 值
     * @return 名称
     */
    public static BizOrderOperateTypeEnum getEnumByValue(Integer value) {
        return KEY_MAP.get(value);
    }

    /**
     * 根据类型获取i18nKey信息
     */
    public static String getI18nKeyByValue(Integer value) {
        for (BizOrderOperateTypeEnum e : values()) {
            if (e.value.equals(value)) {
                return e.i18nKey;
            }
        }
        return null;
    }
}
