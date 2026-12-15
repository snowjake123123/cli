package com.huake.erp.bo.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 重复字段枚举
 *
 * @author lwk
 * @date 2025/03/07
 */
@Getter
public enum BoDuplicationFieldEnum {
    CUSTOMER_NAME(1, "customer_name", "customerName", "客户名称"),

    CONTACT_NAME(2, "contact_name", "contactName", "联系人"),

    EMAIL(3, "email", "email", "邮箱"),

    PHONE(4, "phone", "phone", "联系电话");

    private final Integer code;
    private final String column;
    private final String field;
    private final String desc;

    BoDuplicationFieldEnum(Integer code, String column, String field, String desc) {
        this.code = code;
        this.column = column;
        this.field = field;
        this.desc = desc;
    }

    private static final Map<Integer, BoDuplicationFieldEnum> VALUE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BoDuplicationFieldEnum::getCode, Function.identity()));

    public static BoDuplicationFieldEnum getDuplicationFieldByCode(Integer code) {
        return VALUE_MAP.getOrDefault(code, null);
    }
}
