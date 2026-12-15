package com.huake.erp.co.service;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrFormatter;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoHolidayMapper;
import com.huake.erp.co.entity.CoHoliday;
import com.huake.erp.co.enums.CoHolidayFestivalEnum;
import com.huake.erp.common.tools.msg.AppWorldHolidayResult;
import com.huake.erp.common.tools.msg.DateHolidayResult;
import com.huake.erp.common.tools.util.DateCommonUtil;
import com.huake.erp.common.tools.util.HolidayDateUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

/**
 * 工作时间设置信息
 *
 * @author lw
 * @since 2024-07-04
 */
@Slf4j
@Service
public class CoHolidayService extends ServiceImpl<CoHolidayMapper, CoHoliday> {

    /**
     * 节假日类型：2 节日（休息日）
     */
    private static final int TYPE_FESTIVAL = 2;

    /**
     * 节假日类型：3 补班（调休上班日）
     */
    private static final int TYPE_SWAP = 3;

    /**
     * 第三方脏名 → 标准节名：同步阶段一次性清洗，CoHolidayFestivalEnum 内不含别名。
     * 收敛官方按天命名的春节系日期（除夕、初一…初八）与历史简称（清明、国庆、中秋和国庆）。
     *
     * <p>目标名称必须与 {@link CoHolidayFestivalEnum} 的名称、以及历史数据回填脚本
     * （07-节假日标准库与同步任务-变更SQL.sql）的归一化结果完全一致。</p>
     */
    private static final Map<String, String> CANONICAL_NAME_ALIAS = Map.ofEntries(
            Map.entry("除夕", "春节"),
            Map.entry("初一", "春节"),
            Map.entry("初二", "春节"),
            Map.entry("初三", "春节"),
            Map.entry("初四", "春节"),
            Map.entry("初五", "春节"),
            Map.entry("初六", "春节"),
            Map.entry("初七", "春节"),
            Map.entry("初八", "春节"),
            Map.entry("清明", "清明节"),
            Map.entry("国庆", "国庆节"),
            // 「中秋和国庆」是中秋+国庆连休这一独立节日的简称，不可并入「国庆节」
            Map.entry("中秋和国庆", "中秋节、国庆节"));

    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    /**
     * 同步阶段名称归一化：把第三方返回的节日名称收敛为「{标准节名}」或「{标准节名}补班」，
     * 保证 co_holiday.name 全局只有一个口径（共 18 种取值），枚举侧只需精确匹配。
     *
     * @param rawName 第三方原始名称
     * @param type    节假日类型：2节日 3补班；为 null 时按名称是否已带「补班」后缀兜底
     * @return 归一化后的名称
     */
    public String canonicalizeName(String rawName, Integer type) {
        String swapSuffix = CoHolidayFestivalEnum.SWAP_SUFFIX;
        String raw = StrUtil.nullToEmpty(rawName).trim();
        boolean swap = (type != null && type == TYPE_SWAP) || raw.endsWith(swapSuffix);
        String base = raw.endsWith(swapSuffix) ? raw.substring(0, raw.length() - swapSuffix.length()) : raw;
        // 去掉方位词：春节前补班 → 春节前 → 春节
        if (base.endsWith("前") || base.endsWith("后")) {
            base = base.substring(0, base.length() - 1);
        }
        base = CANONICAL_NAME_ALIAS.getOrDefault(base, base);
        return swap ? base + swapSuffix : base;
    }

    /**
     * 校验第三方行是否为有效的中国法定节假日记录，排除各来源的口径差异。
     *
     * <p>节日（type=2）照收；调休上班日（type=3）必然是周末被调为工作日，因此非周末的
     * type=3 属于第三方把普通节日日标记为非休日（如 jiejiariapi 的「北小年」「南小年」），
     * 不能当作补班；其余类型（如 timor 的 0 工作日 / 1 周末）一并排除。</p>
     *
     * @param date 节日日期
     * @param type 第三方给出的节假日类型
     * @return 是否有效
     */
    private boolean isValidHolidayRow(Date date, Integer type) {
        if (type == null) {
            return false;
        }
        if (type == TYPE_FESTIVAL) {
            return true;
        }
        boolean valid = type == TYPE_SWAP && DateUtil.isWeekend(date);
        if (!valid) {
            log.warn("节假日数据非法，跳过 date={} type={}", date, type);
        }
        return valid;
    }

