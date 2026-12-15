package com.huake.erp.mail.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * @author xiaokang
 * @since 2022-11-07
 */
@Getter
@AllArgsConstructor
public enum MailAccountTypeEnum {

    //   -1-虚拟邮箱 1-工作邮箱 0-专用邮箱 2-团队邮箱 3-个人邮箱
    VIRTUAL(-1, "虚拟邮箱"),
    MAJOR(0, "专用邮箱"),
    WORK(1, "工作邮箱"),
    TEAM(2, "团队邮箱"),
    PERSONAL(3, "个人邮箱");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailAccountTypeEnum.values()).map(MailAccountTypeEnum::getKey).toList();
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
