package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * @author kimi
 * @since 2023-02-08
 **/
@Getter
@AllArgsConstructor
public enum BizOrderIsCancelEnum {
    NORMAL(0, "正常"),
    CANCEL(1, "作废"),
    CLOSE(2, "关闭");

    /**
     * 获取值集合
     */
    private static final List<Integer> VALUE_LIST =
            Arrays.stream(BizOrderIsCancelEnum.values()).map(BizOrderIsCancelEnum::getValue).toList();
    private final Integer value;
    private final String desc;

    /**
     * 检查枚举合法性
     *
     * @param value 操作类型
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return VALUE_LIST.contains(value);
    }

    public static Integer convert(BizOrderOperateTypeEnum operateTypeEnum) {
        if (BizOrderOperateTypeEnum.CANCEL.equals(operateTypeEnum)) {
            return BizOrderIsCancelEnum.CANCEL.getValue();
        } else if (BizOrderOperateTypeEnum.CLOSED.equals(operateTypeEnum)) {
            return BizOrderIsCancelEnum.CLOSE.getValue();
        } else {
            throw new RuntimeException("操作类型不合法");
        }
    }

}
