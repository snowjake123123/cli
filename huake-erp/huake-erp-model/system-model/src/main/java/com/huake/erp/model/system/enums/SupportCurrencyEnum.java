package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 实时汇率支持的币别
 *
 * @author jiangzc
 * @since 2024-10-19
 */
@Getter
@AllArgsConstructor
public enum SupportCurrencyEnum {
    CNY(0, "人民币", "CNY"),
    USD(1, "美元", "USD"),
    EUR(2, "欧元", "EUR"),
    HKD(3, "港币", "HKD"),
    GBP(4, "英镑", "GBP"),
    JPY(5, "日元", "JPY"),
    AUD(6, "澳大利亚元", "AUD"),
    NZD(7, "新西兰元", "NZD"),
    SGD(8, "新加坡元", "SGD"),
    CHF(9, "瑞士法郎", "CHF"),
    CAD(10, "加拿大元", "CAD"),
    //    MOP(11, "-澳门元-", "MOP"),
    MYR(12, "林吉特", "MYR"),
    RUB(13, "卢布", "RUB"),
    ZAR(14, "南非兰特", "ZAR"),
    KRW(15, "韩国元", "KRW"),
    AED(16, "阿联酋迪拉姆", "AED"),
    SAR(17, "沙特里亚尔", "SAR"),
    //    HUF(18, "-匈牙利福林-", "HUF"),
    PLN(19, "波兰兹罗提", "PLN"),
    DKK(20, "丹麦克朗", "DKK"),
    SEK(21, "瑞典克朗", "SEK"),
    NOK(22, "挪威克朗", "NOK"),
    TRY(23, "土耳其里拉", "TRY"),
    MXN(24, "墨西哥比索", "MXN"),
    THB(25, "泰国铢", "THB");

    /**
     * 货币中文名称 (也作为排序使用)
     */
    private final Integer currencyId;

    /**
     * 货币中文名称
     */
    private final String currencyNameCn;

    /**
     * 货币英文简称
     */
    private final String currencyNameEn;


    private static final List<String> STATUS_ENUM_VALUE_LIST = Arrays.stream(SupportCurrencyEnum.values())
            .map(SupportCurrencyEnum::getCurrencyNameCn).toList();

    private static final List<String> STATUS_ENUM_EN_VALUE_LIST = Arrays.stream(SupportCurrencyEnum.values())
            .map(SupportCurrencyEnum::getCurrencyNameEn).toList();

    private static final Map<String, SupportCurrencyEnum> CN_NAME_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(SupportCurrencyEnum::getCurrencyNameCn, Function.identity()));

    private static final Map<String, SupportCurrencyEnum> EN_NAME_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(SupportCurrencyEnum::getCurrencyNameEn, Function.identity()));


    /**
     * 用币别中文名转换枚举类
     *
     * @return #{@link SupportCurrencyEnum}
     */
    public static SupportCurrencyEnum parseValueByCnName(String currencyNameCn) {
        return CN_NAME_MAP.get(currencyNameCn);
    }

    /**
     * 用币别英文名转换枚举类
     *
     * @return #{@link SupportCurrencyEnum}
     */
    public static SupportCurrencyEnum parseValueByEnName(String currencyNameEn) {
        if (!EN_NAME_MAP.containsKey(currencyNameEn)) {
            throw new IllegalArgumentException("暂不支持的币别，请重新选择");
        }
        return EN_NAME_MAP.get(currencyNameEn);
    }

    /**
     * 检查枚举合法性
     *
     * @param currencyNameCn 角色类型
     * @return true or false
     */
    public static Boolean checkValue(String currencyNameCn) {
        return STATUS_ENUM_VALUE_LIST.contains(currencyNameCn);
    }

    /**
     * 检查枚举合法性
     *
     * @param currencyNameEn 币别英文
     * @return true or false
     */
    public static Boolean checkValueWithEn(String currencyNameEn) {
        return STATUS_ENUM_EN_VALUE_LIST.contains(currencyNameEn);
    }
}
