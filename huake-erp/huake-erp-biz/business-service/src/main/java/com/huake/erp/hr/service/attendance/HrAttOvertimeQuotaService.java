package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttOvertimeMapper;
import com.huake.erp.hr.dao.attendance.HrAttOvertimeQuotaMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttOvertime;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeQuota;
import com.huake.erp.hr.enums.attendance.HrAttApplyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttBusinessStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttSourceEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementDayDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementSnapshotDto;
import com.huake.erp.model.base.msg.HrErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 行政考勤加班额度规则服务。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Service
@Slf4j
public class HrAttOvertimeQuotaService extends ServiceImpl<HrAttOvertimeQuotaMapper, HrAttOvertimeQuota> {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    @Resource
    private HrAttApplyMapper applyMapper;
    @Resource
    private HrAttOvertimeMapper overtimeMapper;


    /**
     * 按ruleId查询。
     *
     * @param ruleId ruleIdID
     * @param orgId  组织ID
     * @return 列表
     */
    public List<HrAttOvertimeQuota> listByRuleId(Long ruleId, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttOvertimeQuota>()
                .eq(HrAttOvertimeQuota::getRuleId, ruleId)
                .eq(HrAttOvertimeQuota::getOrgId, orgId));
    }

    /**
     * 按ruleId删除（整体重写前调用）。
     *
     * @param ruleId ruleIdID
     * @param orgId  组织ID
     */
    public void removeByRuleId(Long ruleId, Long orgId) {
        remove(new LambdaQueryWrapper<HrAttOvertimeQuota>()
                .eq(HrAttOvertimeQuota::getRuleId, ruleId)
                .eq(HrAttOvertimeQuota::getOrgId, orgId));
    }

    /**
     * 按规则ID集合批量查询（列表页聚合回填用）。
     *
     * @param ruleIds 规则ID列表
     * @param orgId   组织ID
     * @return 列表
     */
    public List<HrAttOvertimeQuota> listByRuleIdList(List<Long> ruleIds, Long orgId) {
        if (ruleIds == null || ruleIds.isEmpty()) {
            return List.of();
        }
        return list(new LambdaQueryWrapper<HrAttOvertimeQuota>()
                .in(HrAttOvertimeQuota::getRuleId, ruleIds)
                .eq(HrAttOvertimeQuota::getOrgId, orgId));
    }

    /**
     * 试算与提交共用额度处理：先截断有效分钟，再按原日结算配置计算调休，不二次取整。
     * 提交调用方须持有员工锁；排除当前申请，避免其重提或校验时重复占用。
     */
    public void applyToSettlement(Long orgId, Long userId, Long applyId, List<HrAttOvertimeQuota> quotas,
                                  HrAttOvertimeSettlementSnapshotDto snapshot) {
        applyToSettlement(orgId, userId, applyId, quotas, snapshot, null);
    }

    /** 实际结算复用提交额度规则，当前申请其他业务日仍参加周期占用。 */
    public void applyToActualSettlement(Long orgId, Long userId, Long applyId, List<HrAttOvertimeQuota> quotas,
                                        HrAttOvertimeSettlementDayDto day) {
        HrAttOvertimeSettlementSnapshotDto snapshot = new HrAttOvertimeSettlementSnapshotDto();
        snapshot.setDays(List.of(day));
        applyToSettlement(orgId, userId, applyId, quotas, snapshot, day.getBizDate());
    }

    private void applyToSettlement(Long orgId, Long userId, Long applyId, List<HrAttOvertimeQuota> quotas,
                                   HrAttOvertimeSettlementSnapshotDto snapshot, String actualDate) {
        List<HrAttOvertimeQuota> effective = quotas.stream()
                .filter(quota -> quota.getPeriod() != null && quota.getLimitHours() != null).toList();
        if (effective.isEmpty()) {
            return;
        }
        List<HrAttOvertimeSettlementDayDto> days = snapshot.getDays().stream()
                .sorted(Comparator.comparing(HrAttOvertimeSettlementDayDto::getBizDate)).toList();
        LocalDate first = LocalDate.parse(days.get(0).getBizDate());
        LocalDate last = LocalDate.parse(days.get(days.size() - 1).getBizDate());
        LocalDate from = effective.stream().map(quota -> periodStart(first, quota.getPeriod())).min(LocalDate::compareTo).orElse(first);
        LocalDate to = effective.stream().map(quota -> periodEnd(last, quota.getPeriod())).max(LocalDate::compareTo).orElse(last.plusDays(1));
        List<HrAttApply> occupied = applyMapper.selectList(new LambdaQueryWrapper<HrAttApply>()
                .eq(HrAttApply::getOrgId, orgId).eq(HrAttApply::getUserId, userId)
                .ne(actualDate == null && JHLongUtil.isNotNullOrZero(applyId), HrAttApply::getId, applyId)
                .eq(HrAttApply::getApplyType, HrAttApplyTypeEnum.OVERTIME.getCode())
                .in(HrAttApply::getSource, HrAttSourceEnum.NATIVE.getCode(), HrAttSourceEnum.ADMIN.getCode())
                .in(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.APPROVING.getCode(), HrAttBusinessStatusEnum.APPROVED.getCode())
                .lt(HrAttApply::getStartTime, Date.from(to.atStartOfDay(BUSINESS_ZONE).toInstant()))
                .gt(HrAttApply::getEndTime, Date.from(from.atStartOfDay(BUSINESS_ZONE).toInstant())));
        Map<Long, HrAttOvertime> details = occupied.isEmpty() ? Map.of() : overtimeMapper.selectList(
                        new LambdaQueryWrapper<HrAttOvertime>().eq(HrAttOvertime::getOrgId, orgId)
                                .in(HrAttOvertime::getApplyId, occupied.stream().map(HrAttApply::getId).toList())
                                .select(HrAttOvertime::getApplyId, HrAttOvertime::getOvertimeDateType, HrAttOvertime::getSettlementSnapshot))
                .stream().collect(Collectors.toMap(HrAttOvertime::getApplyId, Function.identity()));
        Map<HrAttOvertimeQuota, Map<LocalDate, Integer>> remainingByQuota = new LinkedHashMap<>();
        for (HrAttOvertimeQuota quota : effective) {
            if (!Objects.equals(quota.getOverHandle(), 1)) {
                continue;
            }
            Map<LocalDate, Integer> remaining = new LinkedHashMap<>();
            for (LocalDate start : quotaDays(quota, days).keySet()) {
                int consumed = occupiedMinutes(quota, start, occupied, details, applyId, actualDate);
                int limit = quota.getLimitHours().multiply(BigDecimal.valueOf(60)).intValueExact();
                remaining.put(start, Math.max(0, limit - consumed));
            }
            remainingByQuota.put(quota, remaining);
        }
        // 同一业务日取所有命中额度的共同余量，再一起占用，结果不依赖额度规则的查询顺序。
        for (HrAttOvertimeSettlementDayDto day : days) {
            LocalDate date = LocalDate.parse(day.getBizDate());
            int accepted = day.getValidMinutes();
            for (Map.Entry<HrAttOvertimeQuota, Map<LocalDate, Integer>> entry : remainingByQuota.entrySet()) {
                if (matches(entry.getKey(), day.getDateType())) {
                    accepted = Math.min(accepted, entry.getValue().get(periodStart(date, entry.getKey().getPeriod())));
                }
            }
            if (accepted < day.getValidMinutes()) {
                day.setQuotaLimited(true);
                day.setValidMinutes(accepted);
            }
            for (Map.Entry<HrAttOvertimeQuota, Map<LocalDate, Integer>> entry : remainingByQuota.entrySet()) {
                if (matches(entry.getKey(), day.getDateType())) {
                    LocalDate start = periodStart(date, entry.getKey().getPeriod());
                    entry.getValue().put(start, entry.getValue().get(start) - accepted);
                }
            }
        }
        for (HrAttOvertimeQuota quota : effective) {
            if (Objects.equals(quota.getOverHandle(), 1)) {
                continue;
            }
            for (Map.Entry<LocalDate, List<HrAttOvertimeSettlementDayDto>> period : quotaDays(quota, days).entrySet()) {
                int consumed = occupiedMinutes(quota, period.getKey(), occupied, details, applyId, actualDate);
                int requested = Math.toIntExact(period.getValue().stream().mapToLong(HrAttOvertimeSettlementDayDto::getValidMinutes).sum());
                int limit = quota.getLimitHours().multiply(BigDecimal.valueOf(60)).intValueExact();
                if ((long) consumed + requested <= limit) {
                    continue;
                }
                if (Objects.equals(quota.getOverHandle(), 2)) {
                    if (actualDate != null) {
                        // 超额拒绝时保留打卡事实，实际加班结算为零。
                        period.getValue().forEach(day -> day.setValidMinutes(0));
                        continue;
                    }
                    throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_QUOTA_DETAILS_EXCEEDED,
                            period.getKey().toString(), periodEnd(period.getKey(), quota.getPeriod()).minusDays(1).toString(),
                            quota.getLimitHours().setScale(2, RoundingMode.HALF_UP).toPlainString(), hours(consumed), hours(requested));
                }
                log.info("加班额度超额提示，orgId={}，userId={}，quotaId={}，consumed={}，requested={}，limit={}",
                        orgId, userId, quota.getId(), consumed, requested, limit);
            }
        }
        for (HrAttOvertimeSettlementDayDto day : days) {
            int unitMinutes = Objects.equals(day.getDurationUnit(), 1) ? day.getDayMinutes() : 60;
            day.setDurationValue(BigDecimal.valueOf(day.getValidMinutes()).divide(BigDecimal.valueOf(unitMinutes), 8, RoundingMode.HALF_UP));
            if (Objects.equals(day.getSettleType(), 2)) {
                day.setCompMinutes(HrAttOvertimeSettlementSupport.compensationMinutes(day.getValidMinutes(),
                        day.getDurationUnit(), day.getDayMinutes(), day.getCompRatio(), day.getCompUnitMinutes()));
            }
        }
    }

    /**
     * 按本规则适用的日期类型和累计周期分组，跨日申请共享同周期额度。
     */
    private Map<LocalDate, List<HrAttOvertimeSettlementDayDto>> quotaDays(HrAttOvertimeQuota quota,
                                                                          List<HrAttOvertimeSettlementDayDto> days) {
        return days.stream().filter(day -> matches(quota, day.getDateType()))
                .collect(Collectors.groupingBy(day -> periodStart(LocalDate.parse(day.getBizDate()), quota.getPeriod()),
                        LinkedHashMap::new, Collectors.toList()));
    }

    /**
     * 新快照按命中日期和周期累计有效分钟；无逐日快照的旧单沿用开始日及原申请分钟。
     */
    private int occupiedMinutes(HrAttOvertimeQuota quota, LocalDate start, List<HrAttApply> occupied,
                                Map<Long, HrAttOvertime> details, Long currentApplyId, String actualDate) {
        LocalDate end = periodEnd(start, quota.getPeriod());
        int consumed = 0;
        for (HrAttApply apply : occupied) {
            HrAttOvertime overtime = details.get(apply.getId());
            HrAttOvertimeSettlementSnapshotDto snapshot = overtime == null ? null
                    : HrAttOvertimeSettlementSupport.read(overtime.getSettlementSnapshot());
            if (snapshot == null) {
                if (actualDate != null && Objects.equals(currentApplyId, apply.getId())) {
                    continue;
                }
                LocalDate date = apply.getStartTime().toInstant().atZone(BUSINESS_ZONE).toLocalDate();
                if (!date.isBefore(start) && date.isBefore(end) && overtime != null && matches(quota, overtime.getOvertimeDateType())) {
                    consumed = Math.addExact(consumed, apply.getDurationMinutes() == null ? 0 : apply.getDurationMinutes());
                }
                continue;
            }
            for (HrAttOvertimeSettlementDayDto day : snapshot.getDays()) {
                if (Objects.equals(currentApplyId, apply.getId()) && day.getBizDate().equals(actualDate)) {
                    continue;
                }
                LocalDate date = LocalDate.parse(day.getBizDate());
                if (!date.isBefore(start) && date.isBefore(end) && matches(quota, day.getDateType())) {
                    consumed = Math.addExact(consumed,
                            day.getActualMinutes() == null ? day.getValidMinutes() : day.getActualMinutes());
                }
            }
        }
        return consumed;
    }

    /**
     * 额度类型按当前业务日匹配，混合日期不再只看开始日。
     */
    private boolean matches(HrAttOvertimeQuota quota, Integer dateType) {
        if (quota.getDateType() == null || dateType == null) {
            return false;
        }
        return Arrays.stream(quota.getDateType().split(",")).map(String::trim)
                .anyMatch(type -> type.equals(String.valueOf(dateType)));
    }

    /**
     * 每日、自然周或自然月的起点。
     */
    private LocalDate periodStart(LocalDate date, Integer period) {
        return switch (period) {
            case 2 -> date.with(DayOfWeek.MONDAY);
            case 3 -> date.withDayOfMonth(1);
            default -> date;
        };
    }

    /**
     * 周期终点为开区间。
     */
    private LocalDate periodEnd(LocalDate date, Integer period) {
        return switch (period) {
            case 2 -> periodStart(date, period).plusWeeks(1);
            case 3 -> periodStart(date, period).plusMonths(1);
            default -> date.plusDays(1);
        };
    }

    /**
     * 提示统一使用小时字符串，避免MessageFormat自动格式化分钟。
     */
    private String hours(int minutes) {
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP).toPlainString();
    }

}
