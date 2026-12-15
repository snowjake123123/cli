package com.huake.erp.hr.service.attendance;

import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.hr.dao.attendance.HrAttRecordDetailMapper;
import com.huake.erp.hr.entity.attendance.HrAttLeaveCover;
import com.huake.erp.hr.entity.attendance.HrAttShiftRuleSnapshot;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordDayReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordApplicationGroupRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordApplicationRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordDaySummaryRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordEmployeeRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * 指定考勤业务日的生效申请分组，复用冻结覆盖及区间运算，不重建节点。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Slf4j
@Service
public class HrAttRecordApplicationService {

    @Resource
    private HrAttRecordDetailMapper detailMapper;
    @Resource
    private HrAttDayConfigService dayConfigService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 在已校验员工组织且开启只读事务的详情入口内批量装配该日申请。
     *
     * @param orgId 可信登录组织
     * @param employee 已校验的员工摘要
     * @param request 员工及业务日期
     * @param row 该日已保存结果，可为空
     * @return 类型分组，请假进一步按假期类型ID分组
     */
    public List<HrAttRecordApplicationGroupRespVo> list(Long orgId, HrAttRecordEmployeeRespVo employee,
                                                       HrAttRecordDayReqVo request, HrAttRecordDaySummaryRespVo row) {
        log.debug("装配考勤日申请，orgId={}，employeeId={}，day={}", orgId, employee.getEmployeeId(), request.getAttendanceDate());
        // 1. 仅申请时长需要业务日配置；不使用人工调整输入、不访问最新班次主档。
        HrAttPunchDayContext context = context(orgId, employee, request, row);
        Date from = HrAttBusinessDate.startOfDay(request.getAttendanceDate());
        HrAttShiftRuleSnapshot shift = context == null ? null : context.getShiftSnapshot();
        Date to = HrAttDayCalcService.applyRangeEnd(from, shift == null ? List.of() : shift.getSegments());
        List<Date[]> work = context == null ? null : shift == null ? List.of()
                : HrAttDayTimeRanges.work(from, shift.getSegments(), shift.getRests());
        // 2. 申请、固化覆盖及当日出差片段批量读取，不加载节点或展开明细。
        List<HrAttRecordApplicationRespVo> applications = detailMapper.selectApplications(orgId,
                employee.getEmployeeId(), request.getAttendanceDate(), from, to);
        Map<Long, List<HrAttLeaveCover>> covers = detailMapper.selectLeaveCovers(orgId, employee.getEmployeeId(),
                request.getAttendanceDate()).stream().collect(Collectors.groupingBy(HrAttLeaveCover::getApplyId));
        Map<Long, BigDecimal> travelDays = applications.stream().anyMatch(application -> Integer.valueOf(3).equals(application.getApplyType()))
                ? detailMapper.selectTravelDays(orgId, employee.getEmployeeId(), request.getAttendanceDate()).stream()
                    .collect(Collectors.toMap(HrAttRecordApplicationRespVo::getApplyId, HrAttRecordApplicationRespVo::getDurationDays))
                : Map.of();
        Map<String, List<HrAttRecordApplicationRespVo>> groups = new LinkedHashMap<>();
        for (HrAttRecordApplicationRespVo application : applications) {
            List<HrAttLeaveCover> ownCovers = covers.getOrDefault(application.getApplyId(), List.of());
            fillDuration(application, ownCovers, work, from, to);
            if (Integer.valueOf(3).equals(application.getApplyType()) && !Integer.valueOf(2).equals(application.getSource())) {
                application.setDurationDays(travelDays.get(application.getApplyId()));
            }
            String key = application.getApplyType() + ":" + (application.getLeaveTypeId() == null
                    ? application.getLeaveTypeName() : application.getLeaveTypeId());
            groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(application);
        }
        List<HrAttRecordApplicationGroupRespVo> result = groups.values().stream().map(this::summarize).toList();
        log.debug("装配考勤日申请完成，employeeId={}，applyCount={}，groupCount={}",
                employee.getEmployeeId(), applications.size(), result.size());
        return result;
    }

    private HrAttPunchDayContext context(Long orgId, HrAttRecordEmployeeRespVo employee,
                                         HrAttRecordDayReqVo request, HrAttRecordDaySummaryRespVo row) {
        if (row != null && Integer.valueOf(1).equals(row.getSource()) && JHLongUtil.isNotNullOrZero(row.getUserId())) {
            return dayConfigService.load(orgId, row.getUserId(), HrAttBusinessDate.startOfDay(request.getAttendanceDate()), false);
        }
        if (row == null && JHLongUtil.isNotNullOrZero(employee.getUserId())
                && !request.getAttendanceDate().isBefore(HrAttBusinessDate.of(new Date()))) {
            // 今天尚未落日结果时也能只读解析班次，保留跨夜申请范围和当日时长。
            return dayConfigService.load(orgId, employee.getUserId(), HrAttBusinessDate.startOfDay(request.getAttendanceDate()), false);
        }
        // 历史缺少日依据或外部来源，不能用最新班次伪造分钟；固化请假仍能独立展示。
        return null;
    }

