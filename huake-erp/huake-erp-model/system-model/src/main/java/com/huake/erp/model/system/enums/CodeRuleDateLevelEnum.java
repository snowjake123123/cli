package com.huake.erp.model.system.enums;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 编码规则日期类型等级枚举
 *
 * @author xiaokang
 * @since 2025-06-10
 */
@Getter
@AllArgsConstructor
public enum CodeRuleDateLevelEnum {


    DAY(1, 1, "D"),

    YEAR_MOUTH_DAY(2, 1, "yyMMdd"),

    YEAR_WEEK(3, 2, "yyww"),

    YEAR_MOUTH(4, 3, "yyMM"),

    YEAR_QUARTER(5, 4, "yyQ"),

    YEAR(6, 5, "yy");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(CodeRuleDateLevelEnum.values()).map(CodeRuleDateLevelEnum::getLevel).toList();


    private static final Map<Integer, CodeRuleDateLevelEnum> VALUE_MAP = Arrays.stream(values()).collect(Collectors.toMap(CodeRuleDateLevelEnum::getLevel, Function.identity()));

    private final Integer level;

    private final Integer minResetCycle;

    private final String datePattern;


    /**
     * 检查枚举合法性
     *
     * @param value v
     * @return boolean
     */
    public static Boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }


    public static CodeRuleDateLevelEnum getEnumByValue(Integer value) {
        return VALUE_MAP.get(value);
    }

    public static void main(String[] args) {
        System.out.println(DateUtil.format(new Date(), DatePattern.createFormatter("yyQ")));
        System.out.println(DateUtil.format(new Date(), DatePattern.createFormatter("yyMMdd")));
        System.out.println(DateUtil.format(new Date(), DatePattern.createFormatter("d")));
        System.out.println(DateUtil.format(new Date(), DatePattern.createFormatter("yyww")));
        System.out.println(DateUtil.format(new Date(), DatePattern.createFormatter("yyMM")));
        System.out.println(DateUtil.format(new Date(), DatePattern.createFormatter("yy")));
        for (CodeRuleDateLevelEnum dateLevelEnum : CodeRuleDateLevelEnum.values()) {
            System.out.println(dateLevelEnum.getDatePattern() + "----" + DateUtil.format(new Date(), DatePattern.createFormatter(dateLevelEnum.getDatePattern())));
        }
    }

}
