package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttLeaveCoverMapper;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttDayNodeMapper;
import com.huake.erp.hr.dao.attendance.HrAttDayResultMapper;
import com.huake.erp.hr.dao.attendance.HrAttPunchEventMapper;
import com.huake.erp.hr.dao.attendance.HrAttPatchMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttLeaveCover;
import com.huake.erp.hr.entity.attendance.HrAttPatch;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.enums.attendance.HrAttApplyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttBusinessStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttEventTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttPunchTriggerTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttSourceEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.HrAttDayChangeLocks;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcContext;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcReasonEnum;
import com.huake.erp.hr.service.attendance.port.HrAttApplyResultPort;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 申请组结果组重算端口适配器。
 *
 * <p>作为 {@link HrAttApplyResultPort} 的结果组侧实现：申请生效/取消后按申请实际覆盖的
 * 用户与业务日期重建日结果；补卡落账写入 MAKE_UP 打卡事实后重算目标节点，撤销时使事实失效。
 * 方法始终在可靠事件 {@code processOne} 事务内执行，任何异常抛出交由事件按指数退避重试，
 * 重放时按事实存在性与删旧插新天然幂等。</p>
 *
 * @author xiaokang
 * @since 2026-09-30
 */
@Slf4j
@Service
public class HrAttApplyResultPortAdapter implements HrAttApplyResultPort {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    /**
     * 单次重算日期上限，防御脏数据导致的超长区间。
     */
    private static final int MAX_RECALC_DAYS = 366;

    /**
     * 落账打卡方式：DDL"3自动"，系统按补卡申请自动写入。
     */
    private static final int METHOD_AUTO = 3;

    private static final int VALID_STATUS_VALID = 1;
    private static final int VALID_STATUS_INVALID = 2;

    /**
     * 失效原因：DDL"5其他"，补卡撤销无专属枚举值。
     */
    private static final int INVALID_REASON_OTHER = 5;

    @Resource
    private HrAttDayCalcService hrAttDayCalcService;

    @Resource
    private HrAttPunchEventMapper hrAttPunchEventMapper;
    @Resource
    private HrAttLeaveCoverMapper hrAttLeaveCoverMapper;
    @Resource
    private HrAttDayResultMapper hrAttDayResultMapper;

    @Resource
    private HrAttDayConfigService dayConfigService;
    @Resource
    private HrAttDayNodeMapper hrAttDayNodeMapper;
    @Resource
    private HrAttPatchReservationService patchReservationService;
    @Resource
    private HrAttPatchNodeService patchNodeService;
    @Resource
    private HrAttPatchMapper patchMapper;
    @Resource
    private HrAttApplyMapper applyMapper;

    @Override
    public void recalculate(HrAttApply apply, boolean cancel, String eventKey) {
        recalculate(apply, cancel, eventKey, null);
    }

    @Override
    public void recalculate(HrAttApply apply, boolean cancel, String eventKey, List<Date> extraDates) {
        List<Date> dates = resolveAffectedDates(apply);
        if (CollUtil.isNotEmpty(extraDates)) {
            // 产假修改生效：原覆盖范围已不在当前明细中，按事件固化的日期并入后统一去重排序。
            dates = Stream.concat(dates.stream(), extraDates.stream()).distinct().sorted().toList();
        }
        log.info("考勤申请结果组重算开始，eventKey={}，applyId={}，cancel={}，dates={}",
                eventKey, apply.getId(), cancel, dates.size());
        // 整单取消与生效口径一致：均重建申请实际覆盖的全部业务日期
        recalculateAndEvict(apply, dates, cancel ? HrAttRecalcReasonEnum.APPLY_CANCEL : HrAttRecalcReasonEnum.APPLY_EFFECT, eventKey);
    }