    public List<CoHoliday> getHolidaysByYear(String year) {
        List<CoHoliday> list = this.baseMapper.getHolidaysByYear(year);
        if (CollUtil.isEmpty(list)) {
            return selectAndSaveHolidays(year);
        }
        return list;
    }

    /**
     * 刷新指定年份的平台标准库：抓取第三方数据后与库内做全量日期比对并补齐。
     *
     * <p>比对口径（"完整" = 库 ⊇ 取到）：库内缺该日期 → 补插；同日期名称/类型/编号/放假性质不一致 → 更新；
     * 库内有而取到没有 → 不删除（避免第三方数据抖动误删有效数据）；取到为空 → 不动作。
     * 写操作幂等，部分失败可在下次运行时自愈，故不包事务。</p>
     *
     * @param year 年份
     * @return 是否发生新增或更新
     */
    public boolean refreshYear(int year) {
        // 1. 先获取来源并一次读取已有日期，远程为空时保留原数据。
        String yearStr = String.valueOf(year);
        List<CoHoliday> fetched = fetchRemoteHolidays(yearStr);
        if (CollUtil.isEmpty(fetched)) {
            log.warn("节假日标准库刷新跳过：第三方未取得 {} 年数据", year);
            return false;
        }
        Map<Long, CoHoliday> savedByDay = new LinkedHashMap<>();
        for (CoHoliday saved : this.baseMapper.getHolidaysByYear(yearStr)) {
            if (saved.getDate() == null) {
                continue;
            }
            savedByDay.put(DateUtil.beginOfDay(saved.getDate()).getTime(), saved);
        }
        List<CoHoliday> toInsert = new ArrayList<>();
        List<CoHoliday> toUpdate = new ArrayList<>();
        for (CoHoliday item : fetched) {
            if (item.getDate() == null) {
                continue;
            }
            CoHoliday saved = savedByDay.get(DateUtil.beginOfDay(item.getDate()).getTime());
            if (saved == null) {
                toInsert.add(item);
                continue;
            }
            // 同一日期以第三方为准，仅在确有差异时更新
            if (!Objects.equals(saved.getName(), item.getName())
                    || !Objects.equals(saved.getType(), item.getType())
                    || !Objects.equals(saved.getHolidayCode(), item.getHolidayCode())
                    || !Objects.equals(saved.getHolidayDayType(), item.getHolidayDayType())) {
                saved.setName(item.getName());
                saved.setType(item.getType());
                saved.setHolidayCode(item.getHolidayCode());
                saved.setHolidayDayType(item.getHolidayDayType());
                saved.setWeek(item.getWeek());
                toUpdate.add(saved);
            }
        }
        // 2. 新增与变更分别批量写入，补班可清空旧放假性质。
        if (!toInsert.isEmpty()) {
            this.baseMapper.saveAll(toInsert);
        }
        if (CollUtil.isNotEmpty(toUpdate)) {
            this.baseMapper.updateAll(toUpdate);
        }
        log.info("节假日标准库刷新完成 year={} 新增={} 更新={} 库内原有={}",
                year, toInsert.size(), toUpdate.size(), savedByDay.size());
        return !toInsert.isEmpty() || !toUpdate.isEmpty();
    }

