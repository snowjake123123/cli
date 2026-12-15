package com.huake.erp.system.service.holiday;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.ChineseDate;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.model.system.entity.SysCalendarHoliday;
import com.huake.erp.model.system.enums.SysCalendarHolidayDayStatusEnum;
import com.huake.erp.model.system.enums.SysCalendarHolidaySourceTypeEnum;
import com.huake.erp.model.system.enums.SysCalendarHolidayTypeEnum;
import com.huake.erp.system.service.holiday.dto.CalendarHolidayRuleVo;
import com.huake.erp.system.service.holiday.dto.SysCalendarHolidayProviderResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 日历节日规则数据源
 *
 * @author 杨海生
 * @since 2026-05-08
 */
@Slf4j
@Component
public class CalendarHolidayRuleProvider implements SysCalendarHolidayProvider {

    private static final String HOLIDAY_RESOURCE_PATH = "classpath:holiday/calendar_holiday_rules.json";
    private static final String RULE_TYPE_FIXED_MONTH_DAY = "FIXED_MONTH_DAY";
    private static final String RULE_TYPE_NTH_WEEKDAY = "NTH_WEEKDAY";
    private static final String RULE_TYPE_LUNAR_MONTH_DAY = "LUNAR_MONTH_DAY";
    private static final String RULE_TYPE_CHINESE_NEW_YEAR_EVE = "CHINESE_NEW_YEAR_EVE";
    private static final String RULE_TYPE_SOLAR_TERM = "SOLAR_TERM";
    private static final String SOLAR_TERM_QINGMING = "QINGMING";
    private static final String DEFAULT_COUNTRY_ALPHA2 = "GLOBAL";
    private static final String DEFAULT_COUNTRY_NAME_ZH = "全球";
    private static final String DEFAULT_COUNTRY_NAME_EN = "Global";
    private static final String CHINA_COUNTRY_ALPHA2 = "CN";
    private static final String CHINA_COUNTRY_NAME_ZH = "中国";
    private static final String CHINA_COUNTRY_NAME_EN = "China";

    private final ResourcePatternResolver resourcePatternResolver;

    public CalendarHolidayRuleProvider(ResourcePatternResolver resourcePatternResolver) {
        this.resourcePatternResolver = resourcePatternResolver;
    }

    @Override
    public SysCalendarHolidayProviderResult listHolidays(Integer startYear, Integer endYear) {
        SysCalendarHolidayProviderResult result = new SysCalendarHolidayProviderResult();
        List<SysCalendarHoliday> holidays = Lists.newArrayList();
        try {
            Resource resource = resourcePatternResolver.getResource(HOLIDAY_RESOURCE_PATH);
            if (!resource.exists()) {
                result.setComplete(false);
                log.warn("指定节日规则文件不存在，path={}", HOLIDAY_RESOURCE_PATH);
                return result;
            }
            List<CalendarHolidayRuleVo> rules = readRules(resource);
            if (CollUtil.isEmpty(rules)) {
                result.setHolidays(holidays);
                return result;
            }
            for (Integer year = startYear; year <= endYear; year++) {
                for (CalendarHolidayRuleVo rule : rules) {
                    try {
                        SysCalendarHolidaySourceTypeEnum sourceType = resolveSourceType(rule);
                        List<LocalDate> holidayDates = resolveHolidayDates(rule, year);
                        if (CollUtil.isEmpty(holidayDates)) {
                            throw new IllegalArgumentException(CharSequenceUtil.format(
                                    "节日规则未生成日期，holidayCode={}, year={}", rule.getHolidayCode(), year));
                        }
                        for (LocalDate holidayDate : holidayDates) {
                            SysCalendarHoliday holiday = buildHoliday(rule, holidayDate, sourceType);
                            holidays.add(holiday);
                        }
                    } catch (Exception e) {
                        result.setComplete(false);
                        log.warn("节日规则生成日期失败，holidayCode={}, year={}",
                                Objects.isNull(rule) ? null : rule.getHolidayCode(), year, e);
                        continue;
                    }
                }
            }
        } catch (Exception e) {
            result.setComplete(false);
            log.error("读取节日规则失败", e);
        }
        result.setHolidays(holidays);
        return result;
    }

