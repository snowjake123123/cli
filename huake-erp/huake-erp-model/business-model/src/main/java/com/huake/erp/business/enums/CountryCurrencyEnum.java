package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author xiaokang
 * @since 2023-03-14
 */
@Getter
@AllArgsConstructor
public enum CountryCurrencyEnum {

    CNY(1, "人民币", "CNY"),
    AED(2, "阿联酋迪拉姆", "AED"),
    AUD(3, "澳大利亚元", "AUD"),
    BRL(4, "巴西里亚尔", "BRL"),
    CAD(5, "加拿大元", "CAD"),
    CHF(6, "瑞士法郎", "CHF"),
    DDK(7, "丹麦克朗", "DDK"),
    EUR(8, "欧元", "EUR"),
    GBP(9, "英镑", "GBP"),
    HKD(10, "港币", "HKD"),
    IDR(11, "印尼卢比", "IDR"),
    INR(12, "印度卢比", "INR"),
    JPY(13, "日元", "JPY"),
    KRW(14, "韩国元", "KRW"),
    MOP(15, "澳门元", "MOP"),
    MYR(16, "林吉特", "MYR"),
    NOK(17, "挪威克朗", "NOK"),
    NZD(18, "新西兰元", "NZD"),
    PHP(19, "菲律宾比索", "PHP"),
    RUB(20, "卢布", "RUB"),
    SAR(21, "沙特里亚尔", "SAR"),
    SEK(22, "瑞典克朗", "SEK"),
    SGD(23, "新加坡元", "SGD"),
    THB(24, "泰国铢", "THB"),
    TRY(25, "土耳其里拉", "TRY"),
    TWD(26, "新台币", "TWD"),
    USD(27, "美元", "USD"),
    ZAR(28, "南非兰特", "ZAR");

    private static final List<String> STATUS_ENUM_VALUE_LIST = Arrays.stream(CountryCurrencyEnum.values())
            .map(CountryCurrencyEnum::getCurrencyNameCn).toList();
    private static final Map<String, CountryCurrencyEnum> CN_NAME_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(CountryCurrencyEnum::getCurrencyNameCn, Function.identity()));

    private static final Map<String, CountryCurrencyEnum> EN_NAME_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(CountryCurrencyEnum::getCurrencyNameEn, Function.identity()));

    /**
     * 货币中文名称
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


    /**
     * 用币别中文名转换枚举类
     *
     * @return #{@link CountryCurrencyEnum}
     */
    public static CountryCurrencyEnum parseValueByCnName(String currencyNameCn) {
        return CN_NAME_MAP.get(currencyNameCn);
    }

    /**
     * 用币别英文名转换枚举类
     *
     * @return #{@link CountryCurrencyEnum}
     */
    public static CountryCurrencyEnum parseValueByEnName(String currencyNameEn) {
        if (!EN_NAME_MAP.containsKey(currencyNameEn)) {
            throw new IllegalArgumentException("非法的币别code");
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

}
