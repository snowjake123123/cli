package com.huake.erp.hr.service.attendance;

import com.huake.erp.hr.entity.attendance.HrAttImportRow;
import com.huake.erp.hr.enums.attendance.HrAttImportResultTypeEnum;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportDateConflictRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportDateDayRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportDateGroupRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * 基于第二步同一份日期过滤结果汇总连续日期，不访问数据库或进行内存分页。
 *
 * @author lwk
 * @since 2026-10-27
 */
@Slf4j
@Service
public class HrAttImportDateSummaryService {
    @Resource
    private HrAttImportRuleService rules;

    /**
     * 汇总顶部数量及下方连续日期组，跨日申请按来源行ID去重。
     *
     * @param rows 当前批次来源行
     * @param nativeDays 本次过滤使用的组织原生日结果统计
     * @return 不含顶部日期范围的第二步统计
     */
    public HrAttImportDateConflictRespVo build(List<HrAttImportRow> rows, Map<LocalDate, Long> nativeDays) {
        return build(rows, nativeDays, true, false);
    }

    /**
     * 只汇总第三步需要的日期数量，可导入天数和行数排除解析异常，不构造日期明细。
     *
     * @param rows 当前批次来源行
     * @param nativeDays 本次过滤使用的组织原生日结果统计
     * @return 第三步数量，仅可导入天数和行数排除解析异常，groups为空集合
     */
    public HrAttImportDateConflictRespVo summarize(List<HrAttImportRow> rows, Map<LocalDate, Long> nativeDays) {
        return build(rows, nativeDays, false, true);
    }

    /**
     * 共用日期资格与去重计算，按调用步骤决定是否生成展开明细。
     *
     * @param rows 当前批次来源行
     * @param nativeDays 原生日结果统计
     * @param includeGroups 是否组装连续日期明细
     * @param excludeParseErrors 是否从可导入天数和行数中排除解析异常
     * @return 日期统计
     */
    private HrAttImportDateConflictRespVo build(List<HrAttImportRow> rows, Map<LocalDate, Long> nativeDays,
                                              boolean includeGroups, boolean excludeParseErrors) {
        log.debug("开始汇总导入日期，rows={}，nativeDays={}", rows.size(), nativeDays.size());
        // 1. 文件天数按实际覆盖日期去重，原始行始终保留用于异常报告。
        Set<LocalDate> fileDays = new TreeSet<>();
        Set<LocalDate> importableDays = new HashSet<>();
        Set<Long> importableRows = new HashSet<>();
        Map<LocalDate, Set<Long>> ignoredRows = new HashMap<>();
        for (HrAttImportRow row : rows) {
            if (!rules.hasDates(row)) {
                continue;
            }
            LocalDate last = rules.lastDay(row);
            // 解析异常未生成标准化数据；人员或冲突校验异常已有标准化数据，保持原日期口径。
            boolean parseError = row.getNormalizedDataJson() == null
                    && HrAttImportResultTypeEnum.EXCEPTION.getCode().equals(row.getResultType());
            boolean allowed = rules.canImportDates(row, nativeDays.keySet()) && !(excludeParseErrors && parseError);
            if (allowed) {
                importableRows.add(row.getId());
            }
            for (LocalDate day = rules.firstDay(row); !day.isAfter(last); day = day.plusDays(1)) {
                fileDays.add(day);
                if (allowed) {
                    importableDays.add(day);
                }
                if (HrAttImportRuleService.NATIVE_DAY.equals(row.getResultCode()) && nativeDays.containsKey(day)) {
                    ignoredRows.computeIfAbsent(day, ignored -> new HashSet<>()).add(row.getId());
                }
            }
        }
        // 2. 仅合并本批真正涉及的连续阻断日期，不按人员、数据种类或数量拆组。
        List<HrAttImportDateGroupRespVo> groups = includeGroups ? groups(fileDays, nativeDays, ignoredRows) : List.of();
        Set<Long> totalIgnored = new HashSet<>();
        ignoredRows.values().forEach(totalIgnored::addAll);
        HrAttImportDateConflictRespVo result = new HrAttImportDateConflictRespVo();
        result.setFileDayCount(fileDays.size());
        result.setImportableDayCount(importableDays.size());
        result.setImportableRowCount(importableRows.size());
        result.setIgnoredDayCount(Math.toIntExact(fileDays.stream().filter(nativeDays::containsKey).count()));
        result.setIgnoredRowCount(totalIgnored.size());
        result.setGroups(groups);
        log.debug("导入日期分组完成，fileDays={}，ignoredDays={}，ignoredRows={}，groups={}",
                result.getFileDayCount(), result.getIgnoredDayCount(), result.getIgnoredRowCount(), groups.size());
        return result;
    }

    /**
     * 多日组保存逐日明细，单日组只保留汇总行，组内来源行数取并集而非累加。
     *
     * @param fileDays 升序来源日期
     * @param nativeDays 原生日结果数量
     * @param ignoredRows 各日命中的来源行ID集合
     * @return 升序连续日期组
     */
    private List<HrAttImportDateGroupRespVo> groups(Set<LocalDate> fileDays, Map<LocalDate, Long> nativeDays,
                                                   Map<LocalDate, Set<Long>> ignoredRows) {
        List<HrAttImportDateGroupRespVo> groups = new ArrayList<>();
        HrAttImportDateGroupRespVo current = null;
        Set<Long> groupRows = new HashSet<>();
        for (LocalDate day : fileDays) {
            if (!nativeDays.containsKey(day)) {
                continue;
            }
            if (current == null || !day.equals(current.getEndDate().plusDays(1))) {
                current = new HrAttImportDateGroupRespVo();
                current.setStartDate(day);
                current.setDays(new ArrayList<>());
                current.setNativeResultCount(0L);
                groups.add(current);
                groupRows = new HashSet<>();
            }
            HrAttImportDateDayRespVo detail = new HrAttImportDateDayRespVo();
            detail.setBusinessDate(day);
            detail.setNativeResultCount(nativeDays.get(day));
            Set<Long> ids = ignoredRows.getOrDefault(day, Set.of());
            detail.setIgnoredRowCount(ids.size());
            current.getDays().add(detail);
            groupRows.addAll(ids);
            current.setEndDate(day);
            current.setDayCount(current.getDays().size());
            current.setIgnoredRowCount(groupRows.size());
            current.setNativeResultCount(current.getNativeResultCount() + detail.getNativeResultCount());
        }
        // 分组及统计完成后再移除单日明细，避免同一天在父子两行重复展示。
        for (HrAttImportDateGroupRespVo group : groups) {
            if (group.getStartDate().equals(group.getEndDate())) {
                group.setDays(List.of());
            }
        }
        return groups;
    }
}
