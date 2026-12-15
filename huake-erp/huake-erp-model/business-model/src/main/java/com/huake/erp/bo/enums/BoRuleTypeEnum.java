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
public enum BoRuleTypeEnum {

    AUTO_RELEASE_RULE(1, "自动释放规则"),

    RECEIVE_RULE(2, "线索领取规则"),

    DEDUPLICATION_RULE(3, "判重规则");

    private Integer code;

    private String desc;

    BoRuleTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    private static final Map<Integer, BoRuleTypeEnum> VALUE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BoRuleTypeEnum::getCode, Function.identity()));

    public static BoRuleTypeEnum getRuleTypeEnum(Integer code) {
        return VALUE_MAP.getOrDefault(code, null);
    }

}
