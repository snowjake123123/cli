package com.huake.erp.system.service.holiday;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.http.HttpRequest;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.model.system.entity.SysCalendarHoliday;
import com.huake.erp.model.system.enums.SysCalendarHolidayDayStatusEnum;
import com.huake.erp.model.system.enums.SysCalendarHolidaySourceTypeEnum;
import com.huake.erp.model.system.enums.SysCalendarHolidayTypeEnum;
import com.huake.erp.system.service.holiday.dto.NagerHolidayCountryResp;
import com.huake.erp.system.service.holiday.dto.NagerHolidayResp;
import com.huake.erp.system.service.holiday.dto.SysCalendarHolidayProviderResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Nager.Date 国际法定节假日数据源
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "calendar.holiday.nager.enabled", havingValue = "true")
public class NagerDateHolidayProvider implements SysCalendarHolidayProvider {

    private static final String BASE_URL = "https://date.nager.at/api/v3";
    private static final int TIMEOUT = 10000;
    private static final int SYNC_THREAD_POOL_SIZE = 10;
    private static final int SYNC_QUEUE_CAPACITY = 50;
    private static final int MAX_RETRY_TIMES = 2;
    private static final long RETRY_INTERVAL_MILLIS = 500L;
    private static final String CHINA_COUNTRY_CODE = "CN";

    @Resource
    private CountryNameLocalizer countryNameLocalizer;
    @Resource
    private HolidayNameLocalizer holidayNameLocalizer;

    @Override
    public SysCalendarHolidayProviderResult listHolidays(Integer startYear, Integer endYear) {
        SysCalendarHolidayProviderResult result = new SysCalendarHolidayProviderResult();
        List<SysCalendarHoliday> holidays = Lists.newArrayList();
        List<NagerHolidayCountryResp> countries = listCountries();
        if (CollUtil.isEmpty(countries)) {
            result.setComplete(false);
            result.setHolidays(holidays);
            return result;
        }
        Map<String, NagerHolidayCountryResp> countryMap = countries.stream()
                .collect(Collectors.toMap(NagerHolidayCountryResp::getCountryCode, Function.identity(), (oldValue, newValue) -> oldValue));
        AtomicBoolean complete = new AtomicBoolean(true);
        ExecutorService executorService = buildSyncExecutor();
        try {
            List<CompletableFuture<List<SysCalendarHoliday>>> futures = buildSyncFutures(
                    startYear, endYear, countries, countryMap, complete, executorService);
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
            for (CompletableFuture<List<SysCalendarHoliday>> future : futures) {
                holidays.addAll(future.join());
            }
        } finally {
            executorService.shutdown();
        }
        result.setComplete(complete.get());
        result.setHolidays(holidays);
        return result;
    }

    private ExecutorService buildSyncExecutor() {
        AtomicInteger threadIndex = new AtomicInteger(1);
        ThreadFactory threadFactory = runnable -> {
            Thread thread = new Thread(runnable, CharSequenceUtil.format(
                    "calendar-holiday-nager-sync-{}", threadIndex.getAndIncrement()));
            thread.setDaemon(false);
            return thread;
        };
        return new ThreadPoolExecutor(
                SYNC_THREAD_POOL_SIZE,
                SYNC_THREAD_POOL_SIZE,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(SYNC_QUEUE_CAPACITY),
                threadFactory,
                new ThreadPoolExecutor.CallerRunsPolicy());
    }

    private List<CompletableFuture<List<SysCalendarHoliday>>> buildSyncFutures(Integer startYear,
                                                                               Integer endYear,
                                                                               List<NagerHolidayCountryResp> countries,
                                                                               Map<String, NagerHolidayCountryResp> countryMap,
                                                                               AtomicBoolean complete,
                                                                               ExecutorService executorService) {
        List<CompletableFuture<List<SysCalendarHoliday>>> futures = Lists.newArrayList();
        for (Integer year = startYear; year <= endYear; year++) {
            for (NagerHolidayCountryResp country : countries) {
                if (CHINA_COUNTRY_CODE.equals(country.getCountryCode())) {
                    continue;
                }
                Integer syncYear = year;
                String countryCode = country.getCountryCode();
                futures.add(CompletableFuture
                        .supplyAsync(() -> listCountryHoliday(syncYear, countryCode), executorService)
                        .thenApply(responses -> buildHolidays(responses, countryMap))
                        .exceptionally(e -> {
                            complete.set(false);
                            log.warn("同步Nager.Date节日失败，year={}, country={}", syncYear, countryCode, e);
                            return Lists.newArrayList();
                        }));
            }
        }
        return futures;
    }

    private List<NagerHolidayCountryResp> listCountries() {
        try {
            String response = HttpRequest.get(BASE_URL + "/AvailableCountries")
                    .timeout(TIMEOUT)
                    .execute()
                    .body();
            return JSON.parseArray(response, NagerHolidayCountryResp.class);
        } catch (Exception e) {
            log.error("查询Nager.Date国家列表失败", e);
            return Lists.newArrayList();
        }
    }

