package com.huake.erp.hr.service.attendance;

import com.huake.erp.hr.dao.attendance.HrAttConfirmMapper;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmApplicationSourceDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmDaySourceDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementDayDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementSnapshotDto;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * 汇集考勤确认所用的正式日结果与有效申请事实。
 *
 * @author sunxk
 * @since 2026-11-11
 */
@Service
public class HrAttConfirmMonthSourceService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    @Resource
    private HrAttConfirmMapper confirmMapper;
    /** 整月统一读取；未来未计算的原生占位行不作为出勤或异常事实。 */
    public List<HrAttConfirmDaySourceDto> merge(Long orgId, Long userId, String statMonth,
                                               List<HrAttConfirmDaySourceDto> days,
                                               Map<String, Integer> travelDays) {
        YearMonth month = YearMonth.parse(statMonth);
        return merge(orgId, userId, statMonth, days, travelDays,
                confirmMapper.selectLeaveDayMinutes(orgId, userId, month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString()),
                confirmMapper.selectApplicationSources(orgId, userId, month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString()));
    }

    /** 批量入口只消费已按用户分组的本批事实，人员循环内禁止回源查询。 */
    public List<HrAttConfirmDaySourceDto> merge(Long orgId, Long userId, String statMonth,
                                               List<HrAttConfirmDaySourceDto> days, Map<String, Integer> travelDays,
                                               List<HrAttConfirmDaySourceDto> leaveDays,
                                               List<HrAttConfirmApplicationSourceDto> applications) {
        YearMonth month = YearMonth.parse(statMonth);
        Map<LocalDate, HrAttConfirmDaySourceDto> result = new TreeMap<>();
        LocalDate today = LocalDate.now(ZONE);
        for (HrAttConfirmDaySourceDto day : days) {
            LocalDate date = date(day.getBizDate());
            if (date.isAfter(today) && Objects.equals(day.getSource(), 1) && day.getActualAttendanceFlag() == null) {
                continue;
            }
            result.put(date, day);
        }
        Map<LocalDate, HrAttConfirmDaySourceDto> facts = new TreeMap<>();
        Set<String> officialOnly = new HashSet<>();
        for (HrAttConfirmDaySourceDto day : leaveDays) {
            add(facts, date(day.getBizDate()), 1, day.getLeaveMinutes());
        }
        for (HrAttConfirmApplicationSourceDto apply : applications) {
            HrAttOvertimeSettlementSnapshotDto settlement = Objects.equals(apply.getApplyType(), 4)
                    ? HrAttOvertimeSettlementSupport.read(apply.getSettlementSnapshot()) : null;
            if (settlement != null) {
                for (HrAttOvertimeSettlementDayDto day : settlement.getDays()) {
                    LocalDate bizDate = LocalDate.parse(day.getBizDate());
                    if (YearMonth.from(bizDate).equals(month)) {
                        add(facts, bizDate, 4, day.getValidMinutes());
                    }
                }
            } else {
                addInterval(facts, officialOnly, apply, month);
            }
        }
        for (Map.Entry<String, Integer> travel : travelDays.entrySet()) {
            facts.computeIfAbsent(LocalDate.parse(travel.getKey()), this::applicationDay)
                    .setTravelHalfDays(travel.getValue());
        }
        facts.keySet().forEach(day -> result.computeIfAbsent(day, this::applicationDay));
        for (Map.Entry<LocalDate, HrAttConfirmDaySourceDto> entry : result.entrySet()) {
            HrAttConfirmDaySourceDto fact = facts.get(entry.getKey());
            HrAttConfirmDaySourceDto day = entry.getValue();
            boolean nativeResult = Objects.equals(day.getSource(), 1);
            // 原生申请类指标以有效审批事实为准，取消后即不再保留重算前的旧时长。
            // 外部正式数值及无法重新分日的历史快照保留原值；人工修订在本次合并之后生效。
            if (nativeResult && !officialOnly.contains(entry.getKey() + ":1")) {
                day.setLeaveMinutes(fact == null ? 0 : zero(fact.getLeaveMinutes()));
            } else if (day.getLeaveMinutes() == null && fact != null) {
                day.setLeaveMinutes(fact.getLeaveMinutes());
            }
            if (nativeResult && !officialOnly.contains(entry.getKey() + ":2")) {
                day.setOutMinutes(fact == null ? 0 : zero(fact.getOutMinutes()));
            } else if (day.getOutMinutes() == null && fact != null) {
                day.setOutMinutes(fact.getOutMinutes());
            }
            if (nativeResult && !officialOnly.contains(entry.getKey() + ":4")) {
                day.setOvertimeMinutes(fact == null ? 0 : zero(fact.getOvertimeMinutes()));
            } else if (day.getOvertimeMinutes() == null && fact != null) {
                day.setOvertimeMinutes(fact.getOvertimeMinutes());
            }
            day.setUserId(userId);
        }
        return new ArrayList<>(result.values());
    }

    /** 单日使用冻结总量；跨日仅在冻结量等于自然区间时切分，不按当前班次推算。 */
    private void addInterval(Map<LocalDate, HrAttConfirmDaySourceDto> facts,
                             Set<String> officialOnly,
                             HrAttConfirmApplicationSourceDto apply, YearMonth month) {
        if (apply.getStartTime() == null || apply.getEndTime() == null) {
            return;
        }
        LocalDateTime start = apply.getStartTime().toInstant().atZone(ZONE).toLocalDateTime();
        LocalDateTime end = apply.getEndTime().toInstant().atZone(ZONE).toLocalDateTime();
        if (!end.isAfter(start)) {
            return;
        }
        Integer minutes = Objects.equals(apply.getApplyType(), 4) && apply.getValidMinutes() != null
                ? apply.getValidMinutes() : apply.getDurationMinutes();
        LocalDate last = end.minusNanos(1).toLocalDate();
        if (start.toLocalDate().equals(last)) {
            if (YearMonth.from(last).equals(month)) {
                if (minutes == null || minutes < 0) {
                    // 申请冻结时长缺失时保留已有日结果，不用0覆盖已知值。
                    officialOnly.add(last + ":" + apply.getApplyType());
                } else {
                    add(facts, last, apply.getApplyType(), minutes);
                }
            }
            return;
        }
        LocalDate first = start.toLocalDate().isBefore(month.atDay(1)) ? month.atDay(1) : start.toLocalDate();
        LocalDate stop = last.isAfter(month.atEndOfMonth()) ? month.atEndOfMonth() : last;
        boolean naturalDuration = minutes != null && minutes >= 0 && !Objects.equals(apply.getApplyType(), 1)
                && Duration.between(start, end).toMinutes() == minutes;
        for (LocalDate day = first; !day.isAfter(stop); day = day.plusDays(1)) {
            if (!naturalDuration) {
                // 缺少分日依据时保留已有正式数值，不猜分摊，也不阻断下载或下发。
                officialOnly.add(day + ":" + apply.getApplyType());
                continue;
            }
            LocalDateTime left = start.isAfter(day.atStartOfDay()) ? start : day.atStartOfDay();
            LocalDateTime right = end.isBefore(day.plusDays(1).atStartOfDay()) ? end : day.plusDays(1).atStartOfDay();
            int amount = Math.toIntExact(Duration.between(start, right).toMinutes() - Duration.between(start, left).toMinutes());
            add(facts, day, apply.getApplyType(), amount);
        }
    }

    /** 同一天同类申请先相加，避免覆盖或与正式结果重复累计。 */
    private void add(Map<LocalDate, HrAttConfirmDaySourceDto> facts, LocalDate date, int type, Integer minutes) {
        if (minutes == null || minutes < 0) {
            return;
        }
        HrAttConfirmDaySourceDto day = facts.computeIfAbsent(date, this::applicationDay);
        switch (type) {
            case 1 -> day.setLeaveMinutes(Math.addExact(zero(day.getLeaveMinutes()), minutes));
            case 2 -> day.setOutMinutes(Math.addExact(zero(day.getOutMinutes()), minutes));
            case 4 -> day.setOvertimeMinutes(Math.addExact(zero(day.getOvertimeMinutes()), minutes));
            default -> throw new IllegalArgumentException("Unsupported attendance application type");
        }
    }

    /** 仅承载审批事实的确认日行；实际出勤、排班和异常均保持未知，不计为已发生。 */
    private HrAttConfirmDaySourceDto applicationDay(LocalDate date) {
        HrAttConfirmDaySourceDto day = new HrAttConfirmDaySourceDto();
        day.setBizDate(Date.from(date.atStartOfDay(ZONE).toInstant()));
        day.setApplicationFactOnly(true);
        day.setPunchNodesJson("[]");
        return day;
    }

    /** JDBC日期统一按业务时区解析。 */
    private LocalDate date(Date value) {
        return value.toInstant().atZone(ZONE).toLocalDate();
    }

    /** 未分配的同类分钟从0累计。 */
    private int zero(Integer value) {
        return value == null ? 0 : value;
    }
}
