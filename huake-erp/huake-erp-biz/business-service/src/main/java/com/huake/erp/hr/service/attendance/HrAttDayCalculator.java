package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttOvertime;
import com.huake.erp.hr.entity.attendance.HrAttShiftRuleSnapshot;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.enums.attendance.HrAttExemptTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttNodeResultEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeCalcTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttPunchStopReasonEnum;
import com.huake.erp.hr.enums.attendance.HrAttSourceEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttDayCalcInput;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcContext;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcReasonEnum;
import com.huake.erp.hr.service.attendance.internal.result.HrAttDayCalcOutput;
import com.huake.erp.hr.service.attendance.internal.result.HrAttDayNodeComposeResult;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementDayDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementSnapshotDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.dto.attendance.PunchNeed;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import com.huake.erp.security.model.SimpleUserInfo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 员工业务日重算的纯内存内核。
 *
 * <p>把「是否需要打卡 → 组装基础节点 → 叠加申请覆盖 → 匹配打卡事实 → 差量节点
 * → 汇总日结果」整条计算链路收敛到一处，单员工重算与批量重算共用同一套规则，
 * 避免两条路径各自实现一遍而出现口径漂移。</p>
 *
 * <p>本类不访问数据库、不写缓存、不加锁。所有数据必须由调用方预先装载进
 * {@link HrAttDayCalcInput}，产出为待落库的增量 {@link HrAttDayCalcOutput}。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
public final class HrAttDayCalculator {

    private HrAttDayCalculator() {
    }

    /**
     * 执行一名员工的业务日重算计算。
     *
     * @param input 已装载全部数据的输入
     * @param now   当前计算时间
     * @return 待落库的增量
     */
    public static HrAttDayCalcOutput calculate(HrAttDayCalcInput input, Date now) {
        HrAttDayCalcOutput output = new HrAttDayCalcOutput();
        HrAttPunchDayContext context = input.getContext();
        // 仅申请/配置重建重新投影人工槽，其他入口保留人工结果，不恢复旧逐申请白名单。
        input.setRecalcContext(HrAttRecalcContext.resolve(input.getRecalcContext(), context.getBusinessDate()));
        Long cancelledApplyId = input.getRecalcContext().getChangeId();
        if (input.getRecalcContext().getReason() == HrAttRecalcReasonEnum.APPLY_CANCEL
                && JHLongUtil.isNotNullOrZero(cancelledApplyId)) {
            // 取消事件完成重算后才落已取消；本轮只排除目标申请，其他生效申请继续参与计算。
            input.setApplies(input.getApplies().stream()
                    .filter(apply -> !Objects.equals(apply.getId(), cancelledApplyId)).toList());
            input.setLeaveCovers(input.getLeaveCovers().stream()
                    .filter(cover -> !Objects.equals(cover.getApplyId(), cancelledApplyId)).toList());
            input.setOvertimes(input.getOvertimes().stream()
                    .filter(overtime -> !Objects.equals(overtime.getApplyId(), cancelledApplyId)).toList());
        }
        SimpleUserInfo user = input.getUser();
        HrAttScopeOwnerVo owner = context == null ? null : context.getOwner();

        // 第一级判定：当天是否需要打卡。纯内存，必须早于任何数据装载
        PunchNeed need = HrAttPunchNeedResolver.resolve(context);
        // 免打卡人员不统计出勤：工作日和休息日加班节点都不生成，也不汇总日结果。
        if (need.getStopReason() == HrAttPunchStopReasonEnum.NEED_PUNCH_FALSE) {
            output.setNoAttendance(true);
            output.setNodeDiff(HrAttDayNodeSyncService.diff(input.getExistingNodes(), List.of()));
            return output;
        }
        boolean restDay = HrAttDayNodeCoverComposer.requiresOvertimeNodes(context)
                && context.getGroup() != null && need.getStopReason() != HrAttPunchStopReasonEnum.NO_GROUP;
        if (!Boolean.TRUE.equals(need.getNeedPunch()) && !restDay) {
            output.setNodeDiff(HrAttDayNodeSyncService.diff(input.getExistingNodes(), List.of()));
            finishDayResult(output, input, owner, List.of(), need, null);
            return output;
        }
        List<HrAttDayNode> nodes = restDay ? List.of() : HrAttDayNodeComposer.composeBaseNodes(
                context, user, input.getSegments(), now);
        // 叠加已通过申请：切分边界、标记豁免、同分钟同方向合并，并汇总覆盖分钟
        HrAttDayNodeComposeResult composed = HrAttDayNodeCoverComposer.compose(input, nodes, now);
        output.setComposeResult(composed);
        nodes = composed.getNodes();
        applyPersonnelExemption(input, nodes);
        for (HrAttDayNode node : nodes) {
            node.setBaseScheduledTime(node.getScheduledTime());
            node.setBaseWindowEnd(node.getWindowEnd());
        }
        output.setMatchResult(HrAttPunchFactMatcher.matchAll(nodes, input, now));

        output.setNodes(nodes);
        output.setNodeDiff(HrAttDayNodeSyncService.diff(input.getExistingNodes(), nodes));
        finishDayResult(output, input, owner, nodes, need, composed);
        return output;
    }

