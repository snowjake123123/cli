package com.huake.erp.hr.service.attendance;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportDateDayRespVo;
import com.huake.erp.hr.dao.attendance.HrAttImportRowMapper;
import com.huake.erp.hr.entity.attendance.HrAttImportBatch;
import com.huake.erp.hr.entity.attendance.HrAttImportRow;
import com.huake.erp.hr.enums.attendance.HrAttImportResultTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportRowStatusEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportConflictTarget;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.i18n.convert.I18nConverter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.HashMap;
import java.util.HashSet;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 导入解析、确认与落账共用的历史日期保护和钉钉自动覆盖规则。
 *
 * @author lwk
 * @since 2026-10-26
 */
@Slf4j
@Service
public class HrAttImportRuleService {
    /**
     * 日期规则结果编码，不使用本地化原因文案识别自动忽略。
     */
    public static final String NATIVE_DAY = "NATIVE_DAY";
    /**
     * 今天及未来的日期忽略原因。
     */
    public static final String HISTORY_ONLY = "HISTORY_ONLY";
    @Resource
    private HrAttImportRowMapper rowMapper;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 按组织日期批量过滤系统已有日结果以及今天和未来的来源行。
     *
     * @param batch 批次
     * @param rows 来源行，尚未持久化也可检查
     * @return 本次同一快照中组织原生日结果的日期和条数
     */
    public Map<LocalDate, Long> filter(HrAttImportBatch batch, List<HrAttImportRow> rows) {
        log.debug("开始过滤考勤导入日期，batchId={}，rows={}", batch.getId(), rows.size());
        // 1. 一次读取本批涉及的组织原生日结果，返回同一份数据供日期汇总复用。
        List<HrAttImportRow> known = rows.stream().filter(this::hasDates).toList();
        Map<LocalDate, Long> blocked = nativeDays(batch.getOrgId(), known);
        List<HrAttImportRow> candidates = known.stream().filter(row -> row.getNormalizedDataJson() != null
                && (row.getResultType() == null || Integer.valueOf(4).equals(row.getResultType())
                || Integer.valueOf(1).equals(row.getDuplicateFlag())
                || "MAPPED_OVERLAP".equals(row.getResultCode()) || "TARGET_SOURCE".equals(row.getResultCode()))).toList();
        if (candidates.isEmpty()) {
            return blocked;
        }
        // 2. 日期规则优先，人员操作及可修正的重复结果不能放开组织日期限制。
        for (HrAttImportRow row : candidates) {
            boolean oldDateIgnore = isDateIgnored(row) || Integer.valueOf(4).equals(row.getResultType())
                    && row.getMappingId() == null && row.getPersonnelAction() == null;
            String code = ignoreCode(row, blocked.keySet());
            if (code != null) {
                ignoreDate(row, code);
            } else if (oldDateIgnore) {
                row.setResultCode(null);
                row.setResultType(null);
                row.setResultReason(null);
                row.setProcessedTime(null);
                row.setDuplicateFlag(0);
                row.setRowStatus(HrAttImportRowStatusEnum.PARSED.getCode());
                if (Integer.valueOf(2).equals(row.getPersonnelAction())) {
                    finish(row, 4, message("personnelIgnored"));
                }
            }
        }
        log.debug("考勤导入规则过滤完成，batchId={}，来源行={}", batch.getId(), rows.size());
        return blocked;
    }

    /**
     * 消费持有组织日期锁后执行存在性检查，不加载组织每日人数统计。
     *
     * @param batch 已授权批次
     * @param row 当前未处理来源行
     */
    public void filterCurrent(HrAttImportBatch batch, HrAttImportRow row) {
        if (!hasDates(row)) {
            return;
        }
        if (ignoreCode(row, Set.of()) != null) {
            ignoreDate(row, HISTORY_ONLY);
        } else if (rowMapper.existsNativeDay(batch.getOrgId(), firstDay(row), lastDay(row))) {
            ignoreDate(row, NATIVE_DAY);
        }
    }

    /**
     * 仅按日期规则判定来源行资格，供天数和行数同口径统计，不查询数据库。
     *
     * @param row 来源行，不要求人员已匹配或其他业务字段校验通过
     * @param blocked 本次已批量加载的组织原生日结果日期
     * @return 是否整个来源时段均通过日期规则
     */
    public boolean canImportDates(HrAttImportRow row, Set<LocalDate> blocked) {
        return hasDates(row) && ignoreCode(row, blocked) == null;
    }