    /**
     * 批量刷新平台标准库（定时任务入口）：单年失败不阻断其余年份。
     *
     * @param years 年份
     * @return 执行结果摘要
     */
    public String refreshYears(int... years) {
        int changedCount = 0;
        List<String> failures = new ArrayList<>();
        for (int year : years) {
            try {
                if (refreshYear(year)) {
                    changedCount++;
                }
            } catch (Exception e) {
                failures.add(year + "：" + e.getMessage());
                log.error("节假日标准库刷新失败 year={}", year, e);
            }
        }
        StringBuilder summary = new StringBuilder("标准库刷新完成，年份数 ").append(years.length)
                .append("，有变更 ").append(changedCount).append("，失败 ").append(failures.size());
        if (!failures.isEmpty()) {
            summary.append("：").append(String.join("；", failures));
        }
        return summary.toString();
    }

    /**
     * 多个http请求获取节假日信息并落库（库内无该年数据时的首次填充入口）。
     *
     * @param year 年份
     * @return 落库后的节假日列表，全部来源均失败时返回空列表
     */
    public List<CoHoliday> selectAndSaveHolidays(String year) {
        List<CoHoliday> coHolidays = fetchRemoteHolidays(year);
        if (CollUtil.isEmpty(coHolidays)) {
            log.error("节假日信息获取失败");
            return coHolidays;
        }
        this.baseMapper.saveAll(coHolidays);
        return coHolidays;
    }

    /**
     * 抓取指定年份的节假日，不落库。
     *
     * @param year 年份
     * @return 第三方返回的节假日（已完成名称归一化与编号填充），全部来源均失败时返回空列表
     */
    public List<CoHoliday> fetchRemoteHolidays(String year) {
        Map<String, String> resMap = getHttpResMap(year);
        List<CoHoliday> coHolidays = new ArrayList<>();
        List<String> urlList = DateCommonUtil.HOLIDAY_URL_LIST;
        // 按顺序获取http请求结果，任意一个有结果就返回
        for (Map.Entry<String, String> resultEntry : resMap.entrySet()) {
            String key = resultEntry.getKey();
            String value = resultEntry.getValue();
            if (StrUtil.isBlank(value)) {
                log.warn("节假日来源未返回数据，尝试下一来源，url={}", key);
                continue;
            }
            try {
                if (urlList.get(0).equals(key)) {
                    DateHolidayResult dateHolidayResult = JSONUtil.parseObj(value).toBean(DateHolidayResult.class);
                    coHolidays = transferTo(dateHolidayResult, year);
                } else if (urlList.get(1).equals(key)) {
                    AppWorldHolidayResult appWorldHolidayResult = JSONUtil.parseObj(value).toBean(AppWorldHolidayResult.class);
                    coHolidays = transferTo(appWorldHolidayResult, year);
                } else if (urlList.get(2).equals(key)) {
                    coHolidays = transferTo(value);
                }
            } catch (RuntimeException e) {
                // 单个来源返回非JSON或异常数据，不阻断其余来源的分类兜底。
                log.warn("节假日来源解析失败，尝试下一来源，url={}, year={}", key, year, e);
                coHolidays = new ArrayList<>();
            }
            if (CollUtil.isNotEmpty(coHolidays)) {
                break;
            }
        }
        return CollUtil.isEmpty(coHolidays) ? new ArrayList<>() : coHolidays;
    }


    /**
     * 多线程获取节假日http请求结果
     *
     * @param year
     * @return
     */
    public Map<String, String> getHttpResMap(String year) {
        List<String> urlList = DateCommonUtil.HOLIDAY_URL_LIST;
        // 用 LinkedHashMap 保证按 HOLIDAY_URL_LIST 顺序迭代：数据源优先级必须确定，
        // 否则同一年的数据会在多个来源间摆动，导致全量比对每次都判定为"有差异"
        Map<String, Future<String>> futureMap = new LinkedHashMap<>(urlList.size());
        for (String url : DateCommonUtil.HOLIDAY_URL_LIST) {
            HolidayTask holidayTask = new HolidayTask(year, url);
            Future<String> future = threadPoolTaskExecutor.submit(holidayTask);
            futureMap.put(url, future);
        }
        // 获取线程执行结果
        Map<String, String> responseMap = new LinkedHashMap<>();
        for (Map.Entry<String, Future<String>> entry : futureMap.entrySet()) {
            String response = "";
            try {
                response = entry.getValue().get();
            } catch (InterruptedException | ExecutionException e) {
                log.error("获取节假日http结果异常", e);
            }
            responseMap.put(entry.getKey(), response);
        }
        return responseMap;
    }

