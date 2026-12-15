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
public enum BoReleaseRuleEnum {
    CREATE_NO_ALLOT(1, "创建N天，未分配"),

    RECEIVE_NO_CUSTOMER(2, "获取N天，未转成客户"),

    RECEIVE_NO_FOLLOW(3, "获取3天，无跟进记录"),

    RECEIVE_IS_INVALID(4, "获取3天，线索阶段为无效线索");

    private Integer code;

    private String desc;

    BoReleaseRuleEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }


    private static final Map<Integer, BoReleaseRuleEnum> VALUE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BoReleaseRuleEnum::getCode, Function.identity()));

    public static BoReleaseRuleEnum getReleaseRuleByCode(Integer code) {
        return VALUE_MAP.getOrDefault(code, null);
    }
}