    private List<NagerHolidayResp> listCountryHoliday(Integer year, String countryCode) {
        String url = CharSequenceUtil.format("{}/PublicHolidays/{}/{}", BASE_URL, year, countryCode);
        for (int retryCount = 0; retryCount <= MAX_RETRY_TIMES; retryCount++) {
            try {
                String response = HttpRequest.get(url)
                        .timeout(TIMEOUT)
                        .execute()
                        .body();
                return JSON.parseArray(response, NagerHolidayResp.class);
            } catch (Exception e) {
                if (retryCount >= MAX_RETRY_TIMES) {
                    throw new IllegalStateException(CharSequenceUtil.format(
                            "查询Nager.Date节日失败，year={}, country={}", year, countryCode), e);
                }
                sleepBeforeRetry(year, countryCode, retryCount + 1);
            }
        }
        return Lists.newArrayList();
    }

    private void sleepBeforeRetry(Integer year, String countryCode, int retryCount) {
        try {
            Thread.sleep(RETRY_INTERVAL_MILLIS * retryCount);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(CharSequenceUtil.format(
                    "Nager.Date节日重试等待被中断，year={}, country={}", year, countryCode), e);
        }
    }

    private List<SysCalendarHoliday> buildHolidays(List<NagerHolidayResp> responses,
                                                   Map<String, NagerHolidayCountryResp> countryMap) {
        if (CollUtil.isEmpty(responses)) {
            return Lists.newArrayList();
        }
        List<SysCalendarHoliday> holidays = Lists.newArrayList();
        for (NagerHolidayResp response : responses) {
            List<String> counties = Boolean.TRUE.equals(response.getGlobal()) || CollUtil.isEmpty(response.getCounties())
                    ? Collections.singletonList(null) : response.getCounties();
            for (String county : counties) {
                holidays.add(buildHoliday(response, countryMap.get(response.getCountryCode()), county));
            }
        }
        return holidays;
    }

    private SysCalendarHoliday buildHoliday(NagerHolidayResp response,
                                            NagerHolidayCountryResp country,
                                            String regionCode) {
        Date holidayDate = DateUtil.parse(response.getDate(), DatePattern.NORM_DATE_PATTERN);
        String countryNameEn = Objects.isNull(country) ? response.getCountryCode() : country.getName();
        Integer holidayType = resolveHolidayType(response.getTypes());
        SysCalendarHoliday holiday = new SysCalendarHoliday();
        holiday.setHolidayId(IdWorker.getId());
        holiday.setHolidayDate(holidayDate);
        holiday.setHolidayYear(DateUtil.year(holidayDate));
        holiday.setHolidayNameEn(response.getName());
        holiday.setHolidayNameZh(holidayNameLocalizer.getHolidayNameZh(response.getCountryCode(), response.getName(), response.getLocalName()));
        holiday.setLocalName(response.getLocalName());
        holiday.setCountryAlpha2(response.getCountryCode());
        holiday.setCountryNameEn(countryNameEn);
        holiday.setCountryNameZh(countryNameLocalizer.getCountryNameZh(response.getCountryCode(), countryNameEn));
        holiday.setRegionCode(regionCode);
        holiday.setRegionNameEn(regionCode);
        holiday.setRegionNameZh(regionCode);
        holiday.setGlobalFlag(Boolean.TRUE.equals(response.getGlobal()));
        holiday.setHolidayType(holidayType);
        holiday.setDayStatus(SysCalendarHolidayDayStatusEnum.NONE.getValue());
        holiday.setSourceType(SysCalendarHolidaySourceTypeEnum.NAGER_DATE.getValue());
        holiday.setSourceKey(buildSourceKey(response, regionCode));
        holiday.setAllDay(true);
        holiday.setEnableFlag(true);
        holiday.setSortNo(SysCalendarHolidayTypeEnum.getDefaultSortNo(holidayType) + 200);
        return holiday;
    }

    private Integer resolveHolidayType(List<String> types) {
        if (CollUtil.isNotEmpty(types) && types.contains("Public")) {
            return SysCalendarHolidayTypeEnum.PUBLIC_HOLIDAY.getValue();
        }
        if (CollUtil.isNotEmpty(types) && types.contains("Observance")) {
            return SysCalendarHolidayTypeEnum.OBSERVANCE.getValue();
        }
        return SysCalendarHolidayTypeEnum.OBSERVANCE.getValue();
    }

    private String buildSourceKey(NagerHolidayResp response, String regionCode) {
        String typeText = CollUtil.isEmpty(response.getTypes()) ? "UNKNOWN" : String.join("_", response.getTypes());
        return CharSequenceUtil.format("{}:{}:{}:{}:{}:{}",
                SysCalendarHolidaySourceTypeEnum.NAGER_DATE.getCode(),
                response.getCountryCode(),
                response.getDate(),
                typeText,
                CharSequenceUtil.blankToDefault(regionCode, "GLOBAL"),
                response.getName());
    }
}