    private List<CalendarHolidayRuleVo> readRules(Resource resource) throws IOException {
        String content;
        try (InputStream inputStream = resource.getInputStream()) {
            content = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
        if (CharSequenceUtil.isBlank(content)) {
            return Lists.newArrayList();
        }
        return JSON.parseArray(content, CalendarHolidayRuleVo.class);
    }

    private SysCalendarHoliday buildHoliday(CalendarHolidayRuleVo rule,
                                            LocalDate holidayLocalDate,
                                            SysCalendarHolidaySourceTypeEnum sourceType) {
        if (Objects.isNull(rule)
                || CharSequenceUtil.isBlank(rule.getHolidayCode())
                || CharSequenceUtil.isBlank(rule.getHolidayNameZh())
                || CharSequenceUtil.isBlank(rule.getHolidayNameEn())) {
            throw new IllegalArgumentException("节日规则缺少必要字段");
        }
        String holidayDateText = holidayLocalDate.toString();
        Integer holidayType = resolveHolidayType(rule.getHolidayType());
        SysCalendarHoliday holiday = new SysCalendarHoliday();
        holiday.setHolidayId(IdWorker.getId());
        holiday.setHolidayDate(DateUtil.parse(holidayDateText, DatePattern.NORM_DATE_PATTERN));
        holiday.setHolidayYear(holidayLocalDate.getYear());
        holiday.setHolidayNameZh(rule.getHolidayNameZh());
        holiday.setHolidayNameEn(rule.getHolidayNameEn());
        holiday.setLocalName(CharSequenceUtil.blankToDefault(rule.getLocalName(), rule.getHolidayNameZh()));
        holiday.setCountryAlpha2(resolveCountryAlpha2(rule, sourceType));
        holiday.setCountryNameZh(resolveCountryNameZh(rule, sourceType));
        holiday.setCountryNameEn(resolveCountryNameEn(rule, sourceType));
        holiday.setGlobalFlag(!Boolean.FALSE.equals(rule.getGlobalFlag()));
        holiday.setHolidayType(holidayType);
        holiday.setDayStatus(SysCalendarHolidayDayStatusEnum.NONE.getValue());
        holiday.setSourceType(sourceType.getValue());
        holiday.setSourceKey(buildSourceKey(rule, holiday, holidayDateText, sourceType));
        holiday.setAllDay(true);
        holiday.setEnableFlag(true);
        holiday.setSortNo(resolveSortNo(rule, sourceType, holidayType));
        return holiday;
    }

    private List<LocalDate> resolveHolidayDates(CalendarHolidayRuleVo rule, Integer year) {
        if (Objects.isNull(rule)) {
            throw new IllegalArgumentException("节日规则不能为空");
        }
        if (CharSequenceUtil.isBlank(rule.getRuleType())) {
            throw new IllegalArgumentException(CharSequenceUtil.format(
                    "节日规则缺少规则类型，holidayCode={}", rule.getHolidayCode()));
        }
        if (RULE_TYPE_FIXED_MONTH_DAY.equals(rule.getRuleType())) {
            return resolveFixedMonthDay(rule, year);
        }
        if (RULE_TYPE_NTH_WEEKDAY.equals(rule.getRuleType())) {
            return resolveNthWeekday(rule, year);
        }
        if (RULE_TYPE_LUNAR_MONTH_DAY.equals(rule.getRuleType())) {
            return resolveLunarMonthDay(rule, year);
        }
        if (RULE_TYPE_CHINESE_NEW_YEAR_EVE.equals(rule.getRuleType())) {
            return resolveChineseNewYearEve(rule, year);
        }
        if (RULE_TYPE_SOLAR_TERM.equals(rule.getRuleType())) {
            return resolveSolarTerm(rule, year);
        }
        throw new IllegalArgumentException(CharSequenceUtil.format(
                "节日规则类型不支持，holidayCode={}, ruleType={}", rule.getHolidayCode(), rule.getRuleType()));
    }

    private List<LocalDate> resolveFixedMonthDay(CalendarHolidayRuleVo rule, Integer year) {
        if (Objects.isNull(rule.getMonth()) || Objects.isNull(rule.getDay())) {
            throw new IllegalArgumentException(CharSequenceUtil.format(
                    "固定日期节日规则缺少月日，holidayCode={}", rule.getHolidayCode()));
        }
        return Lists.newArrayList(LocalDate.of(year, rule.getMonth(), rule.getDay()));
    }

    private List<LocalDate> resolveNthWeekday(CalendarHolidayRuleVo rule, Integer year) {
        if (Objects.isNull(rule.getMonth())
                || Objects.isNull(rule.getWeekOfMonth())
                || Objects.isNull(rule.getDayOfWeek())) {
            throw new IllegalArgumentException(CharSequenceUtil.format(
                    "第N个星期节日规则缺少参数，holidayCode={}", rule.getHolidayCode()));
        }
        LocalDate firstDay = LocalDate.of(year, rule.getMonth(), 1);
        int offsetDay = rule.getDayOfWeek() - firstDay.getDayOfWeek().getValue();
        if (offsetDay < 0) {
            offsetDay += 7;
        }
        LocalDate holidayDate = firstDay.plusDays(offsetDay + (long) (rule.getWeekOfMonth() - 1) * 7);
        if (holidayDate.getMonthValue() != rule.getMonth()) {
            throw new IllegalArgumentException(CharSequenceUtil.format(
                    "第N个星期节日规则生成日期越界，holidayCode={}, year={}", rule.getHolidayCode(), year));
        }
        return Lists.newArrayList(holidayDate);
    }

    private List<LocalDate> resolveLunarMonthDay(CalendarHolidayRuleVo rule, Integer year) {
        if (Objects.isNull(rule.getMonth()) || Objects.isNull(rule.getDay())) {
            throw new IllegalArgumentException(CharSequenceUtil.format(
                    "农历日期节日规则缺少月日，holidayCode={}", rule.getHolidayCode()));
        }
        if (rule.getMonth() < 1 || rule.getMonth() > 12) {
            throw new IllegalArgumentException(CharSequenceUtil.format(
                    "农历日期节日规则月份不支持，holidayCode={}, month={}", rule.getHolidayCode(), rule.getMonth()));
        }
        List<LocalDate> holidayDates = Lists.newArrayList();
        addLunarDateIfInGregorianYear(holidayDates, year - 1, rule.getMonth(), rule.getDay(), year);
        addLunarDateIfInGregorianYear(holidayDates, year, rule.getMonth(), rule.getDay(), year);
        return holidayDates;
    }

    private List<LocalDate> resolveChineseNewYearEve(CalendarHolidayRuleVo rule, Integer year) {
        List<LocalDate> holidayDates = Lists.newArrayList();
        addChineseNewYearEveIfInGregorianYear(holidayDates, year, year);
        addChineseNewYearEveIfInGregorianYear(holidayDates, year + 1, year);
        return holidayDates;
    }

    private List<LocalDate> resolveSolarTerm(CalendarHolidayRuleVo rule, Integer year) {
        if (!isQingmingRule(rule)) {
            throw new IllegalArgumentException(CharSequenceUtil.format(
                    "节气节日规则仅支持清明，holidayCode={}, solarTermCode={}",
                    rule.getHolidayCode(), rule.getSolarTermCode()));
        }
        return Lists.newArrayList(LocalDate.of(year, 4, resolveQingmingDay(year)));
    }

    private LocalDate toLocalDate(Date date) {
        return LocalDate.parse(DateUtil.format(date, DatePattern.NORM_DATE_PATTERN));
    }

    private void addLunarDateIfInGregorianYear(List<LocalDate> holidayDates,
                                               Integer chineseYear,
                                               Integer chineseMonth,
                                               Integer chineseDay,
                                               Integer targetGregorianYear) {
        ChineseDate chineseDate = new ChineseDate(chineseYear, chineseMonth, chineseDay, false);
        LocalDate holidayDate = toLocalDate(chineseDate.getGregorianDate());
        if (Objects.equals(targetGregorianYear, holidayDate.getYear())) {
            holidayDates.add(holidayDate);
        }
    }

    private void addChineseNewYearEveIfInGregorianYear(List<LocalDate> holidayDates,
                                                       Integer chineseYear,
                                                       Integer targetGregorianYear) {
        ChineseDate chineseDate = new ChineseDate(chineseYear, 1, 1, false);
        LocalDate holidayDate = toLocalDate(DateUtil.offsetDay(chineseDate.getGregorianDate(), -1));
        if (Objects.equals(targetGregorianYear, holidayDate.getYear())) {
            holidayDates.add(holidayDate);
        }
    }

    private boolean isQingmingRule(CalendarHolidayRuleVo rule) {
        return CharSequenceUtil.equalsIgnoreCase(SOLAR_TERM_QINGMING, rule.getSolarTermCode())
                || Objects.equals("清明", rule.getSolarTermCode());
    }

    private int resolveQingmingDay(Integer year) {
        int shortYear = year % 100;
        double centuryConstant = year >= 2000 ? 4.81 : 5.59;
        return (int) (shortYear * 0.2422 + centuryConstant) - shortYear / 4;
    }

    private SysCalendarHolidaySourceTypeEnum resolveSourceType(CalendarHolidayRuleVo rule) {
        SysCalendarHolidaySourceTypeEnum sourceType = SysCalendarHolidaySourceTypeEnum.getByCode(rule.getSourceTypeCode());
        if (SysCalendarHolidaySourceTypeEnum.SPECIFIED_RULE.equals(sourceType)
                || SysCalendarHolidaySourceTypeEnum.CN_STATIC_RULE.equals(sourceType)) {
            return sourceType;
        }
        if (CharSequenceUtil.isBlank(rule.getSourceTypeCode())) {
            return SysCalendarHolidaySourceTypeEnum.SPECIFIED_RULE;
        }
        throw new IllegalArgumentException(CharSequenceUtil.format(
                "节日规则来源不支持，holidayCode={}, sourceTypeCode={}",
                rule.getHolidayCode(), rule.getSourceTypeCode()));
    }

    private Integer resolveHolidayType(Integer holidayType) {
        SysCalendarHolidayTypeEnum holidayTypeEnum = SysCalendarHolidayTypeEnum.getByValue(holidayType);
        return Objects.isNull(holidayTypeEnum) ? SysCalendarHolidayTypeEnum.OBSERVANCE.getValue() : holidayTypeEnum.getValue();
    }

    private String resolveCountryAlpha2(CalendarHolidayRuleVo rule, SysCalendarHolidaySourceTypeEnum sourceType) {
        if (CharSequenceUtil.isNotBlank(rule.getCountryAlpha2())) {
            return rule.getCountryAlpha2();
        }
        return SysCalendarHolidaySourceTypeEnum.CN_STATIC_RULE.equals(sourceType) ? CHINA_COUNTRY_ALPHA2 : DEFAULT_COUNTRY_ALPHA2;
    }

    private String resolveCountryNameZh(CalendarHolidayRuleVo rule, SysCalendarHolidaySourceTypeEnum sourceType) {
        if (CharSequenceUtil.isNotBlank(rule.getCountryNameZh())) {
            return rule.getCountryNameZh();
        }
        return SysCalendarHolidaySourceTypeEnum.CN_STATIC_RULE.equals(sourceType) ? CHINA_COUNTRY_NAME_ZH : DEFAULT_COUNTRY_NAME_ZH;
    }

    private String resolveCountryNameEn(CalendarHolidayRuleVo rule, SysCalendarHolidaySourceTypeEnum sourceType) {
        if (CharSequenceUtil.isNotBlank(rule.getCountryNameEn())) {
            return rule.getCountryNameEn();
        }
        return SysCalendarHolidaySourceTypeEnum.CN_STATIC_RULE.equals(sourceType) ? CHINA_COUNTRY_NAME_EN : DEFAULT_COUNTRY_NAME_EN;
    }

    private Integer resolveSortNo(CalendarHolidayRuleVo rule,
                                  SysCalendarHolidaySourceTypeEnum sourceType,
                                  Integer holidayType) {
        if (Objects.nonNull(rule.getSortNo())) {
            return rule.getSortNo();
        }
        Integer defaultSortNo = SysCalendarHolidayTypeEnum.getDefaultSortNo(holidayType);
        return SysCalendarHolidaySourceTypeEnum.SPECIFIED_RULE.equals(sourceType) ? defaultSortNo + 200 : defaultSortNo;
    }

    private String buildSourceKey(CalendarHolidayRuleVo rule,
                                  SysCalendarHoliday holiday,
                                  String holidayDateText,
                                  SysCalendarHolidaySourceTypeEnum sourceType) {
        if (SysCalendarHolidaySourceTypeEnum.CN_STATIC_RULE.equals(sourceType)) {
            return CharSequenceUtil.format("{}:{}:{}:{}:{}",
                    sourceType.getCode(),
                    holiday.getCountryAlpha2(),
                    holidayDateText,
                    holiday.getHolidayType(),
                    holiday.getHolidayNameZh());
        }
        return CharSequenceUtil.format("{}:{}:{}",
                sourceType.getCode(), rule.getHolidayCode(), holidayDateText);
    }
}
