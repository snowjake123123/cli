package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttShiftRestMapper;
import com.huake.erp.hr.dao.attendance.HrAttShiftSegmentMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttLeave;
import com.huake.erp.hr.entity.attendance.HrAttLeaveCover;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import com.huake.erp.hr.entity.attendance.HrAttOut;
import com.huake.erp.hr.entity.attendance.HrAttShiftRest;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.enums.attendance.HrAttLeaveDurationUnitEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.util.attendance.HrAttLeaveDurationUtil;
import com.huake.erp.hr.vo.dto.attendance.HrAttDayRuleVo;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveDurationReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveShiftTimeReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttApplyLeaveTypeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttLeaveBalanceRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttLeaveDurationRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttLeaveShiftTimeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 请假申请查询、班次时长计算和余额校验服务。
 *
 * <p>页面试算和正式提交复用同一套班次口径；草稿保存允许字段不完整，不提前执行提交校验。</p>
 *
 * @author xiaokang
 * @since 2026-09-22
 */
@Slf4j
@Service
public class HrAttApplyLeaveService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final int DEFAULT_OUT_UNIT_MINUTES = 60;
    private static final LocalTime DEFAULT_END_TIME = LocalTime.of(23, 59, 59);
    /**
     * 外出时长精度：0.5 小时（30 分钟）的整数倍
     */
    private static final int OUT_DURATION_STEP_MINUTES = 30;

    @Resource
    private HrAttLeaveBalanceService leaveBalanceService;
    @Resource
    private HrAttLeaveEligibilityService leaveEligibilityService;
    @Resource
    private HrAttLeaveRuleSnapshotService ruleSnapshotService;
    @Resource
    private HrAttLeaveRuleValidationService ruleValidationService;
    @Resource
    private HrAttDayConfigService dayConfigService;
    @Resource
    private HrAttDayRuleService hrAttDayRuleService;
    @Resource
    private HrAttShiftSegmentMapper shiftSegmentMapper;
    @Resource
    private HrAttShiftRestMapper shiftRestMapper;

    /**
     * 查询指定员工指定假期类型余额。
     *
     * @return 年假、调休余额列表
     */
    public HrAttLeaveBalanceRespVo balance(Long leaveTypeId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttLeaveType leaveType = leaveEligibilityService.requireApplicableType(
                simpleUser.getOrgId(), simpleUser.getUserId(), leaveTypeId);
        // 不限额假期没有余额语义，不访问余额批次表。
        int remainMinutes = Objects.equals(leaveType.getLimitFlag(), 1)
                ? leaveBalanceService.availableMinutes(simpleUser.getOrgId(), simpleUser.getUserId(), leaveTypeId)
                : 0;
        return toBalanceResp(leaveType, remainMinutes);
    }

    /**
     * 查询当前登录员工适用的启用假期类型。
     *
     * @return 假期类型列表
     */
    public BaseResult<List<HrAttApplyLeaveTypeRespVo>> types() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<HrAttApplyLeaveTypeRespVo> result = new ArrayList<>();
        for (HrAttLeaveType leaveType : leaveEligibilityService.listApplicableLeaveTypes(
                simpleUser.getOrgId(), simpleUser.getUserId(), List.of())) {
            HrAttApplyLeaveTypeRespVo resp = new HrAttApplyLeaveTypeRespVo();
            resp.setLeaveTypeId(leaveType.getId());
            resp.setLeaveName(leaveType.getLeaveName());
            resp.setTemplateType(leaveType.getTemplateType());
            resp.setDurationUnit(leaveType.getDurationUnit());
            resp.setUnitMinutes(unitMinutes(leaveType));
            resp.setLimitFlag(leaveType.getLimitFlag());
            resp.setVersionNo(leaveType.getVersionNo());
            resp.setMinDuration(leaveType.getMinDuration());
            resp.setMaxDuration(leaveType.getMaxDuration());
            resp.setProofRequired(leaveType.getProofRequired());
            resp.setCountDateType(leaveType.getCountDateType());
            resp.setMinDurationMode(leaveType.getMinDurationMode());
            resp.setMaxDurationMode(leaveType.getMaxDurationMode());
            resp.setCumulativeLimitFlag(leaveType.getCumulativeLimitFlag());
            resp.setCumulativePeriod(leaveType.getCumulativePeriod());
            resp.setCumulativeDays(leaveType.getCumulativeDays());
            resp.setSubmitLimitType(leaveType.getSubmitLimitType());
            resp.setSubmitLimitDays(leaveType.getSubmitLimitDays());
            resp.setQualification(leaveType.getQualification());
            resp.setScopeType(leaveType.getScopeType());
            resp.setHandoverRequired(1);
            result.add(resp);
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 按目标日期考勤规则或无组时的组织日历计算当前登录员工请假时长。
     *
     * @param reqVo 假期类型、规则版本和对应单位的日期或时间区间
     * @return 班次覆盖分钟数及按假期单位折算的时长
     */
    public BaseResult<HrAttLeaveDurationRespVo> calculate(HrAttLeaveDurationReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (!JHLongUtil.isNotNullOrZero(reqVo.getLeaveTypeId()) || reqVo.getVersionNo() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_PARAM_REQUIRED);
        }
        HrAttApply apply = new HrAttApply();
        apply.setOrgId(simpleUser.getOrgId());
        apply.setTenantId(simpleUser.getTenantId());
        apply.setUserId(simpleUser.getUserId());
        HrAttLeave leave = new HrAttLeave();
        leave.setLeaveTypeId(reqVo.getLeaveTypeId());
        leave.setRuleVersionNo(reqVo.getVersionNo());
        HrAttLeaveRuleContext context = ruleSnapshotService.loadForSubmit(apply, leave);
        if (!Boolean.TRUE.equals(context.getApplicable())) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_NOT_APPLICABLE);
        }
        Set<Integer> allowedDateTypes = context.getAllowedDateTypes();
        Integer durationUnit = context.getLeaveType().getDurationUnit();
        Date[] range = resolveDurationRange(reqVo, durationUnit, allowedDateTypes);
        apply.setStartTime(range[0]);
        apply.setEndTime(range[1]);
        var dayContext = resolveContext(simpleUser, range[0]);
        HrAttScopeOwnerVo owner = dayContext.getOwner();
        List<HrAttLeaveCover> coverage = calculateLeaveCoverage(owner, simpleUser.getOrgId(), range[0],
                range[1], null, simpleUser.getTenantId(), allowedDateTypes,
                context.getLeaveType(), context.getUnitMinutes());
        int minutes = coverage.stream().mapToInt(HrAttLeaveCover::getMinutes).sum();
        BigDecimal durationDays = calculateDurationDays(coverage, durationUnit);
        int settlementMinutes = HrAttLeaveDurationUtil.settlementMinutes(minutes, durationUnit,
                context.getLeaveType().getMinDurationMode(), context.getLeaveType().getMinDuration());
        BigDecimal durationValue = durationValue(settlementMinutes, durationUnit, durationDays);
        HrAttLeaveDurationRespVo resp = new HrAttLeaveDurationRespVo();
        resp.setGroupVersionId(dayContext.getGroupVersionId());
        resp.setDurationMinutes(minutes);
        resp.setSettlementMinutes(settlementMinutes);
        resp.setDurationUnit(durationUnit);
        resp.setDurationDisplayUnit(Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HALF_DAY.getCode())
                ? HrAttLeaveDurationUnitEnum.DAY.getCode() : durationUnit);
        resp.setDurationValue(durationValue);
        resp.setDurationText(HrAttLeaveDurationUtil.formatValue(durationValue, durationUnit));
        resp.setDurationDays(durationDays);
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 按当前假期规则将保存请求的单位化时间转换为公共申请表使用的完整时间区间。
     *
     * <p>保存和直接提交都必须先经过此转换，避免草稿保存只落日期/半日字段而提交阶段读取到旧的
     * {@code startTime/endTime}。草稿的单位化字段未填写完整时允许保存，但会清空已派生的时间区间；
     * 直接提交时则按完整入参要求失败。</p>
     *
     * @param reqVo 请假保存参数
     */
    public void normalizeSaveRange(HrAttLeaveSaveReqVo reqVo) {
        if (reqVo == null || !hasUnitizedInput(reqVo)) {
            return;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttApply apply = new HrAttApply();
        apply.setOrgId(simpleUser.getOrgId());
        apply.setTenantId(simpleUser.getTenantId());
        apply.setUserId(simpleUser.getUserId());
        HrAttLeave leave = new HrAttLeave();
        leave.setLeaveTypeId(reqVo.getLeaveTypeId());
        leave.setRuleVersionNo(reqVo.getVersionNo());
        HrAttLeaveRuleContext context = ruleSnapshotService.loadForDraft(apply, leave);
        if (context == null || context.getLeaveType() == null) {
            if (Boolean.TRUE.equals(reqVo.getSubmitFlag())) {
                throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_NOT_APPLICABLE);
            }
            // 草稿允许假期类型尚未选择或已失效，不能因无法解析单位而阻断其他字段保存。
            reqVo.setStartTime(null);
            reqVo.setEndTime(null);
            return;
        }
        Integer durationUnit = context.getLeaveType().getDurationUnit();
        reqVo.setDurationUnit(durationUnit);
        HrAttLeaveDurationReqVo durationReq = new HrAttLeaveDurationReqVo();
        durationReq.setLeaveTypeId(reqVo.getLeaveTypeId());
        durationReq.setVersionNo(reqVo.getVersionNo());
        durationReq.setStartTime(reqVo.getStartTime());
        durationReq.setEndTime(reqVo.getEndTime());
        durationReq.setStartDate(reqVo.getStartDate());
        durationReq.setEndDate(reqVo.getEndDate());
        durationReq.setStartTimeType(reqVo.getStartTimeType());
        durationReq.setEndTimeType(reqVo.getEndTimeType());
        if (!isCompleteUnitizedInput(durationReq, durationUnit)) {
            if (Boolean.TRUE.equals(reqVo.getSubmitFlag())) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
            }
            // 部分编辑不能继续沿用上一次已派生的完整区间，避免提交时误用旧时间。
            reqVo.setStartTime(null);
            reqVo.setEndTime(null);
            return;
        }
        Date[] range = resolveDurationRange(durationReq, durationUnit, context.getAllowedDateTypes());
        reqVo.setStartTime(range[0]);
        reqVo.setEndTime(range[1]);
    }

    /**
     * 尽力计算请假草稿展示时长，不执行资格、限额或余额校验。
     *
     * @param apply 公共申请草稿
     * @param leave 请假明细
     */
    public void prepareDraftDurationText(HrAttApply apply, HrAttLeave leave) {
        leave.setDurationText(null);
        if (apply.getStartTime() == null || apply.getEndTime() == null || !apply.getEndTime().after(apply.getStartTime())
                || leave.getLeaveTypeId() == null || leave.getRuleVersionNo() == null) {
            return;
        }
        try {
            HrAttLeaveRuleContext context = ruleSnapshotService.loadForDraft(apply, leave);
            if (context == null || context.getLeaveType() == null) {
                return;
            }
            HrAttScopeOwnerVo owner = resolveContext(SecurityUtil.getSimpleUser(), apply.getStartTime()).getOwner();
            List<HrAttLeaveCover> coverage = calculateLeaveCoverage(owner, apply.getOrgId(), apply.getStartTime(),
                    apply.getEndTime(), apply.getId(), apply.getTenantId(), context.getAllowedDateTypes(),
                    context.getLeaveType(), context.getUnitMinutes());
            int minutes = coverage.stream().mapToInt(HrAttLeaveCover::getMinutes).sum();
            if (minutes <= 0) {
                return;
            }
            BigDecimal days = calculateDurationDays(coverage, context.getLeaveType().getDurationUnit());
            int settlementMinutes = HrAttLeaveDurationUtil.settlementMinutes(minutes, context.getLeaveType().getDurationUnit(),
                    context.getLeaveType().getMinDurationMode(), context.getLeaveType().getMinDuration());
            BigDecimal value = durationValue(settlementMinutes, context.getLeaveType().getDurationUnit(), days);
            leave.setDurationText(HrAttLeaveDurationUtil.formatValue(value,
                    context.getLeaveType().getDurationUnit()));
        } catch (ServiceException ex) {
            // 草稿摘要是可选展示快照；当前规则或班次不可用时留空，提交阶段再执行权威校验。
            log.debug("请假草稿时长暂不可计算，applyId={}", apply.getId(), ex);
        }
    }

    /**
     * 尽力计算外出草稿展示时长，不将班次、规则或有效性校验变成草稿保存前置条件。
     *
     * @param apply 公共申请草稿
     * @param out   外出明细
     */
    public void prepareOutDraftDurationText(HrAttApply apply, HrAttOut out) {
        out.setDurationText(null);
        if (apply.getStartTime() == null || apply.getEndTime() == null
                || !apply.getEndTime().after(apply.getStartTime())) {
            return;
        }
        HrAttApply calculationApply = new HrAttApply();
        BeanUtils.copyProperties(apply, calculationApply);
        HrAttOut calculationOut = new HrAttOut();
        BeanUtils.copyProperties(out, calculationOut);
        try {
            prepareForOut(calculationApply, calculationOut);
            out.setDurationText(calculationOut.getDurationText());
        } catch (ServiceException ex) {
            log.debug("外出草稿时长暂不可计算，applyId={}", apply.getId(), ex);
        }
    }

    /**
     * 保存前归一半天制开始、结束时段：请求原值优先校验，未传时按折算时间推导，非半天制清空。
     *
     * <p>必须在 {@link #normalizeSaveRange(HrAttLeaveSaveReqVo)} 之后调用：单位化入参路径下时段
     * 随请求传入直接采用原值；仅折算时间路径（当前前端约定上午=当天00:00、下午=当天12:00）才需要
     * 按小时推导。时段仅在对应时间区间存在时才有意义，草稿时间被清空时同步置空，不阻断草稿保存。</p>
     *
     * @param reqVo 请假保存参数
     */
    public void resolveHalfDayTypes(HrAttLeaveSaveReqVo reqVo) {
        if (reqVo == null) {
            return;
        }
        // 与 normalizeSaveRange 同款装载口径获取权威时长单位，不采信前端上报的单位值
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttApply apply = new HrAttApply();
        apply.setOrgId(simpleUser.getOrgId());
        apply.setTenantId(simpleUser.getTenantId());
        apply.setUserId(simpleUser.getUserId());
        HrAttLeave leave = new HrAttLeave();
        leave.setLeaveTypeId(reqVo.getLeaveTypeId());
        leave.setRuleVersionNo(reqVo.getVersionNo());
        HrAttLeaveRuleContext context = ruleSnapshotService.loadForDraft(apply, leave);
        if (context == null || context.getLeaveType() == null) {
            // 草稿允许假期类型尚未选择或已失效，时段随时间区间一同置空，不阻断其他字段保存
            reqVo.setStartTimeType(null);
            reqVo.setEndTimeType(null);
            return;
        }
        Integer durationUnit = context.getLeaveType().getDurationUnit();
        reqVo.setDurationUnit(durationUnit);
        if (!Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HALF_DAY.getCode())) {
            // 仅半天制保留上、下午时段，天制/小时制一律置空
            reqVo.setStartTimeType(null);
            reqVo.setEndTimeType(null);
            return;
        }
        // 时段仅在对应折算时间存在时才有意义；开始、结束两侧独立归一，互不影响
        reqVo.setStartTimeType(normalizeHalfType(reqVo.getStartTimeType(), reqVo.getStartTime()));
        reqVo.setEndTimeType(normalizeHalfType(reqVo.getEndTimeType(), reqVo.getEndTime()));
    }

    /**
     * 归一单侧半天制时段：请求传值校验合法后原值返回，未传时按折算时间推导。
     *
     * @param halfType 请求传入的时段（1上午 2下午），可为空
     * @param bizTime  对应侧折算后的业务时间，可为空
     * @return 1上午 2下午；无法确定时为空
     */
    private Integer normalizeHalfType(Integer halfType, Date bizTime) {
        // 时间区间为空（草稿单位化字段不完整被清空）时时段同步置空，与宽容保存口径一致
        if (bizTime == null) {
            return null;
        }
        // 时段标识仅允许 1上午 2下午，与 shiftTime 对非法时段的处理同口径
        if (halfType != null) {
            if (!Integer.valueOf(1).equals(halfType) && !Integer.valueOf(2).equals(halfType)) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
            }
            return halfType;
        }
        // 未传时按前端现有折算约定推导：上午=当天00:00、下午=当天12:00，其余时刻保守置空不臆造
        int hour = DateUtil.hour(bizTime, true);
        if (hour == 0) {
            return 1;
        }
        if (hour == 12) {
            return 2;
        }
        return null;
    }

    /**
     * 判断保存请求是否包含日期或半日单位字段。
     */
    private boolean hasUnitizedInput(HrAttLeaveSaveReqVo reqVo) {
        return reqVo.getStartDate() != null || reqVo.getEndDate() != null
                || reqVo.getStartTimeType() != null || reqVo.getEndTimeType() != null;
    }

    /**
     * 按规则单位判断日期、半日字段是否已填写完整。
     */
    private boolean isCompleteUnitizedInput(HrAttLeaveDurationReqVo reqVo, Integer durationUnit) {
        if (Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.DAY.getCode())) {
            return reqVo.getStartDate() != null && reqVo.getEndDate() != null
                    && !hasPeriodInput(reqVo) && !hasDateTimeInput(reqVo);
        }
        if (Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HALF_DAY.getCode())) {
            return reqVo.getStartDate() != null && reqVo.getEndDate() != null
                    && reqVo.getStartTimeType() != null && reqVo.getEndTimeType() != null
                    && !hasDateTimeInput(reqVo);
        }
        return false;
    }

    /**
     * 按假期配置单位解析试算区间；日期与半日输入统一转换为左闭右开时间区间。
     *
     * @param reqVo            试算请求
     * @param durationUnit     假期单位
     * @param allowedDateTypes 假期规则允许计入的日期类型
     * @return 开始、结束时刻
     */
    private Date[] resolveDurationRange(HrAttLeaveDurationReqVo reqVo, Integer durationUnit,
                                        Set<Integer> allowedDateTypes) {
        if (Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.DAY.getCode())) {
            if (reqVo.getStartDate() == null || reqVo.getEndDate() == null
                    || hasPeriodInput(reqVo) || hasDateTimeInput(reqVo)) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
            }
            LocalDate startDate = toLocalDate(reqVo.getStartDate());
            LocalDate endDate = toLocalDate(reqVo.getEndDate());
            if (endDate.isBefore(startDate)) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
            }
            return new Date[]{toDate(startDate.atStartOfDay()), toDate(LocalDateTime.of(endDate, DEFAULT_END_TIME))};
        }
        if (Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HALF_DAY.getCode())) {
            if (reqVo.getStartDate() == null || reqVo.getEndDate() == null
                    || !hasPeriodInput(reqVo) || hasDateTimeInput(reqVo)) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
            }
            HrAttLeaveShiftTimeReqVo shiftTimeReq = new HrAttLeaveShiftTimeReqVo();
            shiftTimeReq.setStartDate(reqVo.getStartDate());
            shiftTimeReq.setStartTimeType(reqVo.getStartTimeType());
            shiftTimeReq.setEndDate(reqVo.getEndDate());
            shiftTimeReq.setEndTimeType(reqVo.getEndTimeType());
            HrAttLeaveShiftTimeRespVo shiftTime = resolveShiftTime(shiftTimeReq, allowedDateTypes);
            validateRange(shiftTime.getStartTime(), shiftTime.getEndTime());
            return new Date[]{shiftTime.getStartTime(), shiftTime.getEndTime()};
        }
        if (Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HOUR.getCode())) {
            if (hasDateInput(reqVo) || hasPeriodInput(reqVo)) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
            }
            validateRange(reqVo.getStartTime(), reqVo.getEndTime());
            return new Date[]{reqVo.getStartTime(), reqVo.getEndTime()};
        }
        throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
    }

    /**
     * 判断请求是否传入任一日期字段。
     */
    private boolean hasDateInput(HrAttLeaveDurationReqVo reqVo) {
        return reqVo.getStartDate() != null || reqVo.getEndDate() != null;
    }

    /**
     * 判断请求是否传入任一半日时段字段。
     */
    private boolean hasPeriodInput(HrAttLeaveDurationReqVo reqVo) {
        return reqVo.getStartTimeType() != null || reqVo.getEndTimeType() != null;
    }

    /**
     * 判断请求是否传入任一精确日期时间字段。
     */
    private boolean hasDateTimeInput(HrAttLeaveDurationReqVo reqVo) {
        return reqVo.getStartTime() != null || reqVo.getEndTime() != null;
    }

    /**
     * 查询开始、结束日期上、下午对应班次的起止完整时刻，剔除休息时间。
     *
     * <p>上午侧取班次最早上班时刻，下午侧取最晚下班时刻（下班跨日时结束时刻顺延一天）；
     * 上、下午分界由班次不计工时的休息段（或多段班次段间空隙）中最接近工作跨度中点的一段确定，
     * 上午区间终点取休息开始、下午区间起点取休息结束，返回时刻均落在实际工作时间内。
     * 此接口未指定假期规则，已归组的无班次日期只返回日期类型。</p>
     *
     * @param reqVo 开始、结束日期与上、下午标识
     * @return 班次起止时刻与两侧日期类型
     */
    public BaseResult<HrAttLeaveShiftTimeRespVo> shiftTime(HrAttLeaveShiftTimeReqVo reqVo) {
        return BaseResult.ofSuccess(resolveShiftTime(reqVo, Set.of()));
    }

    private HrAttLeaveShiftTimeRespVo resolveShiftTime(HrAttLeaveShiftTimeReqVo reqVo, Set<Integer> allowedDateTypes) {
        // 时段标识仅允许 1上午 2下午，其余按申请时间非法处理
        boolean startTypeValid = Integer.valueOf(1).equals(reqVo.getStartTimeType())
                || Integer.valueOf(2).equals(reqVo.getStartTimeType());
        boolean endTypeValid = Integer.valueOf(1).equals(reqVo.getEndTimeType())
                || Integer.valueOf(2).equals(reqVo.getEndTimeType());
        if (!startTypeValid || !endTypeValid || reqVo.getEndDate().before(reqVo.getStartDate())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 两个业务日一次装载组日历，键与批量覆盖计算同为业务日零点
        Date startDay = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(reqVo.getStartDate()));
        Date endDay = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(reqVo.getEndDate()));
        Map<Date, HrAttDayRuleVo> dayRules = hrAttDayRuleService.resolveApplicationUserBatch(simpleUser.getOrgId(), simpleUser.getUserId(),
                List.of(startDay, endDay));
        HrAttDayRuleVo startRule = dayRules.get(startDay);
        HrAttDayRuleVo endRule = dayRules.get(endDay);
        if (startRule == null || endRule == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
        }
        HrAttLeaveShiftTimeRespVo resp = new HrAttLeaveShiftTimeRespVo();
        resp.setStartDateType(startRule.getDateType());
        resp.setEndDateType(endRule.getDateType());
        resp.setStartShiftName(startRule.getShift() == null ? null : startRule.getShift().getShiftName());
        resp.setEndShiftName(endRule.getShift() == null ? null : endRule.getShift().getShiftName());
        // 两侧班次去重后批量装载时段，休息日、节假日不查时段
        Set<Long> shiftIds = new LinkedHashSet<>();
        if (startRule.getShift() != null) {
            shiftIds.add(startRule.getShift().getShiftVersionId());
        }
        if (endRule.getShift() != null) {
            shiftIds.add(endRule.getShift().getShiftVersionId());
        }
        Map<Long, List<HrAttShiftSegment>> segmentMap = new HashMap<>();
        Map<Long, List<HrAttShiftRest>> restMap = new HashMap<>();
        if (!shiftIds.isEmpty()) {
            for (HrAttShiftSegment segment : shiftSegmentMapper.listByVersionIds(new ArrayList<>(shiftIds),
                    simpleUser.getOrgId())) {
                segmentMap.computeIfAbsent(segment.getShiftVersionId(), key -> new ArrayList<>()).add(segment);
            }
            for (HrAttShiftRest rest : shiftRestMapper.listByVersionIds(new ArrayList<>(shiftIds),
                    simpleUser.getOrgId())) {
                restMap.computeIfAbsent(rest.getShiftVersionId(), key -> new ArrayList<>()).add(rest);
            }
        }
        // 上午侧返回[班次起点, 午休分界)的起点，下午侧返回(午休分界, 班次终点]的终点，两侧均剔除休息时间
        LocalDateTime[] startRange = resolveHalfDayEndpoint(reqVo.getStartDate(), reqVo.getStartTimeType(),
                startRule, allowedDateTypes, segmentMap, restMap);
        resp.setStartTime(startRange == null ? null : toDate(startRange[0]));
        LocalDateTime[] endRange = resolveHalfDayEndpoint(reqVo.getEndDate(), reqVo.getEndTimeType(),
                endRule, allowedDateTypes, segmentMap, restMap);
        resp.setEndTime(endRange == null ? null : toDate(endRange[1]));
        return resp;
    }

    /**
     * 未归组或假期规则允许的无班次休息日、节假日，按自然日解析半天边界。
     */
    private LocalDateTime[] resolveHalfDayEndpoint(Date businessDate, Integer timeType,
                                                   HrAttDayRuleVo rule, Set<Integer> allowedDateTypes,
                                                   Map<Long, List<HrAttShiftSegment>> segmentMap,
                                                   Map<Long, List<HrAttShiftRest>> restMap) {
        if (Boolean.FALSE.equals(rule.getGroupAssigned())
                || (isUnscheduledRestDay(rule) && allowedDateTypes != null && allowedDateTypes.contains(rule.getDateType()))) {
            return resolveNaturalHalfDayRange(businessDate, timeType);
        }
        Long shiftId = rule.getShift() == null ? null : rule.getShift().getShiftVersionId();
        return shiftId == null ? null
                : resolveHalfDayRange(businessDate, timeType, segmentMap.get(shiftId), restMap.get(shiftId));
    }

    private boolean isUnscheduledRestDay(HrAttDayRuleVo rule) {
        return rule.getShift() == null
                && (Integer.valueOf(2).equals(rule.getDateType()) || Integer.valueOf(3).equals(rule.getDateType()));
    }

    /**
     * 按自然日中点提供半天申请区间。
     *
     * @param businessDate 业务日期
     * @param timeType     时段标识：1上午 2下午
     * @return 上午或下午的时间范围，下午沿用自然日结束时刻 23:59:59
     */
    private LocalDateTime[] resolveNaturalHalfDayRange(Date businessDate, Integer timeType) {
        LocalDate day = toLocalDate(businessDate);
        if (Integer.valueOf(1).equals(timeType)) {
            return new LocalDateTime[]{day.atStartOfDay(), day.atTime(12, 0)};
        }
        return new LocalDateTime[]{day.atTime(12, 0), day.atTime(DEFAULT_END_TIME)};
    }

    /**
     * 解析业务日上、下午半个工作日的起止区间，剔除休息时间。
     *
     * <p>以班次最早上班时刻为跨度起点、最晚下班时刻（含跨日顺延）为跨度终点；上、下午分界取
     * 跨度内不计工时的休息段或多段班次段间空隙中最接近跨度中点的一段，上午区间为
     * [跨度起点, 分界)，下午区间为(分界, 跨度终点]；无休息空隙时以跨度中点分界。</p>
     *
     * @param businessDate 业务日期
     * @param timeType     时段标识：1上午 2下午
     * @param segments     班次时段列表，可为空
     * @param rests        班次休息段列表，可为空
     * @return 半个工作日起止区间，无可用时段返回 null
     */
    private LocalDateTime[] resolveHalfDayRange(Date businessDate, Integer timeType,
                                                List<HrAttShiftSegment> segments,
                                                List<HrAttShiftRest> rests) {
        if (segments == null || segments.isEmpty()) {
            return null;
        }
        LocalDate date = toLocalDate(businessDate);
        List<LocalDateTime[]> segRanges = new ArrayList<>();
        LocalDateTime spanStart = null;
        LocalDateTime spanEnd = null;
        for (HrAttShiftSegment segment : segments) {
            if (segment.getOnTime() == null || segment.getOffTime() == null) {
                continue;
            }
            LocalDateTime on = date.atTime(toLocalTime(segment.getOnTime()));
            LocalDateTime off = date
                    .plusDays(Objects.equals(segment.getOffNextDayFlag(), 1) ? 1 : 0)
                    .atTime(toLocalTime(segment.getOffTime()));
            if (!off.isAfter(on)) {
                continue;
            }
            segRanges.add(new LocalDateTime[]{on, off});
            spanStart = spanStart == null || on.isBefore(spanStart) ? on : spanStart;
            spanEnd = spanEnd == null || off.isAfter(spanEnd) ? off : spanEnd;
        }
        if (spanStart == null) {
            return null;
        }
        // 不计工时的休息段裁剪到工作跨度内，作为候选分界空隙
        List<LocalDateTime[]> gaps = new ArrayList<>();
        if (CollUtil.isNotEmpty(rests)) {
            for (HrAttShiftRest rest : rests) {
                if (Objects.equals(rest.getCountWorkFlag(), 1)
                        || rest.getStartTime() == null || rest.getEndTime() == null) {
                    continue;
                }
                LocalDateTime restStart = date.atTime(toLocalTime(rest.getStartTime()));
                LocalDateTime restEnd = date
                        .plusDays(Objects.equals(rest.getEndNextDayFlag(), 1) ? 1 : 0)
                        .atTime(toLocalTime(rest.getEndTime()));
                LocalDateTime[] gap = clipRange(restStart, restEnd, spanStart, spanEnd);
                if (gap != null) {
                    gaps.add(gap);
                }
            }
        }
        // 多段班次的段间空隙同样视为候选分界
        segRanges.sort(Comparator.comparing(range -> range[0]));
        for (int i = 1; i < segRanges.size(); i++) {
            LocalDateTime prevOff = segRanges.get(i - 1)[1];
            LocalDateTime nextOn = segRanges.get(i)[0];
            if (nextOn.isAfter(prevOff)) {
                gaps.add(new LocalDateTime[]{prevOff, nextOn});
            }
        }
        // 分界取包含或最接近跨度中点的空隙；上午侧取空隙起点（休息开始），下午侧取空隙终点（休息结束）
        LocalDateTime midpoint = spanStart.plusMinutes(
                Duration.between(spanStart, spanEnd).toMinutes() / 2);
        LocalDateTime boundary = midpoint;
        long bestDistance = Long.MAX_VALUE;
        for (LocalDateTime[] gap : gaps) {
            long distance = !midpoint.isBefore(gap[0]) && midpoint.isBefore(gap[1]) ? 0
                    : Math.min(Math.abs(Duration.between(midpoint, gap[0]).toMinutes()),
                    Math.abs(Duration.between(midpoint, gap[1]).toMinutes()));
            if (distance < bestDistance) {
                bestDistance = distance;
                boundary = Integer.valueOf(1).equals(timeType) ? gap[0] : gap[1];
            }
        }
        return Integer.valueOf(1).equals(timeType)
                ? new LocalDateTime[]{spanStart, boundary}
                : new LocalDateTime[]{boundary, spanEnd};
    }

    /**
     * 将区间裁剪到目标范围内，无交集返回 null。
     */
    private LocalDateTime[] clipRange(LocalDateTime start, LocalDateTime end,
                                      LocalDateTime rangeStart, LocalDateTime rangeEnd) {
        LocalDateTime clippedStart = max(start, rangeStart);
        LocalDateTime clippedEnd = min(end, rangeEnd);
        return clippedEnd.isAfter(clippedStart) ? new LocalDateTime[]{clippedStart, clippedEnd} : null;
    }

    private Date toDate(LocalDateTime time) {
        return Date.from(time.atZone(BUSINESS_ZONE).toInstant());
    }

    /**
     * 提交前固化实际覆盖和结算时长；限额余额由后续提交资源阶段冻结。
     *
     * @param apply 申请公共主表
     * @param leave 请假明细
     * @return 已校验并固化覆盖时段的请假规则上下文
     */
    public HrAttLeaveRuleContext prepareForApply(HrAttApply apply, HrAttLeave leave) {
        // 当前规则与版本必须先读取，版本冲突不得继续班次、累计或余额计算。
        HrAttLeaveRuleContext context = ruleSnapshotService.loadForSubmit(apply, leave);
        validateRange(apply.getStartTime(), apply.getEndTime());
        // 适用范围、资格和提交时限不依赖班次，优先失败以避免高成本覆盖计算。
        ruleValidationService.validateBeforeCoverage(context);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttScopeOwnerVo owner = resolveContext(simpleUser, apply.getStartTime()).getOwner();
        Long groupId = owner.getGroupId();
        if (apply.getGroupId() != null && !Objects.equals(apply.getGroupId(), groupId)) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_GROUP_CHANGED);
        }
        apply.setGroupId(groupId);
        List<HrAttLeaveCover> coverage = calculateLeaveCoverage(owner, apply.getOrgId(), apply.getStartTime(),
                apply.getEndTime(), apply.getId(), apply.getTenantId(), context.getAllowedDateTypes(),
                context.getLeaveType(), context.getUnitMinutes());
        int minutes = coverage.stream().mapToInt(HrAttLeaveCover::getMinutes).sum();
        context.setCovers(coverage);
        context.setTotalMinutes(minutes);
        int settlementMinutes = HrAttLeaveDurationUtil.settlementMinutes(minutes, context.getLeaveType().getDurationUnit(),
                context.getLeaveType().getMinDurationMode(), context.getLeaveType().getMinDuration());
        context.setDurationValue(durationValue(settlementMinutes, context.getLeaveType().getDurationUnit(),
                calculateDurationDays(coverage, context.getLeaveType().getDurationUnit())));
        ruleValidationService.validateAfterCoverage(context);
        ruleSnapshotService.loadAfterCoverageFacts(context);
        ruleValidationService.validateAfterFacts(context);
        HrAttLeaveType leaveType = context.getLeaveType();
        leave.setLeaveTypeName(leaveType.getLeaveName());
        leave.setDurationUnit(leaveType.getDurationUnit());
        leave.setUnitMinutes(context.getUnitMinutes());
        leave.setLimitedFlag(leaveType.getLimitFlag());
        leave.setRuleVersionNo(leaveType.getVersionNo());
        apply.setDurationMinutes(minutes);
        // 覆盖分钟保留真实时段；小时制展示与余额使用按最小单位进位后的结算量。
        leave.setDurationText(HrAttLeaveDurationUtil.formatValue(context.getDurationValue(), leave.getDurationUnit()));
        // 限额余额由提交流程下一阶段直接按批次行锁原子冻结，避免冻结前重复查询余额。
        return context;
    }

    /**
     * 保存外出草稿或提交外出申请时按自然时间差固化外出时长快照。
     *
     * <p>外出统一按小时展示，60分钟为1小时；时长为结束时间减开始时间，跨日及班内休息均计入。
     * 仍解析申请时的考勤归属用于快照，不以班次工作时段调整申请时长。不执行拜访行、事由和流程提交校验。</p>
     *
     * @param apply 申请公共主表
     * @param out   外出明细
     */
    public void prepareForOut(HrAttApply apply, HrAttOut out) {
        if (apply == null || out == null) {
            return;
        }
        out.setUnitMinutes(DEFAULT_OUT_UNIT_MINUTES);
        if (apply.getStartTime() == null || apply.getEndTime() == null) {
            out.setDurationText(null);
            return;
        }
        validateRange(apply.getStartTime(), apply.getEndTime());
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttScopeOwnerVo owner = resolveContext(simpleUser, apply.getStartTime()).getOwner();
        apply.setGroupId(owner.getGroupId());
        long elapsedMinutes = Duration.between(apply.getStartTime().toInstant(),
                apply.getEndTime().toInstant()).toMinutes();
        // 外出时长字段为 INT；非零申请仍按半小时步长校验。
        if (elapsedMinutes <= 0 || elapsedMinutes > Integer.MAX_VALUE
                || elapsedMinutes % OUT_DURATION_STEP_MINUTES != 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
        }
        int minutes = (int) elapsedMinutes;
        apply.setDurationMinutes(minutes);
        out.setDurationText(HrAttLeaveDurationUtil.format(minutes,
                HrAttLeaveDurationUnitEnum.HOUR.getCode(), DEFAULT_OUT_UNIT_MINUTES));
    }

    /**
     * 按业务日、班次工作段和休息段生成请假覆盖快照。
     *
     * @param owner     员工考勤归属
     * @param orgId     组织ID
     * @param startTime 申请开始时间
     * @param endTime   申请结束时间
     * @param applyId   申请ID，可为空（页面试算）
     * @param tenantId  租户ID，可为空（页面试算）
     * @return 覆盖时段
     */
    private List<HrAttLeaveCover> calculateCoverage(HrAttScopeOwnerVo owner, Long orgId,
                                                    Date startTime, Date endTime,
                                                    Long applyId, Long tenantId,
                                                    Set<Integer> allowedDateTypes,
                                                    Integer durationUnit, Integer unitMinutes) {
        if (owner == null) {
            throw new ServiceException(HrErrorCode.HR_USER_WITHOUT_EMPLOYEE_STATUS_INVALID);
        }
        LocalDate startDate = toLocalDate(startTime);
        LocalDate endDate = toLocalDate(endTime);
        boolean hourly = Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HOUR.getCode());
        boolean halfDay = Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HALF_DAY.getCode());
        // 凌晨申请也可能属于前一天的夜班；班次最多跨一个自然日。
        LocalDate firstBusinessDate = hourly ? startDate.minusDays(1) : startDate;
        Map<Long, List<HrAttShiftSegment>> segmentMap = new HashMap<>();
        Map<Long, List<HrAttShiftRest>> restMap = new HashMap<>();
        List<Long> shiftIds = new ArrayList<>();
        Map<LocalDate, Long> dayShifts = new LinkedHashMap<>();
        Map<LocalDate, Integer> dayWorkMinutes = new LinkedHashMap<>();
        Map<LocalDate, Boolean> naturalDays = new LinkedHashMap<>();
        List<Date> businessDates = new ArrayList<>();
        for (LocalDate date = firstBusinessDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            businessDates.add(HrAttBusinessDate.startOfDay(date));
        }
        Map<Date, HrAttDayRuleVo> dayRules =
                hrAttDayRuleService.resolveApplicationUserBatch(orgId, owner.getUserId(), businessDates);
        LocalDateTime rangeStart = toLocalDateTime(startTime);
        LocalDateTime rangeEnd = toLocalDateTime(endTime);
        List<HrAttLeaveCover> covers = new ArrayList<>();
        for (LocalDate date = firstBusinessDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            HrAttDayRuleVo dayRule = dayRules.get(HrAttBusinessDate.startOfDay(date));
            if (dayRule == null || dayRule.getDateType() == null) {
                continue;
            }
            if (dayRule.getShift() != null && !Boolean.FALSE.equals(dayRule.getGroupAssigned())) {
                Long shiftId = dayRule.getShift().getShiftVersionId();
                dayShifts.put(date, shiftId);
                dayWorkMinutes.put(date, dayRule.getShift().getWorkMinutes());
                if (!shiftIds.contains(shiftId)) {
                    shiftIds.add(shiftId);
                }
                continue;
            }
            if (date.isBefore(startDate) || allowedDateTypes == null
                    || !allowedDateTypes.contains(dayRule.getDateType())) {
                continue;
            }
            boolean unscheduledRestDay = isUnscheduledRestDay(dayRule);
            if ((unscheduledRestDay && (hourly || halfDay)) || Boolean.FALSE.equals(dayRule.getGroupAssigned())) {
                naturalDays.put(date, hourly && unscheduledRestDay);
            }
        }
        if (!shiftIds.isEmpty()) {
            for (HrAttShiftSegment segment : shiftSegmentMapper.listByVersionIds(shiftIds, orgId)) {
                segmentMap.computeIfAbsent(segment.getShiftVersionId(), key -> new ArrayList<>()).add(segment);
            }
            for (HrAttShiftRest rest : shiftRestMapper.listByVersionIds(shiftIds, orgId)) {
                restMap.computeIfAbsent(rest.getShiftVersionId(), key -> new ArrayList<>()).add(rest);
            }
        }
        List<Date[]> scheduledRanges = new ArrayList<>();
        for (Map.Entry<LocalDate, Long> dayShift : dayShifts.entrySet()) {
            List<HrAttShiftSegment> segments = segmentMap.getOrDefault(dayShift.getValue(), Collections.emptyList());
            Date businessDate = HrAttBusinessDate.startOfDay(dayShift.getKey());
            // 整个排班段（含不计工时的休息）归原业务日，不能被次日自然日兜底再次计入。
            scheduledRanges.addAll(HrAttDayTimeRanges.work(businessDate, segments, List.of()));
            HrAttDayRuleVo dayRule = dayRules.get(businessDate);
            if (allowedDateTypes == null || !allowedDateTypes.contains(dayRule.getDateType())) {
                continue;
            }
            for (HrAttShiftSegment segment : segments) {
                appendSegmentCoverage(covers, dayShift.getKey(), segment,
                        restMap.getOrDefault(dayShift.getValue(), Collections.emptyList()), rangeStart, rangeEnd,
                        applyId, dayWorkMinutes.get(dayShift.getKey()));
            }
        }
        for (Map.Entry<LocalDate, Boolean> naturalDay : naturalDays.entrySet()) {
            appendNaturalDayCoverage(covers, naturalDay.getKey(), new LocalDateTime[]{rangeStart, rangeEnd}, applyId, tenantId,
                    orgId, unitMinutes, durationUnit, naturalDay.getValue(), hourly ? scheduledRanges : List.of());
        }
        // 结束零点不属于申请区间；额外读取的前一日仅用于识别夜班，不影响纯节假日提示。
        if (covers.isEmpty() && businessDates.stream()
                .filter(date -> !toLocalDate(date).isBefore(startDate) && date.before(endTime))
                .allMatch(date -> {
                    HrAttDayRuleVo rule = dayRules.get(date);
                    return rule != null && Objects.equals(rule.getDateType(), 3) && rule.getShift() == null;
                })) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_HOLIDAY_NO_SHIFT);
        }
        covers.sort(Comparator.comparing(HrAttLeaveCover::getStartTime));
        for (int i = 0; i < covers.size(); i++) {
            covers.get(i).setSeqNo(i + 1);
        }
        return covers;
    }

    /**
     * 无考勤组或允许计入的无班次日期，将申请区间按自然日裁切为内部覆盖快照。
     *
     * @param covers          覆盖快照集合
     * @param day             业务日期
     * @param range           申请起止区间，依次为开始时刻和结束时刻
     * @param applyId         申请ID，可为空
     * @param tenantId        租户ID
     * @param orgId           组织ID
     * @param unitMinutes     假期换算的日标准分钟
     * @param durationUnit    时长单位
     * @param capDailyMinutes 无班次休息日、节假日的小时制时长是否按日标准分钟封顶
     * @param scheduledRanges 已归属班次的完整时段，含休息，不参与自然日兜底
     */
    private void appendNaturalDayCoverage(List<HrAttLeaveCover> covers, LocalDate day,
                                          LocalDateTime[] range,
                                          Long applyId, Long tenantId, Long orgId,
                                          Integer unitMinutes, Integer durationUnit, boolean capDailyMinutes,
                                          List<Date[]> scheduledRanges) {
        LocalDateTime dayStart = day.atStartOfDay();
        LocalDateTime dayEnd = day.plusDays(1).atStartOfDay();
        LocalDateTime overlapStart = max(range[0], dayStart);
        LocalDateTime overlapEnd = min(range[1], dayEnd);
        if (!overlapEnd.isAfter(overlapStart)) {
            return;
        }
        if (unitMinutes == null || unitMinutes <= 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_SNAPSHOT_INVALID);
        }
        List<Date[]> pieces = HrAttDayTimeRanges.subtract(
                List.<Date[]>of(new Date[]{toDate(overlapStart), toDate(overlapEnd)}), scheduledRanges);
        int remainingMinutes = capDailyMinutes ? unitMinutes : Integer.MAX_VALUE;
        for (Date[] piece : pieces) {
            int minutes;
            if (Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HALF_DAY.getCode())) {
                int halfUnit = Math.max(1, unitMinutes / 2);
                Date noon = toDate(day.atTime(12, 0));
                minutes = 0;
                if (piece[0].before(noon) && piece[1].after(toDate(dayStart))) {
                    minutes += halfUnit;
                }
                if (piece[0].before(toDate(dayEnd)) && piece[1].after(noon)) {
                    minutes += halfUnit;
                }
            } else {
                minutes = (int) ((piece[1].getTime() - piece[0].getTime()) / 60000L);
            }
            // 扣除跨夜排班后可能留下多个片段，日上限只共享一份，不能逐段各计一次。
            minutes = Math.min(minutes, remainingMinutes);
            if (minutes <= 0) {
                continue;
            }
            remainingMinutes -= minutes;
            HrAttLeaveCover cover = new HrAttLeaveCover();
            cover.setApplyId(applyId);
            cover.setSeqNo(covers.size() + 1);
            cover.setBizDate(HrAttBusinessDate.startOfDay(day));
            cover.setStartTime(piece[0]);
            cover.setEndTime(piece[1]);
            cover.setMinutes(minutes);
            cover.setWorkMinutes(unitMinutes);
            cover.setCreateTime(new Date());
            cover.setOrgId(orgId);
            cover.setTenantId(tenantId);
            covers.add(cover);
        }
    }

    /**
     * 天制按允许的自然日计量；半天制与小时制在允许的无班次休息日、节假日补算自然日覆盖。
     */
    private List<HrAttLeaveCover> calculateLeaveCoverage(HrAttScopeOwnerVo owner, Long orgId,
                                                         Date startTime, Date endTime,
                                                         Long applyId, Long tenantId,
                                                         Set<Integer> allowedDateTypes,
                                                         HrAttLeaveType leaveType, Integer unitMinutes) {
        if (leaveType == null || !Objects.equals(leaveType.getDurationUnit(),
                HrAttLeaveDurationUnitEnum.DAY.getCode())) {
            return calculateCoverage(owner, orgId, startTime, endTime, applyId, tenantId, allowedDateTypes,
                    leaveType == null ? HrAttLeaveDurationUnitEnum.HOUR.getCode() : leaveType.getDurationUnit(),
                    unitMinutes == null ? DEFAULT_OUT_UNIT_MINUTES : unitMinutes);
        }
        if (owner == null) {
            throw new ServiceException(HrErrorCode.HR_USER_WITHOUT_EMPLOYEE_STATUS_INVALID);
        }
        if (unitMinutes == null || unitMinutes <= 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_SNAPSHOT_INVALID);
        }
        LocalDate startDate = toLocalDate(startTime);
        LocalDate endDate = toLocalDate(endTime);
        List<Date> businessDates = new ArrayList<>();
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            businessDates.add(Date.from(date.atStartOfDay(BUSINESS_ZONE).toInstant()));
        }
        Map<Date, HrAttDayRuleVo> dayRules =
                hrAttDayRuleService.resolveApplicationUserBatch(orgId, owner.getUserId(), businessDates);
        List<HrAttLeaveCover> covers = new ArrayList<>();
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            Date businessDate = Date.from(date.atStartOfDay(BUSINESS_ZONE).toInstant());
            HrAttDayRuleVo dayRule = dayRules.get(businessDate);
            if (dayRule == null || dayRule.getDateType() == null) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
            }
            if (allowedDateTypes == null || !allowedDateTypes.contains(dayRule.getDateType())) {
                continue;
            }
            HrAttLeaveCover cover = new HrAttLeaveCover();
            cover.setApplyId(applyId);
            cover.setSeqNo(covers.size() + 1);
            cover.setBizDate(businessDate);
            cover.setStartTime(businessDate);
            cover.setEndTime(Date.from(date.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant()));
            cover.setMinutes(unitMinutes);
            cover.setWorkMinutes(unitMinutes);
            cover.setCreateTime(new Date());
            cover.setOrgId(orgId);
            cover.setTenantId(tenantId);
            covers.add(cover);
        }
        return covers;
    }

    /**
     * 计算单个班次工作段扣除休息段后的覆盖片段。
     */
    private void appendSegmentCoverage(List<HrAttLeaveCover> covers, LocalDate businessDate,
                                       HrAttShiftSegment segment, List<HrAttShiftRest> rests,
                                       LocalDateTime rangeStart, LocalDateTime rangeEnd,
                                       Long applyId, Integer workMinutes) {
        Date businessDateValue = HrAttBusinessDate.startOfDay(businessDate);
        // 复用统一工作区间运算，正确扣除跨零点及次日凌晨开始的休息段。
        List<Date[]> pieces = HrAttDayTimeRanges.intersect(
                HrAttDayTimeRanges.work(businessDateValue, List.of(segment), rests),
                List.<Date[]>of(new Date[]{toDate(rangeStart), toDate(rangeEnd)}));
        for (Date[] piece : pieces) {
            int minutes = (int) Math.min(Integer.MAX_VALUE,
                    (piece[1].getTime() - piece[0].getTime()) / 60000L);
            if (minutes <= 0) {
                continue;
            }
            HrAttLeaveCover cover = new HrAttLeaveCover();
            cover.setApplyId(applyId);
            cover.setSeqNo(covers.size() + 1);
            cover.setBizDate(businessDateValue);
            cover.setStartTime(piece[0]);
            cover.setEndTime(piece[1]);
            cover.setMinutes(minutes);
            cover.setWorkMinutes(workMinutes);
            cover.setCreateTime(new Date());
            cover.setOrgId(segment.getOrgId());
            cover.setTenantId(segment.getTenantId());
            covers.add(cover);
        }
    }

    /**
     * 将覆盖分钟按各业务日对应班次工作分钟逐日折算为天数。
     *
     * @param coverage 班次覆盖明细
     * @return 合计天数，显示精度为一位小数
     */
    private BigDecimal calculateDurationDays(List<HrAttLeaveCover> coverage, Integer durationUnit) {
        if (Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HALF_DAY.getCode())) {
            return calculateHalfDayDuration(coverage);
        }
        Map<LocalDate, Integer> minutesByDay = new LinkedHashMap<>();
        Map<LocalDate, Integer> workMinutesByDay = new LinkedHashMap<>();
        for (HrAttLeaveCover cover : coverage) {
            LocalDate date = toLocalDate(cover.getBizDate());
            minutesByDay.merge(date, cover.getMinutes(), Integer::sum);
            workMinutesByDay.putIfAbsent(date, cover.getWorkMinutes());
        }
        BigDecimal days = BigDecimal.ZERO;
        for (Map.Entry<LocalDate, Integer> entry : minutesByDay.entrySet()) {
            Integer workMinutes = workMinutesByDay.get(entry.getKey());
            if (workMinutes == null || workMinutes <= 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
            }
            days = days.add(BigDecimal.valueOf(entry.getValue())
                    .divide(BigDecimal.valueOf(workMinutes), 6, RoundingMode.HALF_UP));
        }
        return days.setScale(1, RoundingMode.HALF_UP).stripTrailingZeros();
    }

    /**
     * 半天制按每个有覆盖的班次时段计0.5天，覆盖整班次的日期计1天。
     */
    private BigDecimal calculateHalfDayDuration(List<HrAttLeaveCover> coverage) {
        Map<LocalDate, Integer> minutesByDay = new LinkedHashMap<>();
        Map<LocalDate, Integer> workMinutesByDay = new LinkedHashMap<>();
        for (HrAttLeaveCover cover : coverage) {
            LocalDate date = toLocalDate(cover.getBizDate());
            minutesByDay.merge(date, cover.getMinutes(), Integer::sum);
            workMinutesByDay.putIfAbsent(date, cover.getWorkMinutes());
        }
        BigDecimal days = BigDecimal.ZERO;
        for (Map.Entry<LocalDate, Integer> entry : minutesByDay.entrySet()) {
            Integer workMinutes = workMinutesByDay.get(entry.getKey());
            if (workMinutes == null || workMinutes <= 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
            }
            days = days.add(entry.getValue() >= workMinutes ? BigDecimal.ONE : new BigDecimal("0.5"));
        }
        return days.stripTrailingZeros();
    }

    /**
     * 按申请单位返回天数或小时数。
     */
    private BigDecimal durationValue(int minutes, Integer durationUnit, BigDecimal durationDays) {
        if (Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.DAY.getCode())
                || Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HALF_DAY.getCode())) {
            return durationDays;
        }
        if (Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HOUR.getCode())) {
            return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        }
        return null;
    }

    /**
     * 按申请开始业务日读取配置；历史有人员日时用冻结版本，缺失时按当前配置兜底。
     *
     * @param simpleUser 登录申请人
     * @param date       申请开始时间
     * @return 已校验员工的开始日上下文，整段规则仍逐日加载
     */
    private HrAttPunchDayContext resolveContext(SimpleUserInfo simpleUser, Date date) {
        var context = dayConfigService.loadForApplication(simpleUser.getOrgId(), simpleUser.getUserId(), date);
        HrAttScopeOwnerVo owner = context.getOwner();
        if (owner == null) {
            throw new ServiceException(HrErrorCode.HR_USER_WITHOUT_EMPLOYEE_STATUS_INVALID);
        }
        log.debug("申请选版完成，orgId={}, userId={}, date={}, groupVersionId={}",
                simpleUser.getOrgId(), simpleUser.getUserId(), date, context.getGroupVersionId());
        return context;
    }

    /**
     * 校验假期类型属于申请人适用范围。
     */
    public HrAttLeaveType requireApplicableType(Long orgId, Long userId, Long leaveTypeId) {
        return leaveEligibilityService.requireApplicableType(orgId, userId, leaveTypeId);
    }

    private HrAttLeaveBalanceRespVo toBalanceResp(HrAttLeaveType type, int minutes) {
        HrAttLeaveBalanceRespVo resp = new HrAttLeaveBalanceRespVo();
        resp.setLeaveTypeId(type.getId());
        resp.setLeaveName(type.getLeaveName());
        resp.setTemplateType(type.getTemplateType());
        resp.setDurationUnit(type.getDurationUnit());
        resp.setUnitLabel(unitLabel(type.getDurationUnit()));
        resp.setRemainMinutes(minutes);
        resp.setRemainValue(displayValue(minutes, type));
        resp.setLimitFlag(type.getLimitFlag());
        return resp;
    }

    private BigDecimal displayValue(int minutes, HrAttLeaveType type) {
        int divisor = Objects.equals(type.getDurationUnit(), HrAttLeaveDurationUnitEnum.HOUR.getCode())
                ? 60 : unitMinutes(type);
        if (divisor <= 0) {
            return null;
        }
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(divisor), 1, RoundingMode.HALF_UP);
    }

    private String unitLabel(Integer durationUnit) {
        return Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HOUR.getCode())
                ? HrAttLeaveDurationUnitEnum.HOUR.getName() : HrAttLeaveDurationUnitEnum.DAY.getName();
    }

    private int unitMinutes(HrAttLeaveType type) {
        return type.getUnitHours() == null ? 0
                : type.getUnitHours().multiply(BigDecimal.valueOf(60)).intValue();
    }

    private void validateRange(Date startTime, Date endTime) {
        if (startTime == null || endTime == null || !endTime.after(startTime)) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
        }
    }

    private LocalDateTime max(LocalDateTime first, LocalDateTime second) {
        return first.isAfter(second) ? first : second;
    }

    private LocalDateTime min(LocalDateTime first, LocalDateTime second) {
        return first.isBefore(second) ? first : second;
    }

    private LocalDate toLocalDate(Date value) {
        return Instant.ofEpochMilli(value.getTime()).atZone(BUSINESS_ZONE).toLocalDate();
    }

    private LocalDateTime toLocalDateTime(Date value) {
        return Instant.ofEpochMilli(value.getTime()).atZone(BUSINESS_ZONE).toLocalDateTime();
    }

    private LocalTime toLocalTime(Date value) {
        // 与结果组 combine() 使用相同的 HH:mm:ss 口径，避免数据库 TIME 映射时区影响班次分钟计算。
        return LocalTime.parse(DateUtil.format(value, "HH:mm:ss"));
    }

}
