package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 试用申请审核状态枚举
 *
 * @author lwk
 * @date 2025/08/25
 */
@Getter
@AllArgsConstructor
public enum ApplyAuditStatusEnum {

    /**
     * 待审核
     */
    PENDING(1, "待审核"),

    /**
     * 拒绝
     */
    REJECT(2, "拒绝"),

    /**
     * 同意
     */
    AGREE(3, "同意");

    private static final List<Integer> ALL_VALUE_LIST =
            Arrays.stream(ApplyAuditStatusEnum.values()).map(ApplyAuditStatusEnum::getValue).toList();

    private final Integer value;
    private final String description;

    /**
     * 检查枚举合法性
     *
     * @param value v
     * @return true
     */
    public static Boolean checkValue(Integer value) {
        return ALL_VALUE_LIST.contains(value);
    }
}
