package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONException;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttRecordDetailMapper;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordDayReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordMonthReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttAdjustRecordRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordAdjustmentChangeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordAdjustmentRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordApplicationGroupRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordDayRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordDaySummaryRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordEmployeeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordMonthRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordMonthSummaryRespVo;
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
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 行政考勤月历、实际节点、日申请和日调整记录的独立只读入口。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Slf4j
@Service
public class HrAttRecordDetailService {

    @Resource
    private HrAttRecordDetailMapper detailMapper;
    @Resource
    private HrAttRecordApplicationService applicationService;
    @Resource
    private HrAttRecordService recordService;

    /**
     * 查询自然月至今的已保存结果并补齐日历空白，不重算、不生成未来结果。
     *
     * @param request 员工及自然月
     * @return 月历和月度汇总
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<HrAttRecordMonthRespVo> month(HrAttRecordMonthReqVo request) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("考勤详情月历开始，orgId={}，employeeId={}，month={}",
                simpleUser.getOrgId(), request.getEmployeeId(), request.getMonth());
        // 1. 校验组织内员工及自然月，客户端不传入组织或用户范围。
        HrAttRecordEmployeeRespVo employee = requireEmployee(simpleUser.getOrgId(), request.getEmployeeId());
        YearMonth month = parseMonth(request.getMonth());
        LocalDate todayExclusive = LocalDate.now(HrAttBusinessDate.ZONE).plusDays(1);
        LocalDate monthEndExclusive = month.plusMonths(1).atDay(1);
        // 月历只展示截至今天的结果，指定日详情仍可按业务日期单独读取。
        List<HrAttRecordDaySummaryRespVo> rows = detailMapper.selectSummaries(simpleUser.getOrgId(),
                employee.getEmployeeId(), month.atDay(1),
                monthEndExclusive.isBefore(todayExclusive) ? monthEndExclusive : todayExclusive);
        // 2. 日历只补日期，缺失结果不能补成正常；汇总只使用已保存结果。
        HrAttRecordMonthRespVo response = new HrAttRecordMonthRespVo();
        response.setEmployee(employee);
        response.setMonth(month.toString());
        response.setDays(calendar(month, rows));
        response.setSummary(summarize(rows));
        log.debug("考勤详情月历完成，employeeId={}，savedDays={}", employee.getEmployeeId(), rows.size());
        return BaseResult.ofSuccess(response);
    }

    /**
     * 查看指定业务日实际有效节点，不使用六个固定槽拼接时间线。
     *
     * @param request 员工及业务日期
     * @return 已保存结果（含固定槽）和实际节点时间线
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<HrAttRecordDayRespVo> day(HrAttRecordDayReqVo request) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("考勤日详情开始，orgId={}，employeeId={}，day={}",
                simpleUser.getOrgId(), request.getEmployeeId(), request.getAttendanceDate());
        // 1. 独立校验员工组织边界，不依赖前端曾经访问列表。
        requireEmployee(simpleUser.getOrgId(), request.getEmployeeId());
        HrAttRecordDayRespVo response = new HrAttRecordDayRespVo();
        HrAttRecordDaySummaryRespVo row = detailMapper.selectDaySummary(simpleUser.getOrgId(), request.getEmployeeId(),
                request.getAttendanceDate());
        recordService.fillDaySlotResultTexts(row, simpleUser.getOrgId());
        response.setResult(row);
        // 2. 查询已保存有效节点及证据事实，不调用loadResultInput或current适配守卫。
        response.setTimeline(detailMapper.selectNodes(simpleUser.getOrgId(), request.getEmployeeId(), request.getAttendanceDate()));
        log.debug("考勤日详情完成，employeeId={}，nodeCount={}", request.getEmployeeId(), response.getTimeline().size());
        return BaseResult.ofSuccess(response);
    }

    /**
     * 查询指定业务日申请，请假按类型ID分组，独立于节点详情加载。
     *
     * @param request 员工及业务日期
     * @return 该日生效申请分组
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<List<HrAttRecordApplicationGroupRespVo>> applications(HrAttRecordDayReqVo request) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("考勤日申请开始，orgId={}，employeeId={}，day={}",
                simpleUser.getOrgId(), request.getEmployeeId(), request.getAttendanceDate());
        // 1. 使用组织内员工和该日身份，不能将当前操作人当成申请主体。
        HrAttRecordEmployeeRespVo employee = requireEmployee(simpleUser.getOrgId(), request.getEmployeeId());
        HrAttRecordDaySummaryRespVo row = findDay(simpleUser.getOrgId(), request);
        // 2. 批量读取申请和覆盖，循环仅做时长、分组及节点关联。
        List<HrAttRecordApplicationGroupRespVo> groups = applicationService.list(simpleUser.getOrgId(), employee, request, row);
        log.debug("考勤日申请完成，employeeId={}，groupCount={}", employee.getEmployeeId(), groups.size());
        return BaseResult.ofSuccess(groups);
    }

    /**
     * 查询被调整业务日的审计列表，不按操作时间筛选、不分页。
     *
     * @param request 员工及被调整业务日期
     * @return 调整记录列表，隐藏原始JSON
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<List<HrAttRecordAdjustmentRespVo>> adjustments(HrAttRecordDayReqVo request) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("考勤日调整记录开始，orgId={}，employeeId={}，day={}",
                simpleUser.getOrgId(), request.getEmployeeId(), request.getAttendanceDate());
        // 1. 员工组织校验与审计查询都限定当前组织。
        requireEmployee(simpleUser.getOrgId(), request.getEmployeeId());
        List<HrAttAdjustRecordRespVo> rows = detailMapper.selectAdjustments(simpleUser.getOrgId(),
                request.getEmployeeId(), request.getAttendanceDate());
        // 2. 只返回结果差异，不将原始前后快照交给客户端。
        List<HrAttRecordAdjustmentRespVo> response = rows.stream().map(this::adjustment).toList();
        log.debug("考勤日调整记录完成，employeeId={}，count={}", request.getEmployeeId(), response.size());
        return BaseResult.ofSuccess(response);
    }

    private HrAttRecordEmployeeRespVo requireEmployee(Long orgId, Long employeeId) {
        HrAttRecordEmployeeRespVo employee = detailMapper.selectEmployee(orgId, employeeId);
        if (employee == null) {
            employee = detailMapper.selectHistoricalEmployee(orgId, employeeId);
        }
        if (employee == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        return employee;
    }

    private HrAttRecordDaySummaryRespVo findDay(Long orgId, HrAttRecordDayReqVo request) {
        List<HrAttRecordDaySummaryRespVo> rows = detailMapper.selectSummaries(orgId, request.getEmployeeId(),
                request.getAttendanceDate(), request.getAttendanceDate().plusDays(1));
        return rows.isEmpty() ? null : rows.get(0);
    }

    private YearMonth parseMonth(String month) {
        try {
            YearMonth parsed = YearMonth.parse(month);
            if (parsed.getYear() < 1000 || parsed.getYear() > 9998) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            return parsed;
        } catch (DateTimeException exception) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    private List<HrAttRecordDaySummaryRespVo> calendar(YearMonth month, List<HrAttRecordDaySummaryRespVo> rows) {
        Map<LocalDate, HrAttRecordDaySummaryRespVo> indexed = rows.stream().collect(Collectors.toMap(
                row -> HrAttBusinessDate.of(row.getAttendanceDate()), Function.identity()));
        List<HrAttRecordDaySummaryRespVo> result = new ArrayList<>();
        for (LocalDate date = month.atDay(1); date.isBefore(month.plusMonths(1).atDay(1)); date = date.plusDays(1)) {
            HrAttRecordDaySummaryRespVo row = indexed.get(date);
            if (row == null) {
                row = new HrAttRecordDaySummaryRespVo();
                row.setAttendanceDate(HrAttBusinessDate.startOfDay(date));
            }
            result.add(row);
        }
        return result;
    }

    private HrAttRecordMonthSummaryRespVo summarize(List<HrAttRecordDaySummaryRespVo> rows) {
        rows = rows.stream().filter(row -> row.getResultId() != null
                && !HrAttBusinessDate.of(row.getAttendanceDate()).isAfter(HrAttBusinessDate.of(new Date()))).toList();
        HrAttRecordMonthSummaryRespVo summary = new HrAttRecordMonthSummaryRespVo();
        summary.setDueDays(rows.stream().mapToInt(row -> zero(row.getDueFlag())).sum());
        summary.setLateCount(rows.stream().mapToInt(row -> zero(row.getLateCount())
                + zero(row.getSevereLateCount()) + zero(row.getAbsentLateCount())).sum());
        summary.setEarlyLeaveCount(rows.stream().mapToInt(row -> zero(row.getEarlyLeaveCount())).sum());
        summary.setMissingCount(rows.stream().mapToInt(row -> zero(row.getMissingCount())).sum());
        List<HrAttRecordDaySummaryRespVo> attended = rows.stream()
                .filter(row -> Integer.valueOf(1).equals(row.getActualAttendanceFlag())).toList();
        summary.setAttendanceDays(attended.size());
        if (!attended.isEmpty() && attended.stream().noneMatch(row -> row.getAttendanceMinutes() == null)) {
            long minutes = attended.stream().mapToLong(HrAttRecordDaySummaryRespVo::getAttendanceMinutes).sum();
            summary.setAverageAttendanceHours(BigDecimal.valueOf(minutes)
                    .divide(BigDecimal.valueOf(60L * attended.size()), 2, RoundingMode.HALF_UP));
        }
        return summary;
    }

    private HrAttRecordAdjustmentRespVo adjustment(HrAttAdjustRecordRespVo row) {
        HrAttRecordAdjustmentRespVo response = BeanUtil.copyProperties(row, HrAttRecordAdjustmentRespVo.class);
        response.setChanges(new ArrayList<>());
        try {
            JSONObject before = row.getBeforeJson() == null ? new JSONObject() : JSON.parseObject(row.getBeforeJson());
            JSONObject after = row.getAfterJson() == null ? new JSONObject() : JSON.parseObject(row.getAfterJson());
            if (before == null || after == null) {
                return response;
            }
            for (String prefix : HrAttDaySlotProjector.SLOT_PREFIXES) {
                Integer oldResult = before.getInteger(prefix + "Result");
                Integer newResult = after.getInteger(prefix + "Result");
                Date beforeTime = before.getDate(prefix + "ActualTime");
                Date afterTime = after.getDate(prefix + "ActualTime");
                if (Objects.equals(oldResult, newResult)
                        && Objects.equals(before.getInteger(prefix + "AdminAdjusted"), after.getInteger(prefix + "AdminAdjusted"))
                        && Objects.equals(beforeTime, afterTime)) {
                    continue;
                }
                HrAttRecordAdjustmentChangeRespVo change = new HrAttRecordAdjustmentChangeRespVo();
                change.setSegmentNo(Integer.parseInt(prefix.substring(prefix.length() - 1)));
                change.setNodeDirection(prefix.startsWith("on") ? 1 : 2);
                change.setBeforeResult(oldResult);
                change.setAfterResult(newResult);
                change.setBeforeActualTime(beforeTime);
                change.setAfterActualTime(afterTime);
                response.getChanges().add(change);
            }
        } catch (JSONException | NumberFormatException exception) {
            // 历史审计损坏只降级该条差异，保留操作人、原因和时间，不暴露原始JSON。
            log.warn("考勤历史调整快照无法解析，adjustId={}", row.getId(), exception);
        }
        return response;
    }

    private int zero(Integer value) {
        return value == null ? 0 : value;
    }
}