    /**
     * 固化日期忽略结果，不影响原有人员操作记录。
     *
     * @param row 来源行
     * @param code 日期忽略编码
     */
    private void ignoreDate(HrAttImportRow row, String code) {
        row.setResultCode(code);
        row.setConflictFlag(0);
        row.setConflictAction(null);
        row.setCanOverwrite(false);
        row.setConflictTargetsJson(null);
        finish(row, HrAttImportResultTypeEnum.IGNORED.getCode(), message(NATIVE_DAY.equals(code) ? "nativeDay" : "historyOnly"));
    }

    /**
     * 一次按日期聚合组织原生/管理员日结果，今天及未来由历史日期规则独立处理。
     *
     * @param orgId 当前组织
     * @param rows 日期可识别的来源行
     * @return 历史业务日期及日结果条数
     */
    private Map<LocalDate, Long> nativeDays(Long orgId, List<HrAttImportRow> rows) {
        if (rows.isEmpty()) {
            return Map.of();
        }
        LocalDate from = rows.stream().map(this::firstDay).min(Comparator.naturalOrder()).orElseThrow();
        LocalDate to = rows.stream().map(this::lastDay).max(Comparator.naturalOrder()).orElseThrow();
        LocalDate yesterday = HrAttBusinessDate.of(new Date()).minusDays(1);
        to = to.isAfter(yesterday) ? yesterday : to;
        if (from.isAfter(to)) {
            return Map.of();
        }
        return rowMapper.selectNativeDayCounts(orgId, from, to).stream()
                .collect(Collectors.toMap(HrAttImportDateDayRespVo::getBusinessDate, HrAttImportDateDayRespVo::getNativeResultCount));
    }

    /**
     * 日期可定位才参与文件天数统计，无法解析日期的异常行仍留在报告。
     *
     * @param row 来源行
     * @return 是否有有效的日或时段
     */
    public boolean hasDates(HrAttImportRow row) {
        return row.getStartTime() == null ? row.getBusinessDate() != null
                : row.getEndTime() != null && row.getEndTime().after(row.getStartTime());
    }

    /**
     * 日期忽略不能被人员更换操作重新放开。
     *
     * @param row 来源行
     * @return 是否被日期规则忽略
     */
    public boolean isDateIgnored(HrAttImportRow row) {
        return NATIVE_DAY.equals(row.getResultCode()) || HISTORY_ONLY.equals(row.getResultCode());
    }

    /**
     * 人员忽略和可纠正的匹配问题仍参与上方映射，日期忽略及永久解析异常不参与。
     *
     * @param row 来源行
     * @return 是否计入当前人员映射集合
     */
    public boolean isMappingRow(HrAttImportRow row) {
        return row.getNormalizedDataJson() != null && !isDateIgnored(row)
                && (row.getResultType() == null || Integer.valueOf(2).equals(row.getPersonnelAction())
                || "NO_ORG_USER".equals(row.getResultCode()) || "MAPPED_OVERLAP".equals(row.getResultCode())
                || "TARGET_SOURCE".equals(row.getResultCode()));
    }

    /**
     * 从数据库读取当前冲突并固化到来源行，映射变更后必须重新调用。
     *
     * @param batch 批次
     * @param rows 可导入行
     */
    public void prepareConflicts(HrAttImportBatch batch, List<HrAttImportRow> rows) {
        if (rows.isEmpty()) {
            return;
        }
        Map<Long, List<HrAttImportConflictTarget>> targets = rowMapper.selectConflictTargets(
                batch.getId(), batch.getAttendanceType(), batch.getOrgId(), null).stream()
                .collect(Collectors.groupingBy(HrAttImportConflictTarget::getRowId));
        for (HrAttImportRow row : rows) {
            List<HrAttImportConflictTarget> conflicts = targets.getOrDefault(row.getId(), List.of());
            assignTargets(row, conflicts);
        }
    }

    /**
     * 映射后再检查同批实际目标，保留文件顺序中的首条。
     *
     * @param batch 导入批次
     * @param rows 已按文件及行号排列的来源行
     */
    public void rejectMappedOverlaps(HrAttImportBatch batch, List<HrAttImportRow> rows) {
        Map<Long, Set<LocalDate>> days = new HashMap<>();
        Map<Long, NavigableMap<Long, Long>> intervals = new HashMap<>();
        for (HrAttImportRow row : rows) {
            if (row.getResultType() != null || row.getEmployeeId() == null) {
                continue;
            }
            boolean overlap;
            if (Integer.valueOf(1).equals(batch.getAttendanceType())) {
                overlap = !days.computeIfAbsent(row.getEmployeeId(), ignored -> new HashSet<>()).add(firstDay(row));
            } else {
                NavigableMap<Long, Long> accepted = intervals.computeIfAbsent(row.getEmployeeId(), ignored -> new TreeMap<>());
                long start = row.getStartTime().getTime();
                long end = row.getEndTime().getTime();
                Map.Entry<Long, Long> before = accepted.floorEntry(start);
                Map.Entry<Long, Long> after = accepted.ceilingEntry(start);
                overlap = before != null && before.getValue() > start || after != null && after.getKey() < end;
                if (!overlap) {
                    accepted.put(start, end);
                }
            }
            if (overlap) {
                row.setResultCode("MAPPED_OVERLAP");
                finish(row, HrAttImportResultTypeEnum.EXCEPTION.getCode(), message("batchOverlap"));
            }
        }
    }