    @Override
    public void postPatch(HrAttApply apply, HrAttPatch patch, String eventKey) {
        // 取消审批已通过（退账处理中）的补卡与已取消同样处理：审批落账事件迟到时不再写入补卡事实。
        if (!HrAttBusinessStatusEnum.APPROVED.getCode().equals(apply.getBusinessStatus())
                || PcsFlowStateEnum.AGREED.getCode().equals(apply.getCancelFlowStatus())) {
            return;
        }
        List<String> locks = HrAttDayChangeLocks.acquire(apply.getTenantId(), apply.getOrgId(),
                apply.getUserId(), patch.getTargetDate());
        try {
            // 1. 同一申请重放时沿用已落账事实。
            Date targetDate = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(patch.getTargetDate()));
            HrAttPunchEvent existingFact = findMakeUpFact(apply, targetDate, false);
            if (existingFact != null && !Integer.valueOf(VALID_STATUS_VALID).equals(existingFact.getValidStatus())) {
                return;
            }
            if (existingFact == null) {
                // 2. 先验证持久化目标，再确认现行计划仍需要这张卡。
                HrAttDayNode target = findPatchTarget(apply, patch, targetDate);
                if (!HrAttPunchFactMatcher.requiresPunch(target)) {
                    skipPatch(apply, patch, eventKey, "目标节点不存在、失效、免卡或方向不符");
                    return;
                }
                HrAttPunchDayContext context = dayConfigService.loadForApplication(
                        apply.getOrgId(), apply.getUserId(), targetDate, true);
                SimpleUserInfo user = HrAttDayCalcService.buildUser(apply.getTenantId(), apply.getOrgId(), apply.getUserId());
                if (!hrAttDayCalcService.isPatchTargetEffective(user, context, target)) {
                    skipPatch(apply, patch, eventKey, "目标节点已不属于当前打卡计划");
                    return;
                }
                if (!patchNodeService.isAdjacentPunchOrderValid(user, target, patch.getPatchTime())) {
                    skipPatch(apply, patch, eventKey, "补卡时间与相邻实打顺序冲突");
                    return;
                }
                hrAttPunchEventMapper.insert(buildMakeUpEvent(apply, patch, context.getOwner(), target, targetDate));
            }
            recalculateAndEvict(apply, List.of(targetDate), HrAttRecalcReasonEnum.PATCH_CHANGE, eventKey);
            log.debug("补卡事实已重算，applyId={}，nodeId={}，eventKey={}", apply.getId(), patch.getNodeId(), eventKey);
        } finally {
            HrAttDayChangeLocks.release(locks);
        }
    }

    private void skipPatch(HrAttApply apply, HrAttPatch patch, String eventKey, String reason) {
        patchReservationService.release(apply);
        log.info("补卡落账跳过，reason={}，applyId={}，nodeId={}，eventKey={}",
                reason, apply.getId(), patch.getNodeId(), eventKey);
    }

    @Override
    public void revokePatch(HrAttApply apply, HrAttPatch patch, String eventKey) {
        List<String> locks = HrAttDayChangeLocks.acquire(apply.getTenantId(), apply.getOrgId(),
                apply.getUserId(), patch.getTargetDate());
        try {
            log.info("补卡撤销开始，eventKey={}，applyId={}，targetDate={}，nodeId={}",
                    eventKey, apply.getId(), patch.getTargetDate(), patch.getNodeId());
            Date targetDate = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(patch.getTargetDate()));
            HrAttPunchEvent fact = findMakeUpFact(apply, targetDate, true);
            if (fact == null) {
                return;
            }
            fact.setValidStatus(VALID_STATUS_INVALID);
            fact.setInvalidReasonType(INVALID_REASON_OTHER);
            fact.setUpdateBy(apply.getUpdateBy());
            fact.setUpdateTime(new Date());
            hrAttPunchEventMapper.updateById(fact);
            // 释放占位与落已取消由事件服务在重算完成后执行。
            recalculateAndEvict(apply, List.of(targetDate), HrAttRecalcReasonEnum.PATCH_CHANGE, eventKey);
            log.debug("补卡事实已撤销并重算，applyId={}，eventKey={}", apply.getId(), eventKey);

        } finally {
            HrAttDayChangeLocks.release(locks);
        }
    }

    /**
     * 解析申请覆盖日期，并批量补充与其重叠的前一业务日跨夜班次。
     *
     * <p>产假修改审批通过时需在覆盖主表前调用，取得原申请的影响日并固化进事件负载。</p>
     *
     * @param apply 申请快照
     * @return 业务日零点日期列表，升序去重
     */
    public List<Date> resolveAffectedDates(HrAttApply apply) {
        List<Date> declaredDates = resolveDeclaredDates(apply);
        if (CollUtil.isEmpty(declaredDates)) {
            return declaredDates;
        }
        Set<LocalDate> dates = declaredDates.stream().map(HrAttBusinessDate::of).collect(Collectors.toCollection(TreeSet::new));
        LocalDate tomorrow = LocalDate.now(HrAttBusinessDate.ZONE).plusDays(1);
        List<LocalDate> previousDays = dates.stream().map(day -> day.minusDays(1))
                .filter(day -> !dates.contains(day) && !day.isAfter(tomorrow)).distinct().sorted().toList();
        if (CollUtil.isNotEmpty(previousDays)) {
            // 只读取已保存原生日的冻结班次，不按当前组配置推断历史、不创建额外日记录。
            List<LocalDate> overnightDays = hrAttDayResultMapper.selectApplicationOvernightDays(apply, previousDays);
            dates.addAll(overnightDays);
            if (CollUtil.isNotEmpty(overnightDays)) {
                log.info("考勤申请补充跨夜影响日，applyId={}，days={}", apply.getId(), overnightDays);
            }
        }
        return dates.stream().map(HrAttBusinessDate::startOfDay).toList();
    }

    /**
     * 检查维护补算的目标日是否属于申请影响范围，包含冻结跨夜班次。
     *
     * @param apply 已校验身份及状态的申请
     * @param day 目标业务日期
     * @return 是否实际受影响
     */
    public boolean affectsDay(HrAttApply apply, LocalDate day) {
        return resolveAffectedDates(apply).stream().anyMatch(date -> HrAttBusinessDate.of(date).equals(day));
    }

    /**
     * 阻止取消会使审批中补卡目标失效的普通申请。
     *
     * @param apply 待取消申请
     */
    public void requireNoApprovingPatch(HrAttApply apply) {
        if (HrAttApplyTypeEnum.PATCH.getCode().equals(apply.getApplyType())) {
            return;
        }
        List<LocalDate> days = resolveAffectedDates(apply).stream().map(HrAttBusinessDate::of).toList();
        if (days.isEmpty()) {
            return;
        }
        List<HrAttPatch> pending = patchMapper.listApprovingTargets(apply.getOrgId(), apply.getUserId(), days);
        if (pending.isEmpty()) {
            return;
        }
        Map<Long, String> billCodes = applyMapper.selectBatchIds(pending.stream().map(HrAttPatch::getApplyId).distinct().toList()).stream()
                .filter(row -> HrAttBusinessStatusEnum.APPROVING.getCode().equals(row.getBusinessStatus()))
                .collect(Collectors.toMap(HrAttApply::getId, row -> Objects.toString(row.getBillCode(), "")));
        Map<Date, List<HrAttPatch>> targets = pending.stream().filter(patch -> billCodes.containsKey(patch.getApplyId()))
                .collect(Collectors.groupingBy(HrAttPatch::getTargetDate));
        log.debug("核对取消申请关联补卡，applyId={}，days={}", apply.getId(), targets.size());
        for (Date day : targets.keySet().stream().sorted().toList()) {
            Set<Long> removed = hrAttDayCalcService.nodesRemovedByCancellation(apply, day);
            HrAttPatch conflict = targets.get(day).stream().filter(patch -> removed.contains(patch.getNodeId())).findFirst().orElse(null);
            if (conflict != null) {
                throw new ServiceException(HrErrorCode.HR_ATT_CANCEL_HAS_APPROVING_PATCH, billCodes.get(conflict.getApplyId()));
            }
        }
    }

    /**
     * 补卡提交时避免占用已在取消流程中、即将失效的节点。
     *
     * @param apply 补卡申请
     * @param patch 已完成节点校验的补卡明细
     */
    public void requirePatchTargetNotCancelling(HrAttApply apply, HrAttPatch patch) {
        LocalDate day = HrAttBusinessDate.of(patch.getTargetDate());
        Date start = HrAttBusinessDate.startOfDay(day);
        HrAttPunchDayContext context = dayConfigService.loadForApplication(apply.getOrgId(), apply.getUserId(), start, false);
        Date end = HrAttDayCalcService.applyRangeEnd(start,
                context.getShiftSnapshot() == null ? List.of() : context.getShiftSnapshot().getSegments());
        List<HrAttApply> cancellations = patchMapper.listPendingCancellations(apply.getOrgId(), apply.getUserId(), start, end);
        SimpleUserInfo user = HrAttDayCalcService.buildUser(apply.getTenantId(), apply.getOrgId(), apply.getUserId());
        HrAttApply conflict = hrAttDayCalcService.firstCancellationAffectingNode(user, context, cancellations, patch.getNodeId());
        if (conflict != null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PATCH_TARGET_CANCELLING, conflict.getBillCode());
        }
    }

    /**
     * 申请自然区间与请假固化覆盖日期取并集，状态影响日不能只按扣假分钟确定。
     *
     * @param apply 申请快照
     * @return 已声明的业务日期，升序去重
     */
    private List<Date> resolveDeclaredDates(HrAttApply apply) {
        List<Date> dates = new ArrayList<>(enumerateRange(apply.getStartTime(), apply.getEndTime()));
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode())) {
            // 休息日可能没有扣假覆盖段，但日状态仍受整单影响，取消时同样必须重算。
            dates.addAll(hrAttLeaveCoverMapper.selectList(new LambdaQueryWrapper<HrAttLeaveCover>()
                            .eq(HrAttLeaveCover::getApplyId, apply.getId())
                            .eq(HrAttLeaveCover::getOrgId, apply.getOrgId()))
                    .stream()
                    .map(HrAttLeaveCover::getBizDate)
                    .filter(Objects::nonNull)
                    .map(value -> HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(value)))
                    .toList());
        }
        return dates.stream().distinct().sorted().toList();
    }

    /**
     * 按业务日枚举起止区间内的日期。
     *
     * @param startTime 申请开始时间
     * @param endTime   申请结束时间
     * @return 业务日零点日期列表
     */
    private List<Date> enumerateRange(Date startTime, Date endTime) {
        requireWithinRecalcDays(startTime, endTime);
        LocalDate start = HrAttBusinessDate.of(startTime);
        LocalDate end = HrAttBusinessDate.of(endTime);
        List<Date> dates = new ArrayList<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            dates.add(Date.from(day.atStartOfDay(BUSINESS_ZONE).toInstant()));
        }
        return dates;
    }

    /**
     * 校验申请起止时间落在单次重算上限内，供提交阶段前置拦截超长申请。
     *
     * <p>补卡申请没有结束时间，不参与区间重算，直接放行。</p>
     *
     * @param apply 待校验的申请时间快照
     */
    public void requireRecalculableRange(HrAttApply apply) {
        if (apply.getEndTime() == null) {
            return;
        }
        requireWithinRecalcDays(apply.getStartTime(), apply.getEndTime());
    }

    /**
     * 起止时间必填，结束不早于开始，且跨度小于单次重算日期上限。
     *
     * @param startTime 申请开始时间
     * @param endTime   申请结束时间
     */
    private void requireWithinRecalcDays(Date startTime, Date endTime) {
        if (startTime == null || endTime == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_PARAM_REQUIRED);
        }
        LocalDate start = HrAttBusinessDate.of(startTime);
        LocalDate end = HrAttBusinessDate.of(endTime);
        if (end.isBefore(start) || ChronoUnit.DAYS.between(start, end) >= MAX_RECALC_DAYS) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
        }
    }

    /**
     * 逐日重算日结果并清理节点缓存：重算后再次清缓存，覆盖重算期间被并发请求回填的旧节点。
     *
     * @param apply    申请快照
     * @param dates    业务日期列表
     * @param reason   本次申请或补卡变化原因
     * @param eventKey 既有可靠事件键
     */
    private void recalculateAndEvict(HrAttApply apply, List<Date> dates, HrAttRecalcReasonEnum reason, String eventKey) {
        SimpleUserInfo user = HrAttDayCalcService.buildUser(apply.getTenantId(), apply.getOrgId(), apply.getUserId());
        LocalDate latest = HrAttBusinessDate.of(new Date()).plusDays(1);
        List<Date> affected = dates.stream().filter(date -> !HrAttBusinessDate.of(date).isAfter(latest)).sorted().toList();
        List<String> locks = new ArrayList<>();
        try {
            // 先按日期取得全部日锁，再进入可能取得员工额度锁的重算。
            for (Date date : affected) {
                locks.addAll(HrAttDayChangeLocks.acquire(apply.getTenantId(), apply.getOrgId(), apply.getUserId(), date));
            }
            for (Date date : affected) {
                hrAttDayCalcService.recalculate(user, date, null, HrAttRecalcContext.of(reason, date, apply.getId(), eventKey));
                hrAttDayCalcService.evict(apply.getTenantId(), apply.getOrgId(), apply.getUserId(), date);
            }
        } finally {
            HrAttDayChangeLocks.release(locks);
        }
    }

    private HrAttDayNode findPatchTarget(HrAttApply apply, HrAttPatch patch, Date targetDate) {
        if (patch.getNodeId() == null || patch.getNodeDirection() == null) {
            return null;
        }
        return hrAttDayNodeMapper.selectOne(new LambdaQueryWrapper<HrAttDayNode>()
                .eq(HrAttDayNode::getId, patch.getNodeId()).eq(HrAttDayNode::getOrgId, apply.getOrgId())
                .eq(HrAttDayNode::getUserId, apply.getUserId()).eq(HrAttDayNode::getAttendanceDate, HrAttBusinessDate.of(targetDate))
                .eq(HrAttDayNode::getNodeDirection, patch.getNodeDirection()).eq(HrAttDayNode::getValidFlag, 1));
    }

    /**
     * 按申请定位本单事实，旧事实只认写入时保留的本单编号。
     */
    private HrAttPunchEvent findMakeUpFact(HrAttApply apply, Date targetDate, boolean validOnly) {
        return hrAttPunchEventMapper.selectOne(new LambdaQueryWrapper<HrAttPunchEvent>()
                .eq(HrAttPunchEvent::getOrgId, apply.getOrgId())
                .eq(HrAttPunchEvent::getUserId, apply.getUserId())
                .eq(HrAttPunchEvent::getAttendanceDate, targetDate)
                .eq(HrAttPunchEvent::getEventType, HrAttEventTypeEnum.MAKE_UP.getCode())
                .and(query -> query.eq(HrAttPunchEvent::getPatchApplyId, apply.getId())
                        .or(apply.getBillCode() != null && !apply.getBillCode().isBlank(),
                                legacy -> legacy.isNull(HrAttPunchEvent::getPatchApplyId)
                                .eq(HrAttPunchEvent::getRemark, "补卡落账：" + apply.getBillCode())))
                .eq(validOnly, HrAttPunchEvent::getValidStatus, VALID_STATUS_VALID)
                .orderByAsc(HrAttPunchEvent::getValidStatus).orderByDesc(HrAttPunchEvent::getId)
                .last("LIMIT 1"));
    }

    /**
     * 组装补卡打卡事实，字段口径对齐打卡写入 buildEvent 模板。
     *
     * <p>目标使用节点 ID 与方向。补卡时间已经在提交时通过窗口校验。</p>
     *
     * @param apply      补卡申请
     * @param patch      补卡快照
     * @param owner      员工当前考勤归属
     * @param target     通过校验的有效节点
     * @param targetDate 补卡目标业务日期
     * @return 待写入的打卡事实
     */
    private HrAttPunchEvent buildMakeUpEvent(HrAttApply apply, HrAttPatch patch, HrAttScopeOwnerVo owner,
                                             HrAttDayNode target, Date targetDate) {
        Date now = new Date();
        HrAttPunchEvent event = new HrAttPunchEvent();
        // 身份与组织快照直接取申请单冻结值，事后改名不影响历史记录；归属仅提供考勤组
        event.setUserId(apply.getUserId());
        event.setEmployeeId(apply.getEmployeeId());
        event.setEmployeeNo(apply.getEmployeeNo());
        event.setEmployeeName(apply.getEmployeeName());
        event.setDeptId(apply.getDeptId());
        event.setDeptName(apply.getDeptName());
        event.setOrgId(apply.getOrgId());
        event.setTenantId(apply.getTenantId());
        event.setGroupId(owner.getGroupId());
        // 应打时间仅供展示，节点匹配使用身份字段。
        event.setAttendanceDate(targetDate);
        event.setEventType(HrAttEventTypeEnum.MAKE_UP.getCode());
        event.setEventTime(patch.getPatchTime());
        event.setTargetScheduledTime(patch.getShouldTime());
        event.setTargetNodeScene(target.getNodeScene());
        event.setTargetNodeId(target.getId());
        event.setTargetNodeDirection(target.getNodeDirection());
        event.setPatchApplyId(apply.getId());
        // 系统按申请落账：方式自动、触发自动，无设备与现场信息
        event.setMethod(METHOD_AUTO);
        event.setTriggerType(HrAttPunchTriggerTypeEnum.AUTO.getCode());
        // 新补卡不是“更新打卡”操作，不沿用其替代节点的历史标记。
        event.setUpdatedFlag(0);
        event.setRemark("补卡落账：" + apply.getBillCode());
        event.setValidStatus(VALID_STATUS_VALID);
        event.setCountResultFlag(1);
        event.setSource(HrAttSourceEnum.NATIVE.getCode());
        event.setCreateBy(apply.getUpdateBy());
        event.setCreateTime(now);
        event.setUpdateBy(apply.getUpdateBy());
        event.setUpdateTime(now);
        return event;
    }
}