    private void fillDuration(HrAttRecordApplicationRespVo application, List<HrAttLeaveCover> covers,
                              List<Date[]> work, Date from, Date to) {
        if (Integer.valueOf(2).equals(application.getSource())) {
            return;
        }
        if (Integer.valueOf(1).equals(application.getApplyType()) && !covers.isEmpty()) {
            application.setDurationMinutes(covers.stream().allMatch(cover -> cover.getMinutes() != null)
                    ? covers.stream().mapToInt(HrAttLeaveCover::getMinutes).sum() : null);
        } else if (Integer.valueOf(4).equals(application.getApplyType())) {
            // 加班固化的是整单有效分钟；跨业务区间没有逐日有效明细，禁止按比例猜分或整单重复计入。
            boolean whole = application.getStartTime() != null && application.getEndTime() != null
                    && !application.getStartTime().before(from) && !application.getEndTime().after(to);
            application.setDurationMinutes(whole ? application.getApprovedMinutes() : null);
        } else if (work != null && application.getStartTime() != null && application.getEndTime() != null) {
            application.setDurationMinutes(HrAttDayTimeRanges.minutes(HrAttDayTimeRanges.intersect(work,
                    List.<Date[]>of(new Date[]{application.getStartTime(), application.getEndTime()}))));
        }
        if (Integer.valueOf(1).equals(application.getApplyType()) && application.getDurationMinutes() != null
                && application.getUnitMinutes() != null && application.getUnitMinutes() > 0
                && (Integer.valueOf(1).equals(application.getDurationUnit()) || Integer.valueOf(2).equals(application.getDurationUnit()))) {
            application.setDurationDays(BigDecimal.valueOf(application.getDurationMinutes())
                    .divide(BigDecimal.valueOf(application.getUnitMinutes()), 4, RoundingMode.HALF_UP));
        }
    }

    private HrAttRecordApplicationGroupRespVo summarize(List<HrAttRecordApplicationRespVo> applications) {
        // 单据主查询不连接覆盖片段；再次按ID去重，防止异常重复明细放大条数。
        Map<Long, HrAttRecordApplicationRespVo> distinct = new LinkedHashMap<>();
        applications.forEach(application -> distinct.putIfAbsent(application.getApplyId(), application));
        HrAttRecordApplicationRespVo first = applications.get(0);
        HrAttRecordApplicationGroupRespVo group = new HrAttRecordApplicationGroupRespVo();
        group.setApplyType(first.getApplyType());
        group.setLeaveTypeId(first.getLeaveTypeId());
        group.setLeaveTypeName(first.getLeaveTypeName());
        group.setApplyIds(new ArrayList<>(distinct.keySet()));
        group.setCount(distinct.size());
        if (distinct.values().stream().allMatch(application -> application.getDurationMinutes() != null)) {
            group.setDurationMinutes(distinct.values().stream().mapToInt(HrAttRecordApplicationRespVo::getDurationMinutes).sum());
        }
        if (distinct.values().stream().allMatch(application -> application.getDurationDays() != null)) {
            group.setDurationDays(distinct.values().stream().map(HrAttRecordApplicationRespVo::getDurationDays)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
        }
        if (distinct.values().stream().allMatch(application -> Integer.valueOf(2).equals(application.getSource()))) {
            group.setDurationText(distinct.values().stream().map(HrAttRecordApplicationRespVo::getSourceDurationText)
                    .filter(text -> text != null && !text.isBlank()).collect(Collectors.joining("、")));
        } else {
            group.setDurationText(formatDuration(group));
        }
        return group;
    }

    /**
     * 汇总后格式化申请时长，天数优先，不使用整单时长或固定工作日分钟猜算。
     *
     * @param group 当日申请分组汇总
     * @return 国际化天/小时文本，无可信依据时为空
     */
    private String formatDuration(HrAttRecordApplicationGroupRespVo group) {
        BigDecimal value = group.getDurationDays();
        String key = "hr.att.record.duration.day";
        if (value == null) {
            // 出差必须有当日半天片段，不能用整单天数或固定480分钟折算缺失依据。
            if (Integer.valueOf(3).equals(group.getApplyType()) || group.getDurationMinutes() == null) {
                return null;
            }
            value = BigDecimal.valueOf(group.getDurationMinutes()).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
            key = "hr.att.record.duration.hour";
        }
        if (value.signum() < 0) {
            return null;
        }
        String pattern = i18nConverter.convertConstant(key, UserLocaleContextHolder.getLocale());
        return String.format(Locale.ROOT, pattern, value.stripTrailingZeros().toPlainString());
    }
}
