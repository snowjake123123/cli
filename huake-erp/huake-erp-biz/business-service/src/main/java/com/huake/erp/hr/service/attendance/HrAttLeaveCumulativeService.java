package com.huake.erp.hr.service.attendance;

import com.huake.erp.hr.dao.attendance.HrAttLeaveCoverMapper;
import com.huake.erp.hr.entity.attendance.HrAttLeaveCover;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveCumulativePeriodVo;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 请假累计上限聚合服务。
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Service
public class HrAttLeaveCumulativeService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    @Resource
    private HrAttLeaveCoverMapper leaveCoverMapper;

    /**
     * 判断当前申请加入历史审批中、已通过记录后是否超过周期上限。
     */
    public boolean exceedsLimit(HrAttLeaveRuleContext context) {
        List<HrAttLeaveCover> covers = context.getCovers();
        if (covers == null || covers.isEmpty()) {
            return false;
        }
        Integer periodType = context.getLeaveType().getCumulativePeriod();
        if (!Objects.equals(periodType, 1) && !Objects.equals(periodType, 2)) {
            return true;
        }
        Map<String, Integer> currentMinutes = covers.stream().collect(Collectors.groupingBy(
                cover -> periodKey(toLocalDate(cover.getBizDate()), periodType),
                Collectors.summingInt(HrAttLeaveCover::getMinutes)));
        LocalDate firstDate = covers.stream().map(HrAttLeaveCover::getBizDate).map(this::toLocalDate)
                .min(LocalDate::compareTo).orElseThrow();
        LocalDate lastDate = covers.stream().map(HrAttLeaveCover::getBizDate).map(this::toLocalDate)
                .max(LocalDate::compareTo).orElseThrow();
        LocalDate rangeStart = Objects.equals(periodType, 1)
                ? firstDate.withDayOfYear(1) : firstDate.withDayOfMonth(1);
        LocalDate rangeEnd = Objects.equals(periodType, 1)
                ? lastDate.withDayOfYear(lastDate.lengthOfYear())
                : lastDate.withDayOfMonth(lastDate.lengthOfMonth());
        List<HrAttLeaveCumulativePeriodVo> history = leaveCoverMapper.selectCumulativeMinutes(
                context.getApply().getOrgId(), context.getApply().getUserId(), context.getLeaveType().getId(),
                periodType, toDate(rangeStart), toDate(rangeEnd), context.getApply().getId());
        Map<String, Integer> historyMinutes = new HashMap<>();
        for (HrAttLeaveCumulativePeriodVo item : history) {
            historyMinutes.put(item.getPeriodKey(), item.getUsedMinutes() == null ? 0 : item.getUsedMinutes());
        }
        int limitMinutes = context.getLeaveType().getCumulativeDays() == null ? 0
                : context.getLeaveType().getCumulativeDays() * context.getUnitMinutes();
        if (limitMinutes <= 0) {
            return true;
        }
        return currentMinutes.entrySet().stream().anyMatch(entry ->
                historyMinutes.getOrDefault(entry.getKey(), 0) + entry.getValue() > limitMinutes);
    }

    private String periodKey(LocalDate date, Integer periodType) {
        return Objects.equals(periodType, 1) ? String.valueOf(date.getYear())
                : String.format("%04d-%02d", date.getYear(), date.getMonthValue());
    }

    private LocalDate toLocalDate(Date value) {
        return Instant.ofEpochMilli(value.getTime()).atZone(BUSINESS_ZONE).toLocalDate();
    }

    private Date toDate(LocalDate value) {
        return Date.from(value.atStartOfDay(BUSINESS_ZONE).toInstant());
    }
}
