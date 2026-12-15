package com.huake.erp.system.service.holiday;

import cn.hutool.core.collection.CollUtil;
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
import com.huake.erp.system.service.holiday.dto.ChinaHolidayConfigVo;
import com.huake.erp.system.service.holiday.dto.SysCalendarHolidayProviderResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 中国官方调休配置数据源
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Slf4j
@Component
public class ChinaOfficialAdjustHolidayProvider implements SysCalendarHolidayProvider {

    private static final String HOLIDAY_RESOURCE_PATTERN = "classpath*:holiday/china_adjust_*.json";
    private static final Pattern HOLIDAY_YEAR_PATTERN = Pattern.compile("china_adjust_(\\d{4})\\.json");

    private final ResourcePatternResolver resourcePatternResolver;

    public ChinaOfficialAdjustHolidayProvider(ResourcePatternResolver resourcePatternResolver) {
        this.resourcePatternResolver = resourcePatternResolver;
    }

    @Override
    public SysCalendarHolidayProviderResult listHolidays(Integer startYear, Integer endYear) {
        SysCalendarHolidayProviderResult result = new SysCalendarHolidayProviderResult();
        List<SysCalendarHoliday> holidays = Lists.newArrayList();
        try {
            Resource[] resources = resourcePatternResolver.getResources(HOLIDAY_RESOURCE_PATTERN);
            for (Resource resource : resources) {
                Integer resourceYear = extractResourceYear(resource);
                if (Objects.isNull(resourceYear) || resourceYear < startYear || resourceYear > endYear) {
                    continue;
                }
                List<ChinaHolidayConfigVo> configs = readConfigs(resource);
                if (CollUtil.isEmpty(configs)) {
                    continue;
                }
                for (ChinaHolidayConfigVo config : configs) {
                    SysCalendarHoliday holiday = buildHoliday(config);
                    if (Objects.isNull(holiday)) {
                        continue;
                    }
                    holidays.add(holiday);
                }
            }
        } catch (Exception e) {
            result.setComplete(false);
            log.error("读取中国官方调休配置失败", e);
        }
        result.setHolidays(holidays);
        return result;
    }

    private Integer extractResourceYear(Resource resource) {
        String filename = resource.getFilename();
        if (CharSequenceUtil.isBlank(filename)) {
            return null;
        }
        Matcher matcher = HOLIDAY_YEAR_PATTERN.matcher(filename);
        if (!matcher.matches()) {
            log.warn("中国官方调休配置文件名不符合规范，filename={}", filename);
            return null;
        }
        return Integer.valueOf(matcher.group(1));
    }

