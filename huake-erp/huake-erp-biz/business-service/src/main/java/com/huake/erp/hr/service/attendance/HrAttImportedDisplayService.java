package com.huake.erp.hr.service.attendance;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.hr.dao.attendance.HrAttImportRowMapper;
import com.huake.erp.hr.entity.attendance.HrAttImportRow;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportDuration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 批量读取外部历史展示依据，恢复来源日期精度及每日统计原文。
 *
 * @author lwk
 * @since 2026-10-26
 */
@Slf4j
@Service
public class HrAttImportedDisplayService {
    @Resource
    private HrAttImportRowMapper rowMapper;
    @Resource
    private HrAttImportParseSupport parseSupport;

    /**
     * 批量读取已授权外部日结果的来源统计，缺失或不可读时保持未知。
     *
     * @param orgId 当前组织ID
     * @param resultIds 已授权外部日结果ID；为空时不查询数据库
     * @return 日结果ID与来源数量、单位及原文，仅用于展示，不重算日结果
     */
    public Map<Long, JSONObject> dailyStatistics(Long orgId, List<Long> resultIds) {
        if (resultIds.isEmpty()) {
            return Map.of();
        }
        // 1. 当前来源批次和成功状态由SQL限定，覆盖导入后不读取旧批次统计。
        log.debug("开始读取外部日统计，orgId={}，目标数={}", orgId, resultIds.size());
        List<HrAttImportRow> sources = rowMapper.selectDailySnapshots(orgId, resultIds.stream().distinct().toList());
        // 2. 优先读取标准化来源统计，历史模板保留的明确天数可从原始字段恢复。
        Map<Long, JSONObject> statistics = new HashMap<>();
        for (HrAttImportRow source : sources) {
            try {
                JSONObject quantity = readDailyStatistics(source);
                if (quantity != null) {
                    statistics.putIfAbsent(source.getTargetId(), quantity);
                }
            } catch (RuntimeException exception) {
                log.warn("外部日统计来源不可读，保留未知值，resultId={}", source.getTargetId(), exception);
            }
        }
        log.debug("读取外部日统计完成，orgId={}，目标数={}，命中数={}", orgId, resultIds.size(), statistics.size());
        return statistics;
    }

    /**
     * 久火模板的裸数按小时读取，只有明确写成天的来源值可补足出差天数。
     */
    private JSONObject readDailyStatistics(HrAttImportRow source) {
        JSONObject data = JSON.parseObject(source.getNormalizedDataJson());
        JSONObject statistics = data == null ? null : JSON.parseObject(data.getString("sourceStatisticsJson"));
        if (source.getOriginalDataJson() == null || (statistics != null && statistics.get("travel") != null)) {
            return statistics;
        }
        JSONObject original = JSON.parseObject(source.getOriginalDataJson());
        if (original == null) {
            return statistics;
        }
        HrAttImportDuration travel = parseSupport.duration(original.getString("travelHoursText"), 2);
        if (!Integer.valueOf(3).equals(travel.getUnit()) || travel.getValue() == null) {
            return statistics;
        }
        JSONObject quantity = new JSONObject();
        quantity.put("unit", travel.getUnit());
        quantity.put("value", travel.getValue());
        JSONObject result = statistics == null ? new JSONObject() : statistics;
        result.put("travel", quantity);
        return result;
    }

    /**
     * 一次读取已筛选的钉钉申请快照，只修改当前展示副本。
     *
     * @param orgId 当前组织
     * @param rows 已筛选的钉钉申请，不传原生记录
     * @param idGetter 申请ID读取器
     * @param startSetter 展示开始时间写入器
     * @param endSetter 展示结束时间写入器
     * @param <T> 现有展示模型
     */
    public <T> void restoreTimes(Long orgId, List<T> rows, Function<T, Long> idGetter,
                                 BiConsumer<T, Date> startSetter, BiConsumer<T, Date> endSetter) {
        if (rows.isEmpty()) {
            return;
        }
        Map<Long, List<HrAttImportRow>> sources = rowMapper.selectApplicationSnapshots(orgId,
                rows.stream().map(idGetter).distinct().toList()).stream()
                .collect(Collectors.groupingBy(HrAttImportRow::getTargetId));
        for (T row : rows) {
            List<HrAttImportRow> sourceRows = sources.get(idGetter.apply(row));
            if (sourceRows == null || sourceRows.isEmpty()) {
                continue;
            }
            try {
                Date start = null;
                Date end = null;
                for (HrAttImportRow sourceRow : sourceRows) {
                    if (sourceRow.getNormalizedDataJson() == null) {
                        continue;
                    }
                    JSONObject data = JSON.parseObject(sourceRow.getNormalizedDataJson());
                    Date sourceStart = parseSupport.parseDateTime(data.getString("startTimeText"), true);
                    Date sourceEnd = parseSupport.parseDateTime(data.getString("endTimeText"), false);
                    if (sourceStart != null && (start == null || sourceStart.before(start))) {
                        start = sourceStart;
                    }
                    if (sourceEnd != null && (end == null || sourceEnd.after(end))) {
                        end = sourceEnd;
                    }
                }
                // 多程出差共用申请ID时恢复整单最早开始、最晚结束，单行程结果不变。
                if (start != null) {
                    startSetter.accept(row, start);
                }
                if (end != null) {
                    endSetter.accept(row, end);
                }
            } catch (RuntimeException exception) {
                log.warn("外部申请来源时间不可读，保留已保存展示时间，applyId={}", idGetter.apply(row), exception);
            }
        }
    }
}
