package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttGroupScopeMapper;
import com.huake.erp.hr.dao.attendance.HrAttHolidayDateMapper;
import com.huake.erp.hr.dao.attendance.HrAttMyAttendanceMapper;
import com.huake.erp.hr.entity.attendance.HrAttHolidayDate;
import com.huake.erp.hr.entity.attendance.HrAttShiftRuleSnapshot;
import com.huake.erp.hr.enums.attendance.HrAttSourceEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.dto.attendance.HrAttDayRuleVo;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportedDayDurationDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.req.attendance.HrAttMyDayReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttMyMonthReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordDayReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordMonthReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttActiveUserVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttMyApplicationGroupRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttMyCalendarDayRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttMyDayRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttMyDayResultRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttMyMonthRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttMyMonthSummaryRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttMyNodeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordDayRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordDaySummaryRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordMonthRespVo;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Web与App共用的本人考勤只读入口，不建节点、不重算、不写日结果。
 *
 * @author lwk
 * @since 2026-10-20
 */
@Slf4j
@Service
public class HrAttMyAttendanceService {
    @Resource
    private HrAttImportedDisplayService importedDisplayService;

    @Resource
    private HrAttGroupScopeMapper scopeMapper;
    @Resource
    private HrAttRecordDetailService recordDetailService;
    @Resource
    private HrAttMyAttendanceMapper myMapper;
    @Resource
    private HrAttHolidayDateMapper holidayMapper;
    @Resource
    private HrAttDayRuleService dayRuleService;
    @Resource
    private HrAttDayConfigService dayConfigService;