    private List<ChinaHolidayConfigVo> readConfigs(Resource resource) throws IOException {
        String content;
        try (InputStream inputStream = resource.getInputStream()) {
            content = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
        if (CharSequenceUtil.isBlank(content)) {
            return Lists.newArrayList();
        }
        return JSON.parseArray(content, ChinaHolidayConfigVo.class);
    }

    private SysCalendarHoliday buildHoliday(ChinaHolidayConfigVo config) {
        if (CharSequenceUtil.isBlank(config.getHolidayDate()) || CharSequenceUtil.isBlank(config.getHolidayNameZh())) {
            return null;
        }
        Integer dayStatus = config.getDayStatus();
        if (Objects.isNull(dayStatus) || SysCalendarHolidayDayStatusEnum.NONE.getValue().equals(dayStatus)) {
            log.warn("中国官方调休配置只允许维护休/班数据，holidayDate={}, holidayNameZh={}",
                    config.getHolidayDate(), config.getHolidayNameZh());
            return null;
        }
        Date holidayDate = DateUtil.parse(config.getHolidayDate(), DatePattern.NORM_DATE_PATTERN);
        Integer holidayType = resolveHolidayType(config.getHolidayType());
        String holidayNameZh = normalizeHolidayNameZh(config.getHolidayNameZh());
        String holidayNameEn = normalizeHolidayNameEn(config.getHolidayNameEn());
        String localName = normalizeHolidayNameZh(CharSequenceUtil.blankToDefault(config.getLocalName(), holidayNameZh));
        if (!Objects.equals(config.getHolidayNameZh(), holidayNameZh)
                || !Objects.equals(config.getLocalName(), localName)
                || !Objects.equals(config.getHolidayNameEn(), holidayNameEn)) {
            log.warn("中国官方调休配置名称包含状态信息，已标准化，holidayDate={}, oldName={}, newName={}",
                    config.getHolidayDate(), config.getHolidayNameZh(), holidayNameZh);
        }
        SysCalendarHoliday holiday = new SysCalendarHoliday();
        holiday.setHolidayId(IdWorker.getId());
        holiday.setHolidayDate(holidayDate);
        holiday.setHolidayYear(DateUtil.year(holidayDate));
        holiday.setHolidayNameZh(holidayNameZh);
        holiday.setHolidayNameEn(holidayNameEn);
        holiday.setLocalName(localName);
        holiday.setCountryAlpha2(CharSequenceUtil.blankToDefault(config.getCountryAlpha2(), "CN"));
        holiday.setCountryNameZh(CharSequenceUtil.blankToDefault(config.getCountryNameZh(), "中国"));
        holiday.setCountryNameEn(CharSequenceUtil.blankToDefault(config.getCountryNameEn(), "China"));
        holiday.setRegionCode(config.getRegionCode());
        holiday.setRegionNameZh(config.getRegionNameZh());
        holiday.setRegionNameEn(config.getRegionNameEn());
        holiday.setGlobalFlag(Objects.isNull(config.getGlobalFlag()) || config.getGlobalFlag());
        holiday.setHolidayType(holidayType);
        holiday.setDayStatus(dayStatus);
        holiday.setSourceType(SysCalendarHolidaySourceTypeEnum.CN_OFFICIAL.getValue());
        holiday.setSourceKey(buildSourceKey(holiday));
        holiday.setAllDay(true);
        holiday.setEnableFlag(true);
        holiday.setSortNo(Objects.isNull(config.getSortNo())
                ? resolveSortNo(holidayType, dayStatus) : config.getSortNo());
        return holiday;
    }

    private Integer resolveHolidayType(Integer holidayType) {
        SysCalendarHolidayTypeEnum holidayTypeEnum = SysCalendarHolidayTypeEnum.getByValue(holidayType);
        return Objects.isNull(holidayTypeEnum) ? null : holidayTypeEnum.getValue();
    }

    private Integer resolveSortNo(Integer holidayType, Integer dayStatus) {
        if (Objects.nonNull(holidayType)) {
            return SysCalendarHolidayTypeEnum.getDefaultSortNo(holidayType);
        }
        return SysCalendarHolidayDayStatusEnum.getSortNo(dayStatus);
    }

    private String normalizeHolidayNameZh(String holidayNameZh) {
        if (CharSequenceUtil.isBlank(holidayNameZh)) {
            return holidayNameZh;
        }
        String result = CharSequenceUtil.trim(holidayNameZh);
        result = removeSuffix(result, "放假");
        result = removeSuffix(result, "补班");
        result = removeSuffix(result, "调休");
        return result;
    }

    private String normalizeHolidayNameEn(String holidayNameEn) {
        if (CharSequenceUtil.isBlank(holidayNameEn)) {
            return holidayNameEn;
        }
        String result = CharSequenceUtil.trim(holidayNameEn);
        result = removePrefix(result, "Adjusted Holiday for ");
        result = removePrefix(result, "Make-up Workday for ");
        return result;
    }

    private String removePrefix(String value, String prefix) {
        if (CharSequenceUtil.isBlank(value) || CharSequenceUtil.isBlank(prefix) || !value.startsWith(prefix)) {
            return value;
        }
        return value.substring(prefix.length());
    }

    private String removeSuffix(String value, String suffix) {
        if (CharSequenceUtil.isBlank(value) || CharSequenceUtil.isBlank(suffix) || !value.endsWith(suffix)) {
            return value;
        }
        return value.substring(0, value.length() - suffix.length());
    }

    private String buildSourceKey(SysCalendarHoliday holiday) {
        String sourceCode = SysCalendarHolidaySourceTypeEnum.getCode(holiday.getSourceType());
        return CharSequenceUtil.format("{}:{}:{}:{}:{}:{}",
                sourceCode,
                holiday.getCountryAlpha2(),
                DateUtil.format(holiday.getHolidayDate(), DatePattern.NORM_DATE_PATTERN),
                holiday.getHolidayType(),
                holiday.getDayStatus(),
                holiday.getHolidayNameZh());
    }
}