    /**
     * 按入离职业务日豁免普通上下班节点，历史日期只沿用已冻结的异动豁免。
     */
    private static void applyPersonnelExemption(HrAttDayCalcInput input, List<HrAttDayNode> nodes) {
        HrAttPunchDayContext context = input.getContext();
        if (context.getGroup() == null || context.getDayRule() == null
                || !Integer.valueOf(1).equals(context.getDayRule().getDateType())) {
            return;
        }
        boolean historical = HrAttBusinessDate.of(context.getBusinessDate()).isBefore(HrAttBusinessDate.of(new Date()))
                && !context.isPersonnelDatesLoaded();
        List<Integer> historicalDirections = historical ? input.getExistingNodes().stream()
                .filter(node -> HrAttDayNodeComposer.isValid(node) && Integer.valueOf(1).equals(node.getExemptFlag())
                        && Integer.valueOf(1).equals(node.getNodeScene())
                        && HrAttExemptTypeEnum.CHANGE_EXEMPT.getCode().equals(node.getExemptType()))
                .map(HrAttDayNode::getNodeDirection).filter(Objects::nonNull).distinct().toList() : List.of();
        boolean entry = context.getPersonnelEntryDate() != null && HrAttBusinessDate.of(context.getBusinessDate())
                .equals(HrAttBusinessDate.of(context.getPersonnelEntryDate()));
        boolean leave = context.getPersonnelLeaveDate() != null && HrAttBusinessDate.of(context.getBusinessDate())
                .equals(HrAttBusinessDate.of(context.getPersonnelLeaveDate()));
        for (HrAttDayNode node : nodes) {
            if (!HrAttDayNodeComposer.isValid(node) || !Integer.valueOf(1).equals(node.getNodeScene())
                    || Integer.valueOf(1).equals(node.getExemptFlag())
                    || (!Integer.valueOf(1).equals(node.getNodeDirection())
                    && !Integer.valueOf(2).equals(node.getNodeDirection()))) {
                continue;
            }
            boolean on = Integer.valueOf(1).equals(node.getNodeDirection());
            boolean exempt = historical ? historicalDirections.contains(node.getNodeDirection())
                    : entry && Integer.valueOf(1).equals(on ? context.getGroup().getEntryOnExemptFlag()
                    : context.getGroup().getEntryOffExemptFlag())
                    || leave && Integer.valueOf(1).equals(on ? context.getGroup().getDimissionOnExemptFlag()
                    : context.getGroup().getDimissionOffExemptFlag());
            if (exempt) {
                node.setExemptFlag(1);
                node.setExemptType(HrAttExemptTypeEnum.CHANGE_EXEMPT.getCode());
            }
        }
    }

