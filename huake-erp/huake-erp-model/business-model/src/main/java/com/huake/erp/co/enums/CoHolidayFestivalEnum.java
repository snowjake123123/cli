package com.huake.erp.co.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 节假日节日编号枚举（对应 co_holiday.holiday_code）。
 *
 * <p>同一节日的休息日与调休上班日共用同一编号，考勤侧据此把同一节日合并成一条
 * hr_att_holiday，不再依赖名称字符串推断归属。</p>
 *
 * <p>名称口径：co_holiday.name 统一为「{标准节名}」或「{标准节名}补班」，
 * 脏名（除夕、初一…初八、清明、国庆、中秋和国庆等）在同步第三方数据时一次性归一化，
 * 因此本枚举只认标准名，不含任何别名。</p>
 *
 * @author lwk
 * @since 2026-09-22
 */
@Getter
@AllArgsConstructor
public enum CoHolidayFestivalEnum {

    /**
     * 未识别：第三方出现新节日时的兜底，考勤侧按节日本身名称合并
     */
    UNKNOWN(0, "未识别"),
    /**
     * 元旦
     */
    NEW_YEAR(1, "元旦"),
    /**
     * 春节（官方按天命名的除夕、初一至初八统一归入本编号）
     */
    SPRING_FESTIVAL(2, "春节"),
    /**
     * 清明节
     */
    QINGMING(3, "清明节"),
    /**
     * 劳动节
     */
    LABOR_DAY(4, "劳动节"),
    /**
     * 端午节
     */
    DRAGON_BOAT(5, "端午节"),
    /**
     * 中秋节
     */
    MID_AUTUMN(6, "中秋节"),
    /**
     * 国庆节
     */
    NATIONAL_DAY(7, "国庆节"),
    /**
     * 中秋与国庆连休（官方合并命名）
     *
     * <p>名称必须与 co_holiday.name 的标准名逐字一致，否则同步第三方数据时
     * {@link #codeOf(String)} 会解析成 {@link #UNKNOWN}。</p>
     */
    MID_AUTUMN_NATIONAL_DAY(8, "中秋节、国庆节"),
    /**
     * 抗战胜利日（2015 年一次性放假）
     */
    VICTORY_DAY(9, "抗战胜利日");

    /**
     * 补班行名称后缀
     */
    public static final String SWAP_SUFFIX = "补班";

    private final Integer code;

    private final String name;

    /**
     * 按编号解析枚举。
     *
     * @param code 编号，可为 null
     * @return 枚举，未匹配返回 {@link #UNKNOWN}
     */
    public static CoHolidayFestivalEnum fromValue(Integer code) {
        if (code == null) {
            return UNKNOWN;
        }
        for (CoHolidayFestivalEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return UNKNOWN;
    }

    /**
     * 按 co_holiday 名称解析枚举：先去掉「补班」后缀，再精确匹配标准名。
     *
     * @param name 归一化后的节日名称，可为 null
     * @return 枚举，未匹配返回 {@link #UNKNOWN}
     */
    public static CoHolidayFestivalEnum fromName(String name) {
        if (name == null) {
            return UNKNOWN;
        }
        String base = name.endsWith(SWAP_SUFFIX)
                ? name.substring(0, name.length() - SWAP_SUFFIX.length()) : name;
        for (CoHolidayFestivalEnum e : values()) {
            if (e != UNKNOWN && e.name.equals(base)) {
                return e;
            }
        }
        return UNKNOWN;
    }

    /**
     * 按名称取编号。
     *
     * @param name 归一化后的节日名称，可为 null
     * @return 编号，未识别返回 0
     */
    public static Integer codeOf(String name) {
        return fromName(name).getCode();
    }
}
