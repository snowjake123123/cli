package com.huake.erp.mail.enums;


import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 限制建档邮箱类型
 *
 * @author xiaokang
 * @since 2024-04-23
 */
@Getter
@AllArgsConstructor
public enum MailRestrictArchiveTypeEnum {

    SYSTEM_BUILD_IN_MAIL(0, "系统预置"),
    INSIDE_MAIL(1, "内部邮箱"),
    USER_ADD_MAIL(2, "用户录入");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailRestrictArchiveTypeEnum.values()).map(MailRestrictArchiveTypeEnum::getKey).toList();

    private final int key;
    private final String value;


    /**
     * 检查枚举合法性
     *
     * @param value 邮箱类型
     * @return #{@link Boolean}
     */
    public static Boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }

}