    /**
     * 收尾日结果：持续保留人员日记录，结果未定时只将日状态置空。
     *
     * @param output   计算输出
     * @param input    重算输入
     * @param owner    人员归属
     * @param nodes    当日节点
     * @param need     第一级判定结果
     * @param composed 节点组装结果，可为空
     */
    private static void finishDayResult(HrAttDayCalcOutput output, HrAttDayCalcInput input,
                                        HrAttScopeOwnerVo owner, List<HrAttDayNode> nodes,
                                        PunchNeed need, HrAttDayNodeComposeResult composed) {
        output.setDayResult(buildDayResult(input, owner, nodes, need, composed));
    }

    /**
     * 汇总日结果实体，不落库。供结算路径复用，保证与重算路径口径一致。
     *
     * @param input    重算输入（需已装配 context / user / facts / existingResult）
     * @param nodes    当日节点
     * @param need     第一级判定结果
     * @param composed 节点组装结果，可为空
     * @return 日结果实体；结果未定时仅dayStatus为空
     */
    public static HrAttDayResult buildDayResult(HrAttDayCalcInput input, List<HrAttDayNode> nodes,
                                                PunchNeed need, HrAttDayNodeComposeResult composed) {
        HrAttPunchDayContext context = input.getContext();
        return buildDayResult(input, context == null ? null : context.getOwner(), nodes, need, composed);
    }