    /**
     * 返回完整自然月日历及截至今天的月统计，未来排班不计入统计。
     *
     * @param request 查询月份，不接受人员或组织参数
     * @return 月历和两端共用统计
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<HrAttMyMonthRespVo> month(HrAttMyMonthReqVo request) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("本人考勤月历开始，orgId={}，userId={}，month={}",
                simpleUser.getOrgId(), simpleUser.getUserId(), request.getMonth());
        // 1. 登录态固定员工身份，复用记录详情的月份校验和日结果查询。
        HrAttActiveUserVo employee = requireEmployee(simpleUser);
        HrAttRecordMonthReqVo recordRequest = new HrAttRecordMonthReqVo();
        recordRequest.setEmployeeId(employee.getEmployeeId());
        recordRequest.setMonth(request.getMonth());
        HrAttRecordMonthRespVo saved = recordDetailService.month(recordRequest).getData();
        LocalDate today = HrAttBusinessDate.of(new Date());
        YearMonth month = YearMonth.parse(saved.getMonth());
        LocalDate atEndOfMonth = month.atEndOfMonth();
        LocalDate firstMonthDay = month.atDay(1);
        LocalDate through = firstMonthDay.isAfter(today) ? null
                : atEndOfMonth.isBefore(today) ? atEndOfMonth : today;
        List<HrAttRecordDaySummaryRespVo> rows = saved.getDays().stream()
                .filter(row -> row.getResultId() != null && Objects.equals(row.getUserId(), simpleUser.getUserId())
                        && !HrAttBusinessDate.of(row.getAttendanceDate()).isAfter(today)).toList();
        // 2. 公共日历与未来排班分别批量读取，日循环只做内存合并。
        HrAttMyMonthRespVo response = new HrAttMyMonthRespVo();
        response.setDays(calendar(simpleUser, month, rows, today));
        LocalDate to = through == null ? firstMonthDay : through.plusDays(1);
        HrAttMyMonthSummaryRespVo summary = myMapper.selectExtraSummary(simpleUser.getOrgId(),
                employee.getEmployeeId(), simpleUser.getUserId(), firstMonthDay, to);
        Map<Long, JSONObject> statistics = importedDisplayService.dailyStatistics(simpleUser.getOrgId(), rows.stream()
                .filter(row -> isImportedDay(row.getSource())).map(HrAttRecordDaySummaryRespVo::getResultId).toList());
        List<HrAttImportedDayDurationDto> applicationDays = myMapper.selectApplicationDurationDays(simpleUser.getOrgId(),
                employee.getEmployeeId(), simpleUser.getUserId(), firstMonthDay, to);
        fillSummary(summary, rows, statistics, applicationDays);
        summary.setLeaves(myMapper.selectLeaves(simpleUser.getOrgId(), employee.getEmployeeId(),
                simpleUser.getUserId(), firstMonthDay, to));
        response.setSummary(summary);
        log.debug("本人考勤月历完成，orgId={}，employeeId={}，month={}，savedDays={}",
                simpleUser.getOrgId(), employee.getEmployeeId(), saved.getMonth(), rows.size());
        return BaseResult.ofSuccess(response);
    }

    /**
     * 读取指定日结果与有效节点，生效申请按单返回，不聚合假期类型。
     *
     * @param request 查询业务日期
     * @return 日结果、实际节点和独立申请集合
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<HrAttMyDayRespVo> day(HrAttMyDayReqVo request) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("本人考勤日详情开始，orgId={}，userId={}，day={}",
                simpleUser.getOrgId(), simpleUser.getUserId(), request.getAttendanceDate());
        if (request.getAttendanceDate() == null || request.getAttendanceDate().getYear() < 1000
                || request.getAttendanceDate().getYear() > 9998) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 1. 前端不能指定员工；记录详情与申请均使用同一可信员工。
        HrAttActiveUserVo employee = requireEmployee(simpleUser);
        HrAttRecordDayReqVo recordRequest = new HrAttRecordDayReqVo();
        recordRequest.setEmployeeId(employee.getEmployeeId());
        recordRequest.setAttendanceDate(request.getAttendanceDate());
        HrAttRecordDayRespVo saved = recordDetailService.day(recordRequest).getData();
        LocalDate today = HrAttBusinessDate.of(new Date());
        boolean future = request.getAttendanceDate().isAfter(today);
        HrAttRecordDaySummaryRespVo row = saved.getResult();
        if (row != null && !Objects.equals(row.getUserId(), simpleUser.getUserId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        // 2. 未来展示计划；历史有冻结结果时沿用冻结版本，缺行时仅为详情临时解析当前配置。
        HrAttMyDayRespVo response = new HrAttMyDayRespVo();
        response.setAttendanceDate(request.getAttendanceDate());
        response.setResult(future ? null : dayResult(row));
        // 对外仅暴露本人专用契约，复用查询不能把管理端VO直接挂到响应。
        response.setTimeline(future ? List.of() : saved.getTimeline().stream()
                .map(node -> BeanUtil.copyProperties(node, HrAttMyNodeRespVo.class)).toList());
        response.setDateType(row == null ? null : row.getDateType());
        boolean historyMissing = request.getAttendanceDate().isBefore(today) && row == null;
        boolean canResolve = historyMissing || !request.getAttendanceDate().isBefore(today)
                || row != null && Integer.valueOf(1).equals(row.getSource());
        HrAttPunchDayContext context = null;
        if (canResolve) {
            Date attendanceDate = HrAttBusinessDate.startOfDay(request.getAttendanceDate());
            try {
                context = historyMissing
                        ? dayConfigService.loadForApplication(simpleUser.getOrgId(), simpleUser.getUserId(), attendanceDate)
                        : dayConfigService.load(simpleUser.getOrgId(), simpleUser.getUserId(), attendanceDate, false);
            } catch (ServiceException exception) {
                if (historyMissing || !request.getAttendanceDate().isBefore(today) || row == null
                        || !Integer.valueOf(1).equals(row.getSource())
                        || exception.getResultCode().getCode() != HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED.getCode()) {
                    throw exception;
                }
                // 历史结果仍保留原值；仅在其冻结配置已缺失时回退计划展示，避免详情接口整体报错。
                log.warn("本人历史考勤引用的冻结配置不可用，使用当前配置展示计划，orgId={}, userId={}, day={}",
                        simpleUser.getOrgId(), simpleUser.getUserId(), request.getAttendanceDate(), exception);
                context = dayConfigService.loadCurrentForDisplay(simpleUser.getOrgId(), simpleUser.getUserId(), attendanceDate);
            }
            fillPlan(response, context);
        }
        if (!future && row != null) {
            // 已保存结果使用同版本的应出勤值，未知值不回退当前配置推算。
            response.setDueHours(hours(row.getDueMinutes()));
            response.setWorkHours(hours(row.getAttendanceMinutes()));
            response.setOvertimeHours(hours(row.getOvertimeMinutes()));
        }
        response.setApplications(dayApplications(simpleUser, employee, request.getAttendanceDate(), context));
        log.debug("本人考勤日详情完成，orgId={}，employeeId={}，day={}，nodes={}，applications={}",
                simpleUser.getOrgId(), employee.getEmployeeId(), request.getAttendanceDate(),
                response.getTimeline().size(), response.getApplications().size());
        return BaseResult.ofSuccess(response);
    }

    /**
     * 一次查询指定业务日的逐单申请，复用当前已加载的班次边界，不重复装载配置或统计时长。
     *
     * @param user     登录身份
     * @param employee 已核验的本人员工档案
     * @param day      选中的业务日期
     * @param context  已加载的业务日配置，历史依据缺失时为空
     * @return 每张生效申请一条，原始起止时间及整单展示快照不裁剪
     */
    private List<HrAttMyApplicationGroupRespVo> dayApplications(SimpleUserInfo user, HrAttActiveUserVo employee,
                                                                LocalDate day, HrAttPunchDayContext context) {
        Date from = HrAttBusinessDate.startOfDay(day);
        HrAttShiftRuleSnapshot shift = context == null ? null : context.getShiftSnapshot();
        Date to = HrAttDayCalcService.applyRangeEnd(from, shift == null ? List.of() : shift.getSegments());
        List<HrAttMyApplicationGroupRespVo> applications = myMapper.selectDayApplications(user.getOrgId(),
                employee.getEmployeeId(), user.getUserId(), day, from, to);
        importedDisplayService.restoreTimes(user.getOrgId(), applications.stream()
                        .filter(row -> Integer.valueOf(2).equals(row.getSource())).toList(),
                HrAttMyApplicationGroupRespVo::getApplyId, HrAttMyApplicationGroupRespVo::setStartTime,
                HrAttMyApplicationGroupRespVo::setEndTime);
        return applications;
    }