    /**
     * DateHolidayResult 转 List<CoHoliday>
     *
     * @param result
     * @param year
     * @return
     */
    public List<CoHoliday> transferTo(DateHolidayResult result, String year) {
        if (Objects.isNull(result) || !result.isSuccess()) {
            log.error("节假日数据获取失败");
            return null;
        }
        Map<String, DateHolidayResult.Holiday> holiday = result.getHoliday();
        if (CollUtil.isEmpty(holiday)) {
            log.error("节假日数据获取失败");
            return null;
        }
        Map<String, DateHolidayResult.HolidayType> type = result.getType();
        List<CoHoliday> coHolidays = new ArrayList<>();
        for (DateHolidayResult.Holiday value : holiday.values()) {
            DateHolidayResult.HolidayType holidayType = type == null ? null : type.get(value.getDate());
            if (holidayType == null) {
                // 第三方日期与类型未对齐：跳过该行，避免整批同步中断
                log.warn("节假日类型缺失，跳过日期 {}", value.getDate());
                continue;
            }
            Date date = DateUtil.parse(value.getDate(), DatePattern.NORM_DATE_FORMAT);
            if (!isValidHolidayRow(date, holidayType.getType())) {
                continue;
            }
            String name = canonicalizeName(value.getName(), holidayType.getType());
            CoHoliday coHoliday = new CoHoliday();
            coHoliday.setId(IdWorker.getId());
            coHoliday.setName(name);
            coHoliday.setHolidayCode(CoHolidayFestivalEnum.codeOf(name));
            coHoliday.setDate(date);
            coHoliday.setYear(year);
            coHoliday.setType(holidayType.getType());
            coHoliday.setHolidayDayType(resolveHolidayDayType(date, holidayType.getType(), value.getWage()));
            // 是否周末统一按解析后的日期推导，不依赖各来源的 week / days 字段（口径不一致）
            coHoliday.setWeek(DateUtil.isWeekend(date));
            coHolidays.add(coHoliday);
        }
        return coHolidays;
    }

    /**
     * 转 List<CoHoliday>
     * <p>
     * <p>
     * <a href="https://api.jiejiariapi.com/v1/holidays/2010">...</a>
     *
     * @param result
     * @return
     */
    public List<CoHoliday> transferTo(String result) {
        if (Objects.isNull(result) || "Year not found".equals(result)) {
            log.error("节假日数据获取失败");
            return null;
        }
        JSONObject jsonObject = new JSONObject(result);
        List<CoHoliday> coHolidays = new ArrayList<>();
        for (Map.Entry<String, Object> resultMap : jsonObject) {
            String key = resultMap.getKey();
            Object data = resultMap.getValue();
            JSONObject holidayData = (JSONObject) data;
            String rawName = (String) holidayData.get("name");
            Boolean isOffDay = (Boolean) holidayData.get("isOffDay");
            if (isOffDay == null) {
                // 第三方缺休/班标记：跳过该行，避免整批同步中断
                log.warn("节假日数据缺 isOffDay 标记，跳过日期 {}", key);
                continue;
            }
            Date date = DateUtil.parse(key, DatePattern.NORM_DATE_FORMAT);
            int type = isOffDay ? TYPE_FESTIVAL : TYPE_SWAP;
            if (!isValidHolidayRow(date, type)) {
                continue;
            }
            String name = canonicalizeName(rawName, type);
            CoHoliday coHoliday = new CoHoliday();
            coHoliday.setId(IdWorker.getId());
            coHoliday.setName(name);
            coHoliday.setHolidayCode(CoHolidayFestivalEnum.codeOf(name));
            coHoliday.setDate(date);
            coHoliday.setYear(DateUtil.format(date, DatePattern.NORM_YEAR_PATTERN));
            coHoliday.setType(type);
            coHoliday.setHolidayDayType(resolveHolidayDayType(date, type, null));
            coHoliday.setWeek(DateUtil.isWeekend(date));
            coHolidays.add(coHoliday);
        }
        return coHolidays;
    }