    private static HrAttDayResult buildDayResult(HrAttDayCalcInput input, HrAttScopeOwnerVo owner,
                                                 List<HrAttDayNode> nodes, PunchNeed need,
                                                 HrAttDayNodeComposeResult composed) {
        // 固定槽需要原始基础点位，汇总出勤仍只使用有效节点。
        List<HrAttDayNode> allNodes = nodes;
        nodes = nodes.stream().filter(HrAttDayNodeComposer::isValid).toList();
        int leaveMinutes = composed == null ? 0 : composed.getLeaveMinutes();
        int outMinutes = composed == null ? 0 : composed.getOutMinutes();
        int travelMinutes = composed == null ? 0 : composed.getTravelMinutes();
        HrAttDayResult existing = input.getExistingResult();
        SimpleUserInfo user = input.getUser();
        HrAttDayResult result = existing == null ? new HrAttDayResult()
                : BeanUtil.copyProperties(existing, HrAttDayResult.class);
        boolean insert = existing == null;
        if (insert) {
            result.setVersion(0);
            result.setCreateBy(user.getUserId());
            result.setCreateTime(new Date());
        }
        result.setUserId(user.getUserId());
        // 退出或无归属重算仍保留已有日结果的人员快照，避免清理组归属时抹掉历史展示信息。
        if (owner != null) {
            result.setEmployeeId(owner.getEmployeeId());
            result.setEmployeeNo(owner.getEmployeeNo());
            result.setEmployeeName(owner.getEmployeeName());
            result.setDeptId(owner.getDeptId());
            result.setDeptName(owner.getDeptName());
        }
        result.setGroupVersionId(input.getContext().getGroupVersionId());
        result.setTargetGroupVersionId(input.getContext().getGroupVersionId());
        result.setCalendarDateKind(input.getContext().getCalendarDateKind());
        result.setCalendarHolidayName(input.getContext().getCalendarHolidayName());
        result.setShiftVersionId(input.getContext().getDayRule() == null || input.getContext().getDayRule().getShift() == null
                ? null : input.getContext().getDayRule().getShift().getShiftVersionId());
        result.setAttendanceDate(input.getContext().getBusinessDate());
        result.setDateType(input.getContext().getDayRule() == null
                ? null : input.getContext().getDayRule().getDateType());
        result.setNodeCount(nodes.size());
        List<HrAttDayNode> required = nodes.stream().filter(HrAttPunchFactMatcher::requiresPunch).toList();
        result.setPunchWindowStart(required.stream().map(HrAttDayNode::getWindowStart)
                .filter(Objects::nonNull).min(Comparator.naturalOrder()).orElse(null));
        result.setPunchWindowEnd(required.stream().map(HrAttDayNode::getWindowEnd)
                .filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null));
        Integer dueFlag = dueAttendanceFlag(result.getDateType());
        boolean ineligible = Boolean.FALSE.equals(input.getContext().getPersonnelEligible());
        int overtime = overtimeMinutes(input, nodes);
        Integer actualFlag = actualAttendanceFlag(input, nodes, dueFlag, ineligible, overtime > 0);
        result.setDueAttendanceFlag(dueFlag);
        result.setActualAttendanceFlag(actualFlag);
        // 有有效事实即视为已打卡
        result.setPunchFlag(input.getFacts().isEmpty() ? 0 : 1);
        // 工作日按班次净时长，休息日和节假日读取已通过加班的逐日计划有效分钟，不依赖实际打卡。
        result.setDueMinutes(dueMinutes(input, dueFlag));
        // 休息日、节假日用生效的加班结算分钟，工作日只汇总普通班次。
        if (actualFlag == null) {
            result.setAttendanceMinutes(null);
        } else if (actualFlag == 0) {
            result.setAttendanceMinutes(0);
        } else {
            result.setAttendanceMinutes(Integer.valueOf(0).equals(dueFlag) ? overtime
                    : attendanceMinutes(input, nodes, composed));
        }
        result.setLeaveMinutes(leaveMinutes);
        result.setOutMinutes(outMinutes);
        result.setTravelMinutes(travelMinutes);
        result.setOvertimeMinutes(overtime);
        // 原班次端点、申请覆盖与人工槽分层处理；中途节点异常始终独立保留。
        HrAttDaySlotProjector.project(result, input, allNodes);
        // 持续日记录同时承载权威目标，未定结果保留行并由汇总置NULL。
        HrAttDaySlotProjector.summarize(result, input, allNodes);
        result.setSource(HrAttSourceEnum.NATIVE.getCode());
        result.setSourceBatchId(null);
        result.setUpdateBy(user.getUserId());
        result.setUpdateTime(new Date());
        result.setOrgId(user.getOrgId());
        result.setTenantId(user.getTenantId());
        return result;
    }

    /**
     * 工作日按班次净时长计算应出勤分钟，休息日和节假日复用已通过加班的逐日计划有效分钟。
     *
     * @param input   业务日配置及已通过申请
     * @param dueFlag 按日期类型得到的应出勤标记
     * @return 应出勤分钟，休息日无加班或不具备考勤资格时为零，依据缺失为空
     */
    private static Integer dueMinutes(HrAttDayCalcInput input, Integer dueFlag) {
        if (dueFlag == null) {
            return null;
        }
        HrAttPunchDayContext context = input.getContext();
        if (Boolean.FALSE.equals(context.getPersonnelEligible())) {
            return 0;
        }
        if (dueFlag == 0) {
            HrAttApply apply = HrAttDayNodeCoverComposer.overtimeApply(input);
            if (apply == null) {
                return 0;
            }
            HrAttOvertime overtime = input.getOvertimes().stream()
                    .filter(item -> Objects.equals(item.getApplyId(), apply.getId())).findFirst().orElse(null);
            HrAttOvertimeSettlementSnapshotDto snapshot = overtime == null ? null
                    : HrAttOvertimeSettlementSupport.read(overtime.getSettlementSnapshot());
            if (snapshot == null) {
                return null;
            }
            String businessDate = HrAttBusinessDate.of(context.getBusinessDate()).toString();
            // 逐日快照已完成扣休、取整及申请额度处理；不取实际结算值，也不把跨日整单分钟重复计入每天。
            return snapshot.getDays().stream().filter(day -> businessDate.equals(day.getBizDate()))
                    .map(HrAttOvertimeSettlementDayDto::getValidMinutes).findFirst().orElse(null);
        }
        HrAttShiftRuleSnapshot shift = context.getShiftSnapshot();
        if (!JHLongUtil.isNotNullOrZero(context.getGroupVersionId()) || shift == null || shift.getSegments().isEmpty()) {
            return null;
        }
        return HrAttDayTimeRanges.minutes(HrAttDayTimeRanges.work(
                context.getBusinessDate(), shift.getSegments(), shift.getRests()));
    }

    /**
     * 按日结果的日期类型判断排班应出勤资格。
     *
     * @param dateType 日期类型，1工作日、2休息日、3节假日
     * @return 工作日为1，休息日和节假日为0，未知为空
     */
    static Integer dueAttendanceFlag(Integer dateType) {
        if (Integer.valueOf(1).equals(dateType)) {
            return 1;
        }
        return Integer.valueOf(2).equals(dateType) || Integer.valueOf(3).equals(dateType) ? 0 : null;
    }

    /**
     * 原生日按需卡节点和有效加班取值，保留预计算的未来日空值。
     *
     * @param input       业务日、班次及生效申请
     * @param nodes       本次计算的节点
     * @param dueFlag     按日期类型得到的应出勤标记
     * @param ineligible  员工不具备当日考勤资格
     * @param hasOvertime 当天存在正数有效加班分钟
     * @return 是否计入实际出勤日，未来或依据缺失为空
     */
    private static Integer actualAttendanceFlag(HrAttDayCalcInput input, List<HrAttDayNode> nodes,
                                                Integer dueFlag, boolean ineligible, boolean hasOvertime) {
        HrAttPunchDayContext context = input.getContext();
        Date day = context.getBusinessDate();
        if (HrAttBusinessDate.of(day).isAfter(HrAttBusinessDate.of(new Date()))) {
            return null;
        }
        if (ineligible) {
            return 0;
        }
        if (!JHLongUtil.isNotNullOrZero(context.getGroupVersionId()) || dueFlag == null) {
            return null;
        }
        if (dueFlag == 0) {
            List<HrAttDayNode> overtimeNodes = nodes.stream()
                    .filter(node -> Integer.valueOf(2).equals(node.getNodeScene())).toList();
            return overtimeAttendanceFlag(overtimeNodes, hasOvertime);
        }
        if (context.getShiftSnapshot() == null || input.getSegments().isEmpty()) {
            return null;
        }
        if (nodes.stream().noneMatch(node -> Integer.valueOf(1).equals(node.getNodeScene()) && hasAttendancePunch(node))) {
            return 0;
        }
        List<Date[]> work = HrAttDayTimeRanges.work(day, input.getSegments(), input.getRests());
        List<Date[]> leave = input.getApplies().stream().filter(apply -> Integer.valueOf(1).equals(apply.getApplyType()))
                .flatMap(apply -> HrAttDayNodeCoverComposer.applyRanges(input, apply).stream()).toList();
        return !work.isEmpty() && HrAttDayTimeRanges.subtract(work, leave).isEmpty() ? 0 : 1;
    }

    /**
     * 判断需卡节点是否有有效打卡或补卡证据。
     *
     * @param node 节点计算结果或导入日节点
     * @return 是否有可计入出勤的打卡
     */
    static boolean hasAttendancePunch(HrAttDayNode node) {
        return HrAttPunchFactMatcher.requiresPunch(node) && node.getActualTime() != null && node.getEvidenceId() != null
                && (Integer.valueOf(2).equals(node.getEvidenceType()) || Integer.valueOf(3).equals(node.getEvidenceType()))
                && !HrAttNodeResultEnum.MISSING.getCode().equals(node.getNodeResult());
    }

    /**
     * 非工作日仅计有效加班，存在需打卡点位时至少命中一张。
     *
     * @param overtimeNodes 非工作日的加班候选节点
     * @param hasOvertime   是否有正数有效加班时长
     * @return 是否计入实际出勤日，0否1是
     */
    static int overtimeAttendanceFlag(List<HrAttDayNode> overtimeNodes, boolean hasOvertime) {
        if (!hasOvertime) {
            return 0;
        }
        return overtimeNodes.stream().noneMatch(HrAttPunchFactMatcher::requiresPunch)
                || overtimeNodes.stream().anyMatch(HrAttDayCalculator::hasAttendancePunch) ? 1 : 0;
    }

    /**
     * 汇总出勤分钟。
     *
     * <p>普通班次按段配对，相邻两段的中间卡均关闭时使用外侧卡配对。
     * 有申请覆盖时沿用时序配对。实际在岗区间与工作时段取交集，再扣除申请覆盖。</p>
     *
     * @param input    原班次工作、休息时段与业务日期
     * @param nodes    当日节点
     * @param composed 节点组装结果；无覆盖计算时传 {@code null}
     * @return 出勤分钟
     */
    private static int attendanceMinutes(HrAttDayCalcInput input, List<HrAttDayNode> nodes,
                                         HrAttDayNodeComposeResult composed) {
        List<Date[]> attendance = new ArrayList<>();
        Map<Integer, Date> onByPair = new HashMap<>();
        Date open = null;
        boolean split = composed != null && !composed.getCoveredIntervals().isEmpty();
        Map<Integer, Integer> mergedPairs = split ? Map.of() : attendancePairs(input.getSegments());
        for (HrAttDayNode node : nodes) {
            if (Integer.valueOf(1).equals(node.getExemptFlag()) || !Integer.valueOf(1).equals(node.getNodeScene())) {
                continue;
            }
            Integer pair = node.getWorkPairNo();
            if (pair != null && !split) {
                pair = mergedPairs.getOrDefault(pair, pair);
            }
            if (Integer.valueOf(1).equals(node.getNodeDirection())) {
                if (split) {
                    open = node.getActualTime();
                } else if (pair != null) {
                    onByPair.put(pair, node.getActualTime());
                }
            } else {
                Date start = split ? open : onByPair.remove(pair);
                if (start != null && node.getActualTime() != null && node.getActualTime().after(start)) {
                    attendance.add(new Date[]{start, node.getActualTime()});
                }
                open = null;
            }
        }
        if (composed == null) {
            return HrAttDayTimeRanges.minutes(attendance);
        }
        int offset = nodes.stream()
                .filter(HrAttPunchFactMatcher::requiresPunch)
                .filter(node -> Integer.valueOf(1).equals(node.getNodeSource()) && Integer.valueOf(2).equals(node.getNodeDirection()))
                .filter(node -> node.getScheduledTime() != null && node.getShiftScheduledTime() != null)
                .max(Comparator.comparing(HrAttDayNode::getShiftScheduledTime))
                .map(node -> (int) ((node.getScheduledTime().getTime() - node.getShiftScheduledTime().getTime()) / 60_000L))
                .orElse(0);
        List<Date[]> work = offset == 0 ? composed.getWorkIntervals()
                : HrAttDayTimeRanges.work(input.getContext().getBusinessDate(), input.getSegments(), input.getRests(), offset);
        List<Date[]> inWork = HrAttDayTimeRanges.intersect(attendance, work);
        return HrAttDayTimeRanges.minutes(HrAttDayTimeRanges.subtract(inWork, composed.getCoveredIntervals()));
    }

    /**
     * 仅合并相邻两段都关闭了中间打卡的边界，保留仍需打卡的分段边界。
     */
    private static Map<Integer, Integer> attendancePairs(List<HrAttShiftSegment> segments) {
        if (segments.size() < 2) {
            return Map.of();
        }
        // 与节点 workPairNo 的分配顺序一致，编号从 1 开始。
        List<HrAttShiftSegment> ordered = segments.stream()
                .sorted(Comparator.comparing(HrAttShiftSegment::getSegmentNo, Comparator.nullsLast(Integer::compareTo)))
                .toList();
        Map<Integer, Integer> pairs = new HashMap<>();
        int firstPair = 1;
        for (int i = 1; i < ordered.size(); i++) {
            HrAttShiftSegment previous = ordered.get(i - 1);
            HrAttShiftSegment current = ordered.get(i);
            if (!Integer.valueOf(1).equals(previous.getOffPunchFlag()) && !Integer.valueOf(1).equals(current.getOnPunchFlag())) {
                pairs.put(i + 1, firstPair);
            } else {
                firstPair = i + 1;
            }
        }
        return pairs;
    }

    /**
     * 汇总加班分钟。按打卡口径的加班统一经 {@link #overtimePunchMinutes} 取
     * 「实际打卡区间」与「当日可计区间」的交集：休息日、节假日取加班节点卡，
     * 新口径（提交时已固化可计区间）的工作日取正常班次上下班卡。
     */
    private static int overtimeMinutes(HrAttDayCalcInput input, List<HrAttDayNode> nodes) {
        return input.getOvertimes().stream()
                .mapToInt(item -> overtimeMinutes(input, nodes, item))
                .reduce(0, Math::addExact);
    }

    /**
     * 单张加班单在当前业务日的有效加班分钟，日结果汇总与日结结算共用同一计算。
     *
     * @param input 已装载的规则、申请与事实
     * @param nodes 当日节点
     * @param apply 待计算的加班申请
     * @return 该申请当日的有效加班分钟；不属于当日选中的加班时为0
     */
    static int overtimeMinutes(HrAttDayCalcInput input, List<HrAttDayNode> nodes, HrAttApply apply) {
        return input.getOvertimes().stream()
                .filter(item -> Objects.equals(item.getApplyId(), apply.getId()))
                .mapToInt(item -> overtimeMinutes(input, nodes, item))
                .reduce(0, Math::addExact);
    }

    private static int overtimeMinutes(HrAttDayCalcInput input, List<HrAttDayNode> nodes, HrAttOvertime item) {
        String businessDate = HrAttBusinessDate.of(input.getContext().getBusinessDate()).toString();
        boolean overtimeDay = HrAttDayNodeCoverComposer.requiresOvertimeNodes(input.getContext());
        HrAttApply selected = overtimeDay ? HrAttDayNodeCoverComposer.overtimeApply(input) : null;
        if (overtimeDay && (selected == null || !Objects.equals(selected.getId(), item.getApplyId()))) {
            return 0;
        }
        HrAttOvertimeSettlementSnapshotDto snapshot = HrAttOvertimeSettlementSupport.read(item.getSettlementSnapshot());
        HrAttOvertimeSettlementDayDto day = snapshot == null ? null : snapshot.getDays().stream()
                .filter(value -> businessDate.equals(value.getBizDate())).findFirst().orElse(null);
        if (snapshot != null && day == null) {
            return 0;
        }
        Integer approved = day == null ? item.getValidMinutes() : day.getValidMinutes();
        if (approved == null) {
            return 0;
        }
        Integer calcType = HrAttDayNodeCoverComposer.overtimeCalcType(item, day,
                input.getContext().getDayRule() == null ? null : input.getContext().getDayRule().getDateType());
        // 按申请时长，以及上线前未固化可计区间的工作日历史单据，沿用已核准分钟，不追溯倒扣。
        if (HrAttOvertimeCalcTypeEnum.APPLY.getCode().equals(calcType)
                || !overtimeDay && !HrAttApplyOvertimeService.usesActualSettlement(item, day)) {
            return approved;
        }
        HrAttApply apply = overtimeDay ? selected
                : input.getApplies().stream()
                .filter(candidate -> Objects.equals(candidate.getId(), item.getApplyId())).findFirst().orElse(null);
        // 工作日没有正常班次节点（无班次或无需打卡）时无卡可取交集，沿用申请时长。
        if (!overtimeDay && (apply == null || !hasShiftNodes(nodes))) {
            return approved;
        }
        return overtimePunchMinutes(input, nodes, apply, day, approved,
                HrAttOvertimeCalcTypeEnum.PUNCH.getCode().equals(calcType));
    }

    /** 交集或打卡时长都须配齐两张有效卡，沿用快照中的扣休和取整规则。 */
    private static int overtimePunchMinutes(HrAttDayCalcInput input, List<HrAttDayNode> nodes,
                                             HrAttApply apply, HrAttOvertimeSettlementDayDto day, int approved,
                                             boolean punchOnly) {
        Date[] range = HrAttDayNodeCoverComposer.overtimeRange(input, apply);
        if (range == null) {
            return 0;
        }
        // 休息日、节假日取加班节点卡；工作日取正常班次最早上班卡与最晚下班卡，缺任一张交集为0。
        boolean overtimeDay = HrAttDayNodeCoverComposer.requiresOvertimeNodes(input.getContext());
        Date on = overtimeDay ? overtimeActualTime(nodes, 1, range[0]) : workdayPunchTime(nodes, 1);
        Date off = overtimeDay ? overtimeActualTime(nodes, 2, range[1]) : workdayPunchTime(nodes, 2);
        if (on == null || off == null || !off.after(on)) {
            return 0;
        }
        // 旧快照没有扣休区间和取整规则，按当日申请边界计算，且不超过已核准分钟。
        boolean hasRule = day != null && day.getEligiblePunchRanges() != null;
        List<Date[]> punched = List.<Date[]>of(new Date[]{on, off});
        int minutes;
        if (punchOnly) {
            minutes = HrAttDayTimeRanges.minutes(day != null && day.getPunchRestRanges() != null
                    ? HrAttDayTimeRanges.subtract(punched, day.getPunchRestRanges()) : punched);
        } else {
            List<Date[]> eligible = hasRule ? day.getEligiblePunchRanges() : List.<Date[]>of(range);
            minutes = HrAttDayTimeRanges.minutes(HrAttDayTimeRanges.intersect(punched, eligible));
        }
        if (hasRule && minutes > 0) {
            if (day.getPunchMinimumMinutes() != null && minutes < day.getPunchMinimumMinutes()) {
                return 0;
            }
            minutes = HrAttOvertimeSettlementSupport.roundValidMinutes(
                    minutes, day.getDurationUnit(), day.getDayMinutes(), day.getPunchRoundMode());
        }
        // 新快照在落账时按当前周期余量复核，提交时预占的数量不限制本次实际分钟。
        return hasRule ? minutes : Math.min(minutes, approved);
    }

    /** 按方向取有效加班卡，兼容仍带计划时间的旧节点。 */
    private static Date overtimeActualTime(List<HrAttDayNode> nodes, int direction, Date scheduled) {
        return nodes.stream().filter(node -> Integer.valueOf(2).equals(node.getNodeScene())
                        && Integer.valueOf(direction).equals(node.getNodeDirection())
                        && (node.getScheduledTime() == null || node.getScheduledTime().getTime() == scheduled.getTime())
                        && hasAttendancePunch(node))
                .map(HrAttDayNode::getActualTime).findFirst().orElse(null);
    }

    /** 工作日是否存在正常班次（场景1）节点；无班次或无需打卡时为 false，无从取交集。 */
    static boolean hasShiftNodes(List<HrAttDayNode> nodes) {
        return nodes.stream().anyMatch(node -> HrAttDayNodeComposer.isValid(node)
                && Integer.valueOf(1).equals(node.getNodeScene()));
    }

    /**
     * 工作日正常班次节点的有效打卡时间：上班取最早、下班取最晚。
     *
     * @param nodes     当日节点
     * @param direction 节点方向：1上班 2下班
     * @return 实际打卡时间；无有效打卡时为空
     */
    static Date workdayPunchTime(List<HrAttDayNode> nodes, int direction) {
        Comparator<Date> order = direction == 1 ? Comparator.naturalOrder() : Comparator.reverseOrder();
        return nodes.stream()
                .filter(node -> HrAttDayNodeComposer.isValid(node) && Integer.valueOf(1).equals(node.getNodeScene())
                        && Integer.valueOf(direction).equals(node.getNodeDirection()) && hasAttendancePunch(node))
                .map(HrAttDayNode::getActualTime).min(order).orElse(null);
    }

}