    /**
     * 持有组织日期锁后按当前目标自动覆盖钉钉历史，不依赖第二步人工选择。
     *
     * @param batch 批次
     * @param row 来源行
     * @return 是否只有可自动覆盖的钉钉目标
     */
    public boolean refreshTargets(HrAttImportBatch batch, HrAttImportRow row) {
        List<HrAttImportConflictTarget> current = rowMapper.selectConflictTargets(
                batch.getId(), batch.getAttendanceType(), batch.getOrgId(), row.getId());
        assignTargets(row, current);
        return row.getResultType() == null;
    }

    /**
     * 覆盖仅允许钉钉来源，其他来源保持原数据并记异常，不扩展组织日期阻断范围。
     *
     * @param row 来源行
     * @param targets 当前真实冲突目标
     */
    private void assignTargets(HrAttImportRow row, List<HrAttImportConflictTarget> targets) {
        boolean allowed = targets.stream().allMatch(target -> Objects.equals(target.getSource(), 2));
        row.setConflictFlag(targets.isEmpty() ? 0 : 1);
        row.setCanOverwrite(allowed);
        row.setConflictTargetsJson(JSON.toJSONString(targets));
        row.setConflictAction(targets.isEmpty() || !allowed ? null : 2);
        row.setRowStatus(HrAttImportRowStatusEnum.PENDING.getCode());
        row.setResultReason(null);
        if (!allowed) {
            row.setResultCode("TARGET_SOURCE");
            finish(row, HrAttImportResultTypeEnum.EXCEPTION.getCode(), message("nativeConflict"));
        }
    }

    /**
     * 读取导入处理原因的国际化文案。
     *
     * @param reasonKey 原因资源后缀
     * @return 展示文案
     */
    public String message(String reasonKey) {
        return i18nConverter.convertConstant("hr.att.import." + reasonKey, LocaleContextHolder.getLocale());
    }

    /**
     * 来源行结束业务日；日期/半天类型已规范为时段最后一秒，精确午夜保留原日界规则。
     *
     * @param row 来源行
     * @return 最后覆盖日
     */
    public LocalDate lastDay(HrAttImportRow row) {
        return row.getEndTime() == null ? HrAttBusinessDate.of(row.getBusinessDate())
                : HrAttBusinessDate.of(new Date(row.getEndTime().getTime() - 1));
    }

    /**
     * 读取来源行起始业务日。
     *
     * @param row 来源行
     * @return 首个覆盖日
     */
    public LocalDate firstDay(HrAttImportRow row) {
        return HrAttBusinessDate.of(row.getStartTime() == null ? row.getBusinessDate() : row.getStartTime());
    }

    /**
     * 优先限制今天及未来，再检查来源范围任意一天是否被组织原生日结果阻断。
     *
     * @param row 可解析的来源行
     * @param blocked 原生日结果日期
     * @return 稳定的自动忽略编码，允许导入时为空
     */
    private String ignoreCode(HrAttImportRow row, Set<LocalDate> blocked) {
        Date today = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(new Date()));
        if (row.getEndTime() == null) {
            if (!row.getBusinessDate().before(today)) {
                return HISTORY_ONLY;
            }
        } else {
            String rawEnd = JSON.parseObject(row.getOriginalDataJson()).getString("endTimeText");
            boolean precise = rawEnd != null && rawEnd.matches(".*\\d{1,2}:\\d{2}.*");
            if (row.getEndTime().after(today) || (precise && row.getEndTime().equals(today))) {
                return HISTORY_ONLY;
            }
        }
        if (blocked.isEmpty()) {
            return null;
        }
        LocalDate first = firstDay(row);
        LocalDate last = lastDay(row);
        boolean nativeDay = blocked.stream().anyMatch(day -> !day.isBefore(first) && !day.isAfter(last));
        return nativeDay ? NATIVE_DAY : null;
    }

    private void finish(HrAttImportRow row, int result, String reason) {
        row.setResultType(result);
        row.setResultReason(reason);
        row.setProcessedTime(new Date());
        row.setRowStatus(HrAttImportRowStatusEnum.COMPLETED.getCode());
    }
}