    /**
     * AppWorldHolidayResult 转 List<CoHoliday>
     *
     * @param result
     * @param year
     * @return
     */
    public List<CoHoliday> transferTo(AppWorldHolidayResult result, String year) {
        if (Objects.isNull(result) || !result.isSuccess()) {
            log.error("节假日数据获取失败");
            return null;
        }
        List<AppWorldHolidayResult.AppHolidayData> data = result.getData();
        if (CollUtil.isEmpty(data)) {
            log.error("节假日数据获取失败");
            return null;
        }
        List<CoHoliday> coHolidays = new ArrayList<>();
        for (AppWorldHolidayResult.AppHolidayData holidayData : data) {
            Date date = DateUtil.parse(holidayData.getDate(), DatePattern.NORM_DATE_FORMAT);
            if (!isValidHolidayRow(date, holidayData.getType())) {
                continue;
            }
            String name = canonicalizeName(holidayData.getName(), holidayData.getType());
            CoHoliday coHoliday = new CoHoliday();
            coHoliday.setId(IdWorker.getId());
            coHoliday.setName(name);
            coHoliday.setHolidayCode(CoHolidayFestivalEnum.codeOf(name));
            coHoliday.setDate(date);
            coHoliday.setYear(year);
            coHoliday.setType(holidayData.getType());
            coHoliday.setHolidayDayType(resolveHolidayDayType(date, holidayData.getType(), null));
            // appworlds 的 days 字段是假期总天数而非星期几，不能用于判定周末
            coHoliday.setWeek(DateUtil.isWeekend(date));
            coHolidays.add(coHoliday);
        }
        return coHolidays;
    }

    /**
     * 放假日期优先按薪资倍数分类，缺失时按约定的固定公历、农历规则兜底。
     *
     * @param date 来源已公布的日期
     * @param type 来源日期类型：2放假、3补班
     * @param wage 来源薪资倍数，非Timor来源为空
     * @return 1节假日、2休息日；补班为空
     */
    private Integer resolveHolidayDayType(Date date, Integer type, Integer wage) {
        if (!Integer.valueOf(TYPE_FESTIVAL).equals(type)) {
            return null;
        }
        if (Integer.valueOf(3).equals(wage)) {
            return 1;
        }
        if (Integer.valueOf(2).equals(wage)) {
            return 2;
        }
        if (wage != null) {
            log.warn("放假日期薪资倍数异常，使用日期规则分类，date={}, wage={}", date, wage);
        }
        return HolidayDateUtil.isFestival(date.toInstant().atZone(ZoneId.of("Asia/Shanghai")).toLocalDate()) ? 1 : 2;
    }

    /**
     * 获取指定日期的节假日
     *
     * @param startDate 开始时间
     * @param endDate   结束时间
     * @param type      节假日类型
     * @param week      是否周末
     * @return {@link Long }
     */
    public List<CoHoliday> getHolidaysByDate(Date startDate, Date endDate, Integer type, boolean week) {
        return this.baseMapper.getHolidaysByDate(startDate, endDate, type, week);
    }

}

/**
 * 构造获取节假日任务
 */
class HolidayTask implements Callable<String> {
    private String year;
    private String url;

    HolidayTask(String year, String url) {
        this.url = url;
        this.year = year;
    }

    @Override
    public String call() {
        return HttpUtil.get(StrFormatter.format(url, year), 5000);
    }
}
