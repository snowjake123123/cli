package com.huake.erp.bo.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 线索规则类型枚举
 *
 * @author lwk
 * @date 2025/03/06
 */
@Getter
public enum BoReviceRuleEnum {
    RELEASE_NO_CREATE_RECEIVE(1, "释放N天内，不允许创建人领取"),

    RELEASE_NO_OWNER_RECEIVE(2, "释放N天内，不允许原所属人领取");

    private Integer code;

    private String desc;

    BoReviceRuleEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    private static final Map<Integer, BoReviceRuleEnum> VALUE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BoReviceRuleEnum::getCode, Function.identity()));

    public static BoReviceRuleEnum getReviceRuleByCode(Integer code) {
        return VALUE_MAP.getOrDefault(code, null);
    }
}
