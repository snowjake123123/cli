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
public enum MailSettingTypeEnum {

    //    业务类型 0-限制建档 1-建档例外 2-黑名单 3-自动清理
    RESTRICT(0, "限制建档"),
    EXCEPTION(1, "建档例外"),
    BLACK(2, "黑名单"),
    CLEAR(3, "自动清理");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailSettingTypeEnum.values()).map(MailSettingTypeEnum::getKey).toList();
    private final int key;
    private final String value;


    /**
     * 检查枚举合法性
     *
     * @param value 业务类型
     * @return #{@link Boolean}
     */
    public static Boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }

}