    /**
     * 只投影本人页面需要的结果状态，不透传管理端身份、版本和分钟统计。
     *
     * @param row 已保存的日结果摘要，可为空
     * @return 本人结果状态，未保存时为空
     */
    private HrAttMyDayResultRespVo dayResult(HrAttRecordDaySummaryRespVo row) {
        return row == null ? null : BeanUtil.copyProperties(row, HrAttMyDayResultRespVo.class);
    }

    /**
     * 登录用户必须唯一关联本组织在职员工，不允许借客户端ID查看他人。
     *
     * @param simpleUser 登录上下文
     * @return 唯一在职员工
     */
    private HrAttActiveUserVo requireEmployee(SimpleUserInfo simpleUser) {
        List<HrAttActiveUserVo> employees = scopeMapper.listEmployees(null, null,
                List.of(simpleUser.getUserId()), simpleUser.getOrgId());
        if (employees.size() != 1 || !JHLongUtil.isNotNullOrZero(employees.get(0).getEmployeeId())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_INFO_NOT_FOUND);
        }
        return employees.get(0);
    }

    /**
     * 历史有日记录时保留冻结日历；今日和未来按日期选版，不推算历史排班。
     *
     * @param simpleUser 登录上下文
     * @param month      自然月
     * @param rows       已保存本人结果
     * @param today      当前业务日期
     * @return 完整自然月日历
     */
    private List<HrAttMyCalendarDayRespVo> calendar(SimpleUserInfo simpleUser, YearMonth month,
                                                    List<HrAttRecordDaySummaryRespVo> rows, LocalDate today) {
        List<LocalDate> dates = month.atDay(1).datesUntil(month.plusMonths(1).atDay(1)).toList();
        Map<LocalDate, HrAttHolidayDate> holidays = holidayMapper.selectEffectiveDates(simpleUser.getOrgId(), dates).stream()
                .collect(Collectors.toMap(row -> HrAttBusinessDate.of(row.getHolidayDate()), Function.identity(), (left, right) -> right));
        List<Date> previewDates = dates.stream().filter(day -> !day.isBefore(today)).map(HrAttBusinessDate::startOfDay).toList();
        Map<Date, HrAttDayRuleVo> plans = dayRuleService.previewUserBatch(simpleUser.getOrgId(), simpleUser.getUserId(), previewDates);
        Map<LocalDate, HrAttRecordDaySummaryRespVo> saved = rows.stream().collect(Collectors.toMap(
                row -> HrAttBusinessDate.of(row.getAttendanceDate()), Function.identity()));
        List<HrAttMyCalendarDayRespVo> result = new ArrayList<>();
        for (LocalDate day : dates) {
            HrAttMyCalendarDayRespVo item = new HrAttMyCalendarDayRespVo();
            item.setAttendanceDate(day);
            HrAttRecordDaySummaryRespVo row = saved.get(day);
            item.setResult(dayResult(row));
            if (day.isBefore(today) && row != null) {
                item.setDateType(row.getDateType());
                item.setCalendarDateKind(row.getCalendarDateKind());
                item.setCalendarHolidayName(row.getCalendarHolidayName());
            } else {
                HrAttHolidayDate holiday = holidays.get(day);
                item.setCalendarDateKind(holiday == null ? null : holiday.getDateKind());
                item.setCalendarHolidayName(holiday == null ? null : holiday.getHolidayName());
                HrAttDayRuleVo plan = plans.get(HrAttBusinessDate.startOfDay(day));
                item.setDateType(plan == null ? null : plan.getDateType());
            }
            result.add(item);
        }
        return result;
    }

    /**
     * 分开返回三类迟到；时长优先使用正式结果及可靠来源，出勤分钟缺失按0计入平均。
     *
     * @param summary 数据库附加统计
     * @param rows    截至统计日已保存结果
     * @param sources 当前来源批次中成功导入的每日统计，原生日不附加查询
     * @param applicationDays 已通过导入申请的可靠单日数量
     */
    private void fillSummary(HrAttMyMonthSummaryRespVo summary, List<HrAttRecordDaySummaryRespVo> rows,
                             Map<Long, JSONObject> sources, List<HrAttImportedDayDurationDto> applicationDays) {
        summary.setDueDays(rows.stream().mapToInt(row -> zero(row.getDueFlag())).sum());
        // 休息天数包含休息日及节假日；加班不改变正常班次的应出勤资格。
        summary.setRestDays((int) rows.stream().filter(row -> Integer.valueOf(0).equals(row.getDueFlag())
                && (Integer.valueOf(2).equals(row.getDateType()) || Integer.valueOf(3).equals(row.getDateType()))).count());
        summary.setLateCount(rows.stream().mapToInt(row -> zero(row.getLateCount())).sum());
        summary.setSevereLateCount(rows.stream().mapToInt(row -> zero(row.getSevereLateCount())).sum());
        summary.setAbsentLateCount(rows.stream().mapToInt(row -> zero(row.getAbsentLateCount())).sum());
        summary.setEarlyLeaveCount(rows.stream().mapToInt(row -> zero(row.getEarlyLeaveCount())).sum());
        summary.setMissingCount(rows.stream().mapToInt(row -> zero(row.getMissingCount())).sum());
        fillDurationSummary(summary, rows, sources, applicationDays);
        List<HrAttRecordDaySummaryRespVo> attended = rows.stream()
                .filter(row -> Integer.valueOf(1).equals(row.getActualAttendanceFlag())).toList();
        summary.setAttendanceDays(attended.size());
        if (!attended.isEmpty()) {
            // 出勤天数仍按实际出勤资格计数，缺失分钟按0参与平均，不清空整月结果。
            long minutes = attended.stream().mapToLong(row -> zero(row.getAttendanceMinutes())).sum();
            summary.setAverageAttendanceHours(BigDecimal.valueOf(minutes)
                    .divide(BigDecimal.valueOf(60L * attended.size()), 2, RoundingMode.HALF_UP));
        }
    }

    /**
     * 每项单独汇总已知时长，来源缺失时保留小计并标记该项不完整。
     */
    private void fillDurationSummary(HrAttMyMonthSummaryRespVo summary, List<HrAttRecordDaySummaryRespVo> rows,
                                     Map<Long, JSONObject> sources, List<HrAttImportedDayDurationDto> applicationDays) {
        long overtimeMinutes = 0;
        long outMinutes = 0;
        int knownOvertimeDays = 0;
        int knownOutDays = 0;
        // SQL 已汇总原生日的半日出差集合，外部日只追加有可靠依据的天数。
        BigDecimal travelDays = summary.getTravelDays();
        boolean hasKnownTravel = false;
        boolean travelIncomplete = false;
        Map<LocalDate, Map<Integer, HrAttImportedDayDurationDto>> applications = applicationDays.stream()
                .collect(Collectors.groupingBy(HrAttImportedDayDurationDto::getBizDate,
                        Collectors.toMap(HrAttImportedDayDurationDto::getApplyType, Function.identity())));
        for (HrAttRecordDaySummaryRespVo row : rows) {
            Map<Integer, HrAttImportedDayDurationDto> facts = applications.getOrDefault(
                    HrAttBusinessDate.of(row.getAttendanceDate()), Map.of());
            JSONObject statistics = sources.get(row.getResultId());
            Integer overtime = durationMinutes(row.getOvertimeMinutes(), statistics, "overtime", facts.get(4));
            Integer out = durationMinutes(row.getOutMinutes(), statistics, "out", facts.get(2));
            if (overtime != null) {
                overtimeMinutes += overtime;
                knownOvertimeDays++;
            }
            if (out != null) {
                outMinutes += out;
                knownOutDays++;
            }
            if (isImportedDay(row.getSource())) {
                BigDecimal importedDays = Integer.valueOf(0).equals(row.getTravelMinutes())
                        ? BigDecimal.ZERO : importedTravelDays(statistics, row.getResultId());
                if (importedDays == null && facts.get(3) != null) {
                    importedDays = facts.get(3).getTravelDays();
                }
                if (importedDays == null) {
                    travelIncomplete = true;
                } else {
                    travelDays = travelDays.add(importedDays);
                    hasKnownTravel = true;
                }
            } else if (HrAttSourceEnum.NATIVE.getCode().equals(row.getSource())) {
                hasKnownTravel = true;
            }
        }
        // 只有审批文件而未导入每日表时，仍可统计其可靠单日数量，不创建人员日结果。
        Set<LocalDate> resultDays = rows.stream().map(row -> HrAttBusinessDate.of(row.getAttendanceDate()))
                .collect(Collectors.toSet());
        boolean applicationOvertimeKnown = false;
        boolean applicationOutKnown = false;
        boolean applicationOvertimeUnknown = false;
        boolean applicationOutUnknown = false;
        for (HrAttImportedDayDurationDto day : applicationDays) {
            if (resultDays.contains(day.getBizDate())) {
                continue;
            }
            if (Integer.valueOf(4).equals(day.getApplyType())) {
                if (day.getMinutes() == null) {
                    applicationOvertimeUnknown = true;
                } else {
                    overtimeMinutes += day.getMinutes();
                    applicationOvertimeKnown = true;
                }
            } else if (Integer.valueOf(2).equals(day.getApplyType())) {
                if (day.getMinutes() == null) {
                    applicationOutUnknown = true;
                } else {
                    outMinutes += day.getMinutes();
                    applicationOutKnown = true;
                }
            } else if (Integer.valueOf(3).equals(day.getApplyType())) {
                if (day.getTravelDays() == null) {
                    travelIncomplete = true;
                } else {
                    travelDays = travelDays.add(day.getTravelDays());
                    hasKnownTravel = true;
                }
            }
        }
        summary.setOvertimeIncomplete(knownOvertimeDays != rows.size() || applicationOvertimeUnknown);
        summary.setOutIncomplete(knownOutDays != rows.size() || applicationOutUnknown);
        summary.setTravelIncomplete(travelIncomplete);
        summary.setOvertimeHours(knownOvertimeDays > 0 || applicationOvertimeKnown
                || rows.isEmpty() && !applicationOvertimeUnknown ? hours(overtimeMinutes) : null);
        summary.setOutHours(knownOutDays > 0 || applicationOutKnown
                || rows.isEmpty() && !applicationOutUnknown ? hours(outMinutes) : null);
        summary.setTravelDays(!travelIncomplete || hasKnownTravel ? travelDays : null);
    }

    /**
     * 正式分钟（包括0）优先，缺失才用当前成功每日来源，最后用已通过导入申请的单日快照。
     */
    private Integer durationMinutes(Integer official, JSONObject statistics, String name,
                                    HrAttImportedDayDurationDto application) {
        if (official != null) {
            return official;
        }
        try {
            JSONObject duration = statistics == null ? null : statistics.getJSONObject(name);
            if (duration != null) {
                Integer minutes = duration.getInteger("minutes");
                if (minutes != null && minutes >= 0) {
                    return minutes;
                }
                BigDecimal value = duration.getBigDecimal("value");
                Integer unit = duration.getInteger("unit");
                if (value != null && value.signum() >= 0 && (Integer.valueOf(1).equals(unit) || Integer.valueOf(2).equals(unit))) {
                    return value.multiply(BigDecimal.valueOf(Integer.valueOf(2).equals(unit) ? 60 : 1))
                            .setScale(0, RoundingMode.HALF_UP).intValueExact();
                }
            }
        } catch (RuntimeException exception) {
            log.warn("外部{}来源分钟不可读，保留单日申请补充能力", name, exception);
        }
        return application == null ? null : application.getMinutes();
    }

    private boolean isImportedDay(Integer source) {
        return HrAttSourceEnum.DING_TALK.getCode().equals(source) || HrAttSourceEnum.TEMPLATE.getCode().equals(source);
    }

    /**
     * 只读来源明确提供的天数。小时或分钟无法按现有配置折算为历史天数。
     */
    private BigDecimal importedTravelDays(JSONObject statistics, Long resultId) {
        try {
            JSONObject travel = statistics == null ? null : statistics.getJSONObject("travel");
            return travel != null && Integer.valueOf(3).equals(travel.getInteger("unit"))
                    ? travel.getBigDecimal("value") : null;
        } catch (RuntimeException exception) {
            log.warn("外部出差天数不可读，resultId={}", resultId, exception);
            return null;
        }
    }

    /**
     * 将累计分钟转换为保留两位小数的小时数。
     *
     * @param minutes 累计分钟
     * @return 小时数
     */
    private BigDecimal hours(long minutes) {
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    /**
     * 将可空分钟转换为小时，保留未知与零值的区别。
     *
     * @param minutes 已保存分钟数，可为空
     * @return 两位小数小时数，分钟未知时为空
     */
    private BigDecimal hours(Integer minutes) {
        return minutes == null ? null : hours(minutes.longValue());
    }

    /**
     * 使用日期适用班次计算计划工休区间，换算小时展示，不以打卡点间隔猜工时。
     *
     * @param response 指定日响应
     * @param context  只读日期上下文
     */
    private void fillPlan(HrAttMyDayRespVo response, HrAttPunchDayContext context) {
        if (context == null || context.getDayRule() == null) {
            return;
        }
        response.setDateType(context.getDayRule().getDateType());
        HrAttShiftRuleSnapshot shift = context.getShiftSnapshot();
        if (shift == null) {
            if (Integer.valueOf(2).equals(response.getDateType()) || Integer.valueOf(3).equals(response.getDateType())) {
                response.setDueHours(hours(0));
                response.setRestHours(hours(0));
            }
            return;
        }
        Date day = HrAttBusinessDate.startOfDay(response.getAttendanceDate());
        int due = HrAttDayTimeRanges.minutes(HrAttDayTimeRanges.work(day, shift.getSegments(), shift.getRests()));
        int gross = HrAttDayTimeRanges.minutes(HrAttDayTimeRanges.work(day, shift.getSegments(), List.of()));
        response.setDueHours(hours(due));
        response.setRestHours(hours(gross - due));
    }

    private int zero(Integer value) {
        return value == null ? 0 : value;
    }
}
