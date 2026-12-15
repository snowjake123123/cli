package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttLeaveCover;
import com.huake.erp.hr.entity.attendance.HrAttOvertime;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.entity.attendance.HrAttTravelSegment;
import com.huake.erp.hr.enums.attendance.HrAttApplyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttExemptTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttNodeSourceEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeCalcTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttSourceEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttDayCalcInput;
import com.huake.erp.hr.service.attendance.internal.result.HrAttDayNodeComposeResult;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementDayDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementSnapshotDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.security.model.SimpleUserInfo;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 员工业务日节点申请覆盖组装器。
 *
 * <p>在基础班次节点之上叠加已通过的请假、外出、出差、加班四类申请，做边界切分、
 * 豁免标记与同分钟同方向合并，并汇总申请时长指标。</p>
 *
 * <p>本类为纯内存计算，不读数据库、不匹配打卡事实。外出统计分钟按自然申请区间逐日累计，
 * 请假和出差分钟仍按工作时段交集累计；加班分钟依赖打卡事实，不在此计算。</p>
 *
 * <p>处理顺序：</p>
 * <ol>
 *     <li>按班次段还原当日有效工作时段；</li>
 *     <li>完整覆盖保留有效免卡点位；单端覆盖留存无效原点位并生成有效边界，中途覆盖按开关拆点；</li>
 *     <li>部分覆盖的原节点失效清结果，所有基础点位保留稳定身份；</li>
 *     <li>仅休息日、节假日加班申请追加开始、结束两个加班节点；</li>
 *     <li>按「方向 + 计划时间（精确到分钟）」合并，每组只出一个节点；</li>
 *     <li>按计划时间、方向、场景稳定排序后重新编号，并重算 node_key。</li>
 * </ol>
 *
 * @author lwk
 * @since 2026-10-12
 */
public final class HrAttDayNodeCoverComposer {

    /**
     * 合并分组键中的时间部分格式。
     */
    private static final DateTimeFormatter MINUTE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private static final long MILLIS_PER_MINUTE = 60_000L;

    private HrAttDayNodeCoverComposer() {
    }

    /**
     * 在基础节点之上叠加申请覆盖。
     *
     * @param context    已装配的员工业务日上下文
     * @param user       当前用户
     * @param baseNodes  基础班次节点
     * @param applies    指定业务区间内的已通过申请，可为空
     * @param segments   当日班次时段
     * @param createTime 本次计算生成节点的创建时间
     * @return 组装结果，含最终节点与请假/外出/出差分钟
     */
    public static HrAttDayNodeComposeResult compose(HrAttPunchDayContext context, SimpleUserInfo user,
                                                    List<HrAttDayNode> baseNodes, List<HrAttApply> applies,
                                                    List<HrAttShiftSegment> segments, Date createTime) {
        HrAttDayCalcInput input = new HrAttDayCalcInput();
        input.setContext(context);
        input.setUser(user);
        input.setSegments(segments == null ? List.of() : segments);
        input.setApplies(applies == null ? List.of() : applies);
        return compose(input, baseNodes, createTime);
    }

    /**
     * 使用完整计算输入叠加申请，包括扣休区间和固化请假覆盖。
     *
     * @param input     已装配的规则与事实
     * @param baseNodes 基础节点
     * @param now       计算时间
     * @return 节点及申请分钟
     */
    public static HrAttDayNodeComposeResult compose(HrAttDayCalcInput input, List<HrAttDayNode> baseNodes, Date now) {
        HrAttDayNodeComposeResult result = new HrAttDayNodeComposeResult();
        HrAttPunchDayContext context = input.getContext();
        if (context == null || context.getBusinessDate() == null) {
            return result;
        }
        boolean restDay = requiresOvertimeNodes(context);
        List<HrAttDayNode> base = restDay || baseNodes == null ? List.of() : baseNodes;
        // 原始基础点位保留班次身份；候选节点单独复制，避免申请推移修改原始点位。
        List<HrAttDayNode> candidates = base.stream()
                .map(node -> BeanUtil.copyProperties(node, HrAttDayNode.class))
                .collect(Collectors.toCollection(ArrayList::new));
        List<Date[]> work = restDay ? List.of() : workIntervals(context.getBusinessDate(), input.getSegments());
        List<Date[]> effective = restDay ? List.of()
                : HrAttDayTimeRanges.work(context.getBusinessDate(), input.getSegments(), input.getRests());
        result.setWorkIntervals(effective);
        Map<Integer, List<Date[]>> rangesByType = new HashMap<>();
        Date[] businessDay = new Date[]{context.getBusinessDate(), HrAttBusinessDate.offsetDays(context.getBusinessDate(), 1)};
        if (context.getGroup() == null) {
            // 无考勤组时不构造节点，外出统计仍按申请自然时长归入对应业务日。
            for (HrAttApply apply : input.getApplies()) {
                if (HrAttApplyTypeEnum.OUT.getCode().equals(apply.getApplyType())
                        && apply.getStartTime() != null && apply.getEndTime() != null
                        && apply.getEndTime().after(apply.getStartTime())) {
                    List<Date[]> metricRanges = HrAttDayTimeRanges.intersect(applyRanges(input, apply),
                            List.<Date[]>of(businessDay));
                    rangesByType.computeIfAbsent(apply.getApplyType(), key -> new ArrayList<>()).addAll(metricRanges);
                }
            }
            fillMinutes(result, rangesByType);
            return result;
        }
        boolean leaveNodesComposed = false;
        for (HrAttApply apply : input.getApplies()) {
            if (apply.getStartTime() == null || apply.getEndTime() == null
                    || !apply.getEndTime().after(apply.getStartTime())) {
                continue;
            }
            if (HrAttApplyTypeEnum.OVERTIME.getCode().equals(apply.getApplyType())) {
                continue;
            }
            HrAttExemptTypeEnum type = exemptTypeOf(apply.getApplyType());
            if (type == null) {
                continue;
            }
            List<Date[]> ranges = applyRanges(input, apply);
            List<Date[]> counted = HrAttDayTimeRanges.intersect(ranges, effective);
            List<Date[]> metricRanges = HrAttApplyTypeEnum.OUT.getCode().equals(apply.getApplyType())
                    ? HrAttDayTimeRanges.intersect(ranges, List.<Date[]>of(businessDay)) : counted;
            rangesByType.computeIfAbsent(apply.getApplyType(), key -> new ArrayList<>()).addAll(metricRanges);
            result.getCoveredIntervals().addAll(counted);
            if (type == HrAttExemptTypeEnum.LEAVE_COVER) {
                if (!leaveNodesComposed) {
                    // 节点按申请连续起止拆点；扣休后的冻结分段仅用于计时，不能把午休拆成返岗/离岗。
                    // 相接或重叠的多张请假仍先合并，避免先后推移产生虚假边界。
                    List<Date[]> leaveRanges = input.getApplies().stream()
                            .filter(item -> HrAttApplyTypeEnum.LEAVE.getCode().equals(item.getApplyType()))
                            .filter(item -> item.getStartTime() != null && item.getEndTime() != null
                                    && item.getEndTime().after(item.getStartTime()))
                            .map(item -> new Date[]{item.getStartTime(), item.getEndTime()}).toList();
                    applyCover(input, candidates, base, work, HrAttDayTimeRanges.union(leaveRanges), type);
                    leaveNodesComposed = true;
                }
            } else {
                applyCover(input, candidates, base, work, ranges, type);
            }
        }
        maskCandidateCovers(input, candidates, work);
        fillMinutes(result, rangesByType);
        // 请假时长按提交时固化的覆盖分钟累计，不随班次调整而被改写。
        List<Long> leaveIds = input.getApplies().stream()
                .filter(apply -> HrAttApplyTypeEnum.LEAVE.getCode().equals(apply.getApplyType()))
                .map(HrAttApply::getId).toList();
        List<HrAttLeaveCover> frozen = input.getLeaveCovers().stream()
                .filter(cover -> leaveIds.contains(cover.getApplyId()))
                .filter(cover -> cover.getBizDate() != null
                        && Objects.equals(HrAttBusinessDate.of(cover.getBizDate()),
                        HrAttBusinessDate.of(context.getBusinessDate()))).toList();
        if (!frozen.isEmpty()) {
            result.setLeaveMinutes(frozen.stream().mapToInt(cover -> cover.getMinutes() == null ? 0 : cover.getMinutes()).sum());
        }
        if (restDay) {
            appendOvertimeNodes(candidates, input, now);
        }
        result.setNodes(merge(candidates));
        return result;
    }

    private static void maskCandidateCovers(HrAttDayCalcInput input, List<HrAttDayNode> nodes, List<Date[]> work) {
        for (HrAttApply apply : input.getApplies()) {
            if (apply.getStartTime() == null || apply.getEndTime() == null
                    || !apply.getEndTime().after(apply.getStartTime())) {
                continue;
            }
            HrAttExemptTypeEnum type = exemptTypeOf(apply.getApplyType());
            if (type == null || punchMode(input.getContext().getGroup(), type) == 2
                    && type != HrAttExemptTypeEnum.LEAVE_COVER) {
                continue;
            }
            // 出差按行程覆盖。请假节点仍沿用申请起止，避免把扣休分段当作返岗。
            List<Date[]> ranges = type == HrAttExemptTypeEnum.TRAVEL_COVER ? applyRanges(input, apply)
                    : List.<Date[]>of(new Date[]{apply.getStartTime(), apply.getEndTime()});
            for (Date[] range : ranges) {
                for (Date[] interval : work) {
                    Date from = later(range[0], interval[0]);
                    Date to = earlier(range[1], interval[1]);
                    if (to.after(from)) {
                        markCoveredInactive(nodes, interval[0], interval[1], from, to);
                    }
                }
            }
        }
    }

    /**
     * 读取申请覆盖区间。出差取实际行程，请假计时及固定槽优先取冻结分段。
     *
     * @param input 已加载覆盖快照
     * @param apply 生效申请
     * @return 申请覆盖区间
     */
    static List<Date[]> applyRanges(HrAttDayCalcInput input, HrAttApply apply) {
        if (HrAttApplyTypeEnum.TRAVEL.getCode().equals(apply.getApplyType())) {
            List<HrAttTravelSegment> segments = input.getTravelSegmentsByApplyId().getOrDefault(apply.getId(), List.of());
            return travelRanges(segments);
        }
        List<Date[]> frozen = input.getLeaveCovers().stream()
                .filter(cover -> Objects.equals(cover.getApplyId(), apply.getId()))
                .map(cover -> new Date[]{cover.getStartTime(), cover.getEndTime()}).toList();
        return HrAttApplyTypeEnum.LEAVE.getCode().equals(apply.getApplyType()) && !frozen.isEmpty()
                ? frozen : List.<Date[]>of(new Date[]{apply.getStartTime(), apply.getEndTime()});
    }

    /**
     * 按业务时区还原行程的左闭右开半日区间，仅合并连续或重叠的行程。
     */
    private static List<Date[]> travelRanges(List<HrAttTravelSegment> segments) {
        List<Date[]> ranges = new ArrayList<>();
        for (HrAttTravelSegment segment : segments) {
            LocalDate startDay = HrAttBusinessDate.of(segment.getStartDate());
            LocalDate endDay = HrAttBusinessDate.of(segment.getEndDate());
            Integer startHalf = segment.getStartHalf();
            Integer endHalf = segment.getEndHalf();
            if (startDay == null || endDay == null || startHalf == null || startHalf < 1 || startHalf > 2
                    || endHalf == null || endHalf < 1 || endHalf > 2) {
                continue;
            }
            Date start = HrAttBusinessDate.toDate(startDay.atStartOfDay().plusHours((startHalf - 1) * 12L));
            Date end = HrAttBusinessDate.toDate(endDay.atStartOfDay().plusHours(endHalf * 12L));
            if (end.after(start)) {
                ranges.add(new Date[]{start, end});
            }
        }
        return HrAttDayTimeRanges.union(ranges);
    }

    /**
     * 按完整覆盖、单端覆盖、中途覆盖依次处理，三类申请采用相同的点位规则。
     */
    private static void applyCover(HrAttDayCalcInput input, List<HrAttDayNode> candidates,
                                   List<HrAttDayNode> base, List<Date[]> work, List<Date[]> ranges,
                                   HrAttExemptTypeEnum type) {
        HrAttGroup group = input.getContext().getGroup();
        int mode = punchMode(group, type);
        if (mode == 2 && type != HrAttExemptTypeEnum.LEAVE_COVER) {
            return;
        }
        List<Date[]> covers = HrAttDayTimeRanges.union(ranges);
        // 1. 扣除申请后没有剩余实际工作区间才算全天覆盖，不能仅凭两端节点被分别覆盖判定。
        List<Date[]> effectiveWork = HrAttDayTimeRanges.work(input.getContext().getBusinessDate(),
                input.getSegments(), input.getRests());
        if (!base.isEmpty() && !effectiveWork.isEmpty()
                && HrAttDayTimeRanges.subtract(effectiveWork, covers).isEmpty()) {
            candidates.stream().filter(node -> Integer.valueOf(1).equals(node.getNodeScene()))
                    .forEach(HrAttDayNodeComposer::invalidate);
            appendExemptBase(candidates, base, type);
            return;
        }
        // 2. 部分覆盖保留失效的基础点位，另生成有效边界点位。
        for (Date[] range : covers) {
            for (Date[] interval : work) {
                Date from = later(range[0], interval[0]);
                Date to = earlier(range[1], interval[1]);
                if (!to.after(from)) {
                    continue;
                }
                if (mode == 1) {
                    markCoveredInactive(candidates, interval[0], interval[1], from, to);
                } else {
                    transformInterval(input, candidates, base, interval, new Date[]{from, to}, type);
                }
            }
        }
    }

    private static void transformInterval(HrAttDayCalcInput input, List<HrAttDayNode> candidates,
                                          List<HrAttDayNode> base, Date[] work, Date[] range,
                                          HrAttExemptTypeEnum type) {
        List<HrAttDayNode> originals = base.stream().filter(node -> belongsToWork(node, work)).toList();
        List<HrAttDayNode> current = originals.stream().map(original -> candidates.stream()
                .filter(HrAttDayNodeComposer::isValid)
                .filter(node -> Objects.equals(node.getSegmentNo(), original.getSegmentNo())
                        && Objects.equals(node.getNodeDirection(), original.getNodeDirection()) && belongsToWork(node, work))
                .findFirst().orElse(null)).filter(Objects::nonNull).toList();
        if ((!range[0].after(work[0]) && !range[1].before(work[1]))
                || originals.size() > 1 && originals.stream().allMatch(node -> coversNode(node, range))) {
            // 多段班次仅其中一段被完整覆盖，也保留该段点位为无需打卡。
            candidates.stream().filter(node -> Integer.valueOf(1).equals(node.getNodeScene()) && belongsToWork(node, work))
                    .forEach(HrAttDayNodeComposer::invalidate);
            appendExemptBase(candidates, originals, type);
            return;
        }
        if (!current.isEmpty() && current.stream().allMatch(node -> Integer.valueOf(1).equals(node.getExemptFlag()))) {
            // 已被完整覆盖的点位不因后续局部申请再次推移或拆出额外边界。
            return;
        }
        HrAttShiftSegment segment = segmentOfWork(input, work);
        boolean shifted = false;
        for (HrAttDayNode node : current) {
            if (Integer.valueOf(1).equals(node.getExemptFlag()) || !coversNode(node, range)) {
                continue;
            }
            Date target = Integer.valueOf(1).equals(node.getNodeDirection()) ? range[1] : range[0];
            HrAttDayNode moved = boundaryNode(input, segment,
                    node.getNodeDirection(), target, type, node.getCreateTime());
            moved.setSeqNo(node.getSeqNo());
            moved.setShiftScheduledTime(node.getShiftScheduledTime());
            moved.setSegmentNo(node.getSegmentNo());
            moved.setWorkPairNo(node.getWorkPairNo());
            HrAttDayNodeComposer.invalidate(node);
            candidates.add(moved);
            shifted = true;
        }
        // 只有两个端点都严格位于时段内部时，中途开关才决定拆点。
        if (!shifted && range[0].after(work[0]) && range[1].before(work[1])
                && middleEnabled(input.getContext().getGroup(), type)) {
            candidates.add(boundaryNode(input, segment, 2, range[0], type, new Date()));
            candidates.add(boundaryNode(input, segment, 1, range[1], type, new Date()));
        }
    }

    /**
     * 从实际切分的工作区间还原来源班次段，不按节点时间距离或展示序号猜测。
     *
     * @param input 当日班次配置
     * @param work 本次申请切分的班次区间，含跨日日期
     * @return 区间对应的班次段
     */
    private static HrAttShiftSegment segmentOfWork(HrAttDayCalcInput input, Date[] work) {
        Date day = input.getContext().getBusinessDate();
        return input.getSegments().stream().filter(segment -> segment.getOnTime() != null && segment.getOffTime() != null)
                .filter(segment -> Objects.equals(work[0], combine(day, segment.getOnTime(), false))
                        && Objects.equals(work[1], combine(day, segment.getOffTime(),
                        Integer.valueOf(1).equals(segment.getOffNextDayFlag()))))
                .findFirst().orElseThrow(() -> new IllegalStateException("申请节点缺少来源班次段"));
    }

    private static boolean belongsToWork(HrAttDayNode node, Date[] work) {
        Date time = node.getScheduledTime();
        return time != null && (Integer.valueOf(1).equals(node.getNodeDirection())
                ? !time.before(work[0]) && time.before(work[1])
                : time.after(work[0]) && !time.after(work[1]));
    }

    /**
     * 按上班左闭右开、下班左开右闭判断原始点位是否被覆盖。
     *
     * @param node  计划点位
     * @param range 申请区间
     * @return 是否覆盖
     */
    static boolean coversNode(HrAttDayNode node, Date[] range) {
        Date time = node.getScheduledTime();
        return time != null && (Integer.valueOf(1).equals(node.getNodeDirection())
                ? !time.before(range[0]) && time.before(range[1])
                : time.after(range[0]) && !time.after(range[1]));
    }

    private static void exempt(HrAttDayNode node, HrAttExemptTypeEnum type) {
        node.setValidFlag(1);
        HrAttDayNodeComposer.clearResult(node);
        node.setExemptFlag(1);
        if (node.getExemptType() == null) {
            node.setExemptType(type.getCode());
        }
    }

    /**
     * 完整覆盖恢复原始基础点位，避免先处理的局部申请改变免卡点位的时间。
     *
     * @param candidates 当前候选点位
     * @param base       需要保留的基础点位
     * @param type       豁免类型
     */
    private static void appendExemptBase(List<HrAttDayNode> candidates, List<HrAttDayNode> base,
                                         HrAttExemptTypeEnum type) {
        for (HrAttDayNode original : base) {
            HrAttDayNode node = BeanUtil.copyProperties(original, HrAttDayNode.class);
            exempt(node, type);
            candidates.add(node);
        }
    }

    /**
     * 仅休息日和节假日生成专用加班打卡点位。
     *
     * @param context 当前业务日规则
     * @return 是否需要加班点位
     */
    public static boolean requiresOvertimeNodes(HrAttPunchDayContext context) {
        Integer dateType = context == null || context.getDayRule() == null ? null : context.getDayRule().getDateType();
        return Integer.valueOf(2).equals(dateType) || Integer.valueOf(3).equals(dateType);
    }

    private static int punchMode(HrAttGroup group, HrAttExemptTypeEnum type) {
        Integer mode = type == HrAttExemptTypeEnum.LEAVE_COVER ? group.getLeavePunchMode()
                : type == HrAttExemptTypeEnum.OUT_COVER ? group.getOutPunchMode() : group.getTravelPunchMode();
        // 旧配置缺省沿用边界需打卡方式。
        return mode == null ? 3 : mode;
    }

    private static boolean middleEnabled(HrAttGroup group, HrAttExemptTypeEnum type) {
        return type == HrAttExemptTypeEnum.TRAVEL_COVER
                || !Integer.valueOf(0).equals(type == HrAttExemptTypeEnum.LEAVE_COVER
                ? group.getLeaveMidShiftFlag() : group.getOutMidShiftFlag());
    }

    /**
     * 按班次段还原当日有效工作时段。
     *
     * @param businessDate 业务日
     * @param segments     班次时段
     * @return 工作时段区间列表，按开始时间升序
     */
    private static List<Date[]> workIntervals(Date businessDate, List<HrAttShiftSegment> segments) {
        List<Date[]> intervals = new ArrayList<>();
        if (businessDate == null || CollUtil.isEmpty(segments)) {
            return intervals;
        }
        for (HrAttShiftSegment segment : segments) {
            if (segment.getOnTime() == null || segment.getOffTime() == null) {
                continue;
            }
            Date from = combine(businessDate, segment.getOnTime(), false);
            Date to = combine(businessDate, segment.getOffTime(),
                    Integer.valueOf(1).equals(segment.getOffNextDayFlag()));
            if (to.after(from)) {
                intervals.add(new Date[]{from, to});
            }
        }
        intervals.sort(Comparator.comparing(item -> item[0]));
        return intervals;
    }

    /**
     * 部分覆盖使原点位失效留存；全覆盖豁免点位保持有效。
     *
     * <p>用裁剪后的区间而不是申请原始区间：申请可能整段落在工作时间之外，
     * 此时不应影响任何节点。</p>
     *
     * <p>按方向区分时段归属，避免跨段时误伤：上班节点时刻等于本时段结束时间时，
     * 它属于下一时段的起点（返岗要打卡），不应被本时段的覆盖豁免；
     * 下班节点时刻等于本时段开始时间时同理。</p>
     *
     * @param base      基础节点
     * @param workStart 本时段开始时间
     * @param workEnd   本时段结束时间
     * @param from      裁剪后区间开始
     * @param to        裁剪后区间结束
     */
    private static void markCoveredInactive(List<HrAttDayNode> base, Date workStart, Date workEnd,
                                            Date from, Date to) {
        for (HrAttDayNode node : base) {
            Date scheduled = node.getScheduledTime();
            if (!HrAttDayNodeComposer.isValid(node) || Integer.valueOf(1).equals(node.getExemptFlag())
                    || !Integer.valueOf(1).equals(node.getNodeScene())
                    || scheduled == null || scheduled.before(from) || scheduled.after(to)) {
                continue;
            }
            boolean onNode = Integer.valueOf(1).equals(node.getNodeDirection());
            // 左闭右开：返岗上班卡位于覆盖结束点、离岗下班卡位于开始点，均仍需打卡。
            if (onNode && scheduled.equals(to) || !onNode && scheduled.equals(from)) {
                continue;
            }
            if (onNode ? !scheduled.before(workEnd) : !scheduled.after(workStart)) {
                continue;
            }
            HrAttDayNodeComposer.invalidate(node);
        }
    }

    /**
     * 为已通过的加班申请追加开始、结束两个加班节点。
     *
     * <p>按申请时长计算时，两个加班节点均标记为免卡。</p>
     *
     * @param candidates 候选节点集合
     * @param input      当日计算输入
     * @param createTime 节点创建时间
     */
    private static void appendOvertimeNodes(List<HrAttDayNode> candidates, HrAttDayCalcInput input,
                                            Date createTime) {
        HrAttPunchDayContext context = input.getContext();
        HrAttApply apply = overtimeApply(input);
        boolean exempt = context.getOwner() == null || !Boolean.TRUE.equals(context.getOwner().getNeedPunch())
                || apply == null || overtimeUsesApplicationDuration(input, apply);
        candidates.add(overtimeNode(context, input.getUser(), 1, createTime, exempt));
        candidates.add(overtimeNode(context, input.getUser(), 2, createTime, exempt));
    }

    /** 每日一对节点，历史有多张获批申请时沿用最早开始的一张。 */
    static HrAttApply overtimeApply(HrAttDayCalcInput input) {
        return input.getApplies().stream()
                .filter(apply -> HrAttApplyTypeEnum.OVERTIME.getCode().equals(apply.getApplyType()))
                .filter(apply -> overtimeRange(input, apply) != null)
                .min(Comparator.comparing(HrAttApply::getStartTime)
                        .thenComparing(HrAttApply::getId, Comparator.nullsLast(Long::compareTo))).orElse(null);
    }

    /** 获取当前业务日的加班节点边界，生成节点与汇总打卡时长共用。 */
    static Date[] overtimeRange(HrAttDayCalcInput input, HrAttApply apply) {
        if (apply.getStartTime() == null || apply.getEndTime() == null) {
            return null;
        }
        HrAttPunchDayContext context = input.getContext();
        Date day = context.getBusinessDate();
        Date end = HrAttBusinessDate.startOfNextDay(HrAttBusinessDate.of(day));
        Date from = later(apply.getStartTime(), day);
        Date to = earlier(apply.getEndTime(), end);
        return to.after(from) ? new Date[]{from, to} : null;
    }

    private static boolean overtimeUsesApplicationDuration(HrAttDayCalcInput input, HrAttApply apply) {
        HrAttOvertime overtime = input.getOvertimes().stream()
                .filter(item -> Objects.equals(item.getApplyId(), apply.getId()))
                .findFirst().orElse(null);
        if (overtime == null) {
            return false;
        }
        HrAttPunchDayContext context = input.getContext();
        Integer dateType = context.getDayRule().getDateType();
        HrAttOvertimeSettlementSnapshotDto snapshot = HrAttOvertimeSettlementSupport.read(overtime.getSettlementSnapshot());
        if (snapshot != null) {
            String bizDate = HrAttBusinessDate.of(context.getBusinessDate()).toString();
            HrAttOvertimeSettlementDayDto day = snapshot.getDays().stream()
                    .filter(item -> bizDate.equals(item.getBizDate()))
                    .findFirst().orElse(null);
            if (day == null) {
                return false;
            }
            return HrAttOvertimeCalcTypeEnum.APPLY.getCode().equals(overtimeCalcType(overtime, day, dateType));
        }
        return HrAttOvertimeCalcTypeEnum.APPLY.getCode().equals(overtimeCalcType(overtime, null, dateType));
    }

    /** 旧申请只有首日计算方式，逐日快照缺值时只允许同日期类型沿用。 */
    static Integer overtimeCalcType(HrAttOvertime overtime, HrAttOvertimeSettlementDayDto day, Integer dateType) {
        if (day != null && day.getCalcType() != null) {
            return day.getCalcType();
        }
        Integer ruleDateType = day == null ? dateType : day.getDateType();
        return Objects.equals(overtime.getOvertimeDateType(), ruleDateType) ? overtime.getCalcType() : null;
    }

    /**
     * 构造加班节点。
     *
     * @param context    内核上下文
     * @param user       当前用户
     * @param direction  节点方向：1上班 2下班
     * @param createTime 节点创建时间
     * @param exempt     是否为免卡展示节点
     * @return 加班节点
     */
    private static HrAttDayNode overtimeNode(HrAttPunchDayContext context, SimpleUserInfo user,
                                             int direction, Date createTime, boolean exempt) {
        HrAttDayNode node = baseNode(context, user, direction, null, createTime);
        node.setNodeScene(2);
        node.setNodeSource(HrAttNodeSourceEnum.OVERTIME_APPLY.getCode());
        node.setNodeName(direction == 1 ? "上班" : "下班");
        node.setExemptFlag(exempt ? 1 : 0);
        if (exempt) {
            node.setExemptType(HrAttExemptTypeEnum.NO_PUNCH_DAY.getCode());
        } else {
            LocalDate day = HrAttBusinessDate.of(context.getBusinessDate());
            node.setWindowStart(HrAttBusinessDate.startOfDay(day));
            node.setWindowEnd(new Date(HrAttBusinessDate.startOfNextDay(day).getTime() - 1000));
        }
        return node;
    }

    /**
     * 构造申请边界节点。
     *
     * @param input      已加载业务日、用户与班次段的计算输入
     * @param segment    申请切分来源班次段
     * @param direction  节点方向：1上班 2下班
     * @param scheduled  计划时间
     * @param exemptType 豁免类型
     * @param createTime 节点创建时间
     * @return 需要打卡的申请边界节点
     */
    private static HrAttDayNode boundaryNode(HrAttDayCalcInput input, HrAttShiftSegment segment,
                                             int direction, Date scheduled,
                                             HrAttExemptTypeEnum exemptType, Date createTime) {
        HrAttPunchDayContext context = input.getContext();
        HrAttDayNode node = baseNode(context, input.getUser(), direction, scheduled, createTime);
        node.setNodeSource(nodeSourceOf(exemptType).getCode());
        node.setNodeName(Integer.valueOf(1).equals(direction) ? "上班" : "下班");
        node.setExemptFlag(0);
        HrAttGroup group = context.getGroup();
        boolean on = direction == 1;
        Integer tolerance = boundaryTolerance(group, exemptType, on, false);
        Integer absent = boundaryTolerance(group, exemptType, on, true);
        node.setBoundaryToleranceMinutes(tolerance == null ? 0 : tolerance);
        node.setBoundaryAbsentMinutes(absent);
        // 窗口取所属班次段容差，以调整后的应打时间为基准；结果仍按上方申请阈值判定。
        node.setSegmentNo(segment.getSegmentNo());
        List<HrAttShiftSegment> ordered = input.getSegments().stream()
                .sorted(Comparator.comparing(HrAttShiftSegment::getSegmentNo)).toList();
        node.setWorkPairNo(ordered.indexOf(segment) + 1);
        node.setWindowStart(on ? DateUtil.offsetMinute(scheduled, -zero(segment.getOnEarlyMinutes()))
                : combine(context.getBusinessDate(), segment.getOnTime(), false));
        node.setWindowEnd(DateUtil.offsetMinute(scheduled,
                zero(on ? segment.getOnAbsentMinutes() : segment.getOffDelayMinutes())));
        return node;
    }

    private static Integer boundaryTolerance(HrAttGroup group, HrAttExemptTypeEnum type,
                                             boolean on, boolean absent) {
        if (type == HrAttExemptTypeEnum.LEAVE_COVER) {
            return on ? absent ? group.getLeaveLateAbsentMinutes() : group.getLeaveLateMinutes()
                    : absent ? group.getLeaveEarlyAbsentMinutes() : group.getLeaveEarlyMinutes();
        }
        if (type == HrAttExemptTypeEnum.OUT_COVER) {
            return on ? absent ? group.getOutLateAbsentMinutes() : group.getOutLateMinutes()
                    : absent ? group.getOutEarlyAbsentMinutes() : group.getOutEarlyMinutes();
        }
        return on ? absent ? group.getTravelLateAbsentMinutes() : group.getTravelLateMinutes()
                : absent ? group.getTravelEarlyAbsentMinutes() : group.getTravelEarlyMinutes();
    }

    /**
     * 构造申请边界节点的公共字段。
     *
     * @param context    内核上下文
     * @param user       当前用户
     * @param direction  节点方向
     * @param scheduled  计划时间
     * @param createTime 节点创建时间
     * @return 节点
     */
    private static HrAttDayNode baseNode(HrAttPunchDayContext context, SimpleUserInfo user,
                                         int direction, Date scheduled, Date createTime) {
        HrAttDayNode node = new HrAttDayNode();
        node.setUserId(user.getUserId());
        node.setGroupVersionId(context.getGroupVersionId());
        node.setEmployeeId(context.getOwner() == null ? null : context.getOwner().getEmployeeId());
        node.setAttendanceDate(context.getBusinessDate());
        node.setNodeDirection(direction);
        node.setNodeScene(1);
        node.setScheduledTime(scheduled);
        node.setWindowStart(scheduled);
        node.setWindowEnd(scheduled);
        node.setExemptFlag(0);
        node.setLateMinutes(0);
        node.setEarlyMinutes(0);
        node.setSource(HrAttSourceEnum.NATIVE.getCode());
        node.setCreateTime(createTime);
        node.setOrgId(user.getOrgId());
        node.setTenantId(user.getTenantId());
        return node;
    }

    /**
     * 按「方向 + 计划时间（精确到分钟）」合并候选节点。
     *
     * <p>合并后按计划时间、方向、场景稳定排序并重新编号，最后重算 node_key。</p>
     *
     * @param candidates 候选节点
     * @return 最终节点列表
     */
    private static List<HrAttDayNode> merge(List<HrAttDayNode> candidates) {
        Map<String, HrAttDayNode> grouped = new LinkedHashMap<>();
        for (HrAttDayNode node : candidates) {
            String key = groupKey(node);
            HrAttDayNode target = grouped.get(key);
            if (target == null) {
                grouped.put(key, node);
                continue;
            }
            // 有效计划优先于留存的无效记录，同一分钟同方向仍只有一个物理点位。
            if (HrAttDayNodeComposer.isValid(target) != HrAttDayNodeComposer.isValid(node)) {
                if (HrAttDayNodeComposer.isValid(node)) {
                    grouped.put(key, node);
                }
                continue;
            }
            mergeInto(target, node);
        }
        List<HrAttDayNode> merged = new ArrayList<>(grouped.values());
        merged.sort(HrAttDayNodeComposer.order());
        for (int i = 0; i < merged.size(); i++) {
            merged.get(i).setSeqNo(i + 1);
        }
        HrAttDayNodeComposer.assignNodeKeys(merged);
        return merged;
    }

    /**
     * 合并分组键：方向 + 计划时间精确到分钟。
     *
     * @param node 节点
     * @return 分组键
     */
    private static String groupKey(HrAttDayNode node) {
        if (HrAttDayNodeComposer.isUnscheduledOvertime(node)) {
            return HrAttDayNodeComposer.unscheduledOvertimeKey(node.getNodeDirection());
        }
        Date scheduled = node.getScheduledTime();
        if (node.getNodeDirection() == null || scheduled == null) {
            return "U:" + System.identityHashCode(node);
        }
        return node.getNodeDirection() + ":" + MINUTE_FORMAT.format(
                LocalDateTime.ofInstant(scheduled.toInstant(), HrAttBusinessDate.ZONE));
    }

    /**
     * 把来源节点并入目标节点。
     *
     * <p>口径说明：</p>
     * <ul>
     *     <li>豁免优先：任一来源豁免则整体豁免，节点结果由事实匹配阶段按无需打卡处理；</li>
     *     <li>班次节点优先保留 segmentNo/workPairNo/name/source，
     *         因为打卡窗口与出勤配对都以班次段为权威来源；</li>
     *     <li>窗口不取交集：申请边界是对「应在何时打卡」的修正，不改变班次段算出的打卡容差。
     *         豁免来源本身也不要求打卡，取交集会无意义地收窄真实班次的可打卡窗口。</li>
     * </ul>
     *
     * @param target 目标节点
     * @param other  来源节点
     */
    private static void mergeInto(HrAttDayNode target, HrAttDayNode other) {
        boolean ambiguous = target.isAmbiguousBasis() || other.isAmbiguousBasis()
                || target.getShiftScheduledTime() != null && other.getShiftScheduledTime() != null
                && !Objects.equals(target.getShiftScheduledTime(), other.getShiftScheduledTime())
                || target.getSegmentNo() != null && other.getSegmentNo() != null
                && !Objects.equals(target.getSegmentNo(), other.getSegmentNo());
        if (target.getShiftScheduledTime() == null && !ambiguous) {
            target.setShiftScheduledTime(other.getShiftScheduledTime());
        }
        if (Integer.valueOf(1).equals(other.getExemptFlag())) {
            target.setExemptFlag(1);
            if (target.getExemptType() == null) {
                target.setExemptType(other.getExemptType());
            }
        }
        target.setBoundaryToleranceMinutes(minimum(target.getBoundaryToleranceMinutes(), other.getBoundaryToleranceMinutes()));
        target.setBoundaryAbsentMinutes(minimum(target.getBoundaryAbsentMinutes(), other.getBoundaryAbsentMinutes()));
        boolean otherIsShift = isShiftNode(other);
        if (otherIsShift && !isShiftNode(target)) {
            target.setNodeSource(other.getNodeSource());
            target.setNodeName(other.getNodeName());
            target.setSegmentNo(other.getSegmentNo());
            target.setWorkPairNo(other.getWorkPairNo());
        }
        if (target.getSegmentNo() == null && other.getSegmentNo() != null) {
            target.setSegmentNo(other.getSegmentNo());
            target.setWorkPairNo(other.getWorkPairNo());
        }
        // 场景取更小的：1 正常班次 优先于 2 加班，合并节点仍按班次节点解释
        if (target.getNodeScene() != null && other.getNodeScene() != null) {
            target.setNodeScene(Math.min(target.getNodeScene(), other.getNodeScene()));
        }
        if (ambiguous) {
            target.setAmbiguousBasis(true);
            target.setShiftScheduledTime(null);
            target.setSegmentNo(null);
            target.setWorkPairNo(null);
        }
    }

    /**
     * 判断节点是否来自班次时段。
     *
     * @param node 节点
     * @return 是否为班次时段节点
     */
    private static boolean isShiftNode(HrAttDayNode node) {
        return node.getShiftScheduledTime() != null
                || HrAttNodeSourceEnum.SHIFT_SEGMENT.getCode().equals(node.getNodeSource());
    }

    /**
     * 按申请类型汇总时长；外出按自然时间区间，其余覆盖指标按有效工作时段交集。
     *
     * <p>同类型重叠区间先合并再累计，避免重复计数。</p>
     *
     * @param result       组装结果
     * @param rangesByType 类型与其业务口径区间列表
     */
    private static void fillMinutes(HrAttDayNodeComposeResult result, Map<Integer, List<Date[]>> rangesByType) {
        for (Map.Entry<Integer, List<Date[]>> entry : rangesByType.entrySet()) {
            int minutes = mergedMinutes(entry.getValue());
            Integer type = entry.getKey();
            if (HrAttApplyTypeEnum.LEAVE.getCode().equals(type)) {
                result.setLeaveMinutes(minutes);
            } else if (HrAttApplyTypeEnum.OUT.getCode().equals(type)) {
                result.setOutMinutes(minutes);
            } else if (HrAttApplyTypeEnum.TRAVEL.getCode().equals(type)) {
                result.setTravelMinutes(minutes);
            }
        }
    }

    /**
     * 合并重叠区间后累计分钟数。
     *
     * @param ranges 区间列表
     * @return 累计分钟
     */
    private static int mergedMinutes(List<Date[]> ranges) {
        List<Date[]> sorted = new ArrayList<>(ranges);
        sorted.sort(Comparator.comparing(item -> item[0]));
        int total = 0;
        Date currentStart = null;
        Date currentEnd = null;
        for (Date[] range : sorted) {
            if (currentStart == null) {
                currentStart = range[0];
                currentEnd = range[1];
                continue;
            }
            if (range[0].after(currentEnd)) {
                total += minutes(currentStart, currentEnd);
                currentStart = range[0];
                currentEnd = range[1];
                continue;
            }
            if (range[1].after(currentEnd)) {
                currentEnd = range[1];
            }
        }
        if (currentStart != null) {
            total += minutes(currentStart, currentEnd);
        }
        return total;
    }

    /**
     * 查询申请类型对应的豁免类型。
     *
     * @param applyType 申请类型
     * @return 豁免类型；不参与节点覆盖时返回 {@code null}
     */
    private static HrAttExemptTypeEnum exemptTypeOf(Integer applyType) {
        if (HrAttApplyTypeEnum.LEAVE.getCode().equals(applyType)) {
            return HrAttExemptTypeEnum.LEAVE_COVER;
        }
        if (HrAttApplyTypeEnum.OUT.getCode().equals(applyType)) {
            return HrAttExemptTypeEnum.OUT_COVER;
        }
        if (HrAttApplyTypeEnum.TRAVEL.getCode().equals(applyType)) {
            return HrAttExemptTypeEnum.TRAVEL_COVER;
        }
        return null;
    }

    /**
     * 查询豁免类型对应的节点来源。
     *
     * @param exemptType 豁免类型
     * @return 节点来源
     */
    private static HrAttNodeSourceEnum nodeSourceOf(HrAttExemptTypeEnum exemptType) {
        switch (exemptType) {
            case LEAVE_COVER:
                return HrAttNodeSourceEnum.LEAVE_BOUNDARY;
            case OUT_COVER:
                return HrAttNodeSourceEnum.OUT_BOUNDARY;
            case TRAVEL_COVER:
                return HrAttNodeSourceEnum.TRAVEL_BOUNDARY;
            default:
                return HrAttNodeSourceEnum.CHANGE_EXEMPT;
        }
    }

    /**
     * 取两个可空整数的较小值，任一为空返回另一个。
     *
     * <p>必须用显式 return 而不是三元表达式：三元中 {@code Math.min} 返回
     * {@code int}，会把所有分支统一成基本类型，{@code left == null ? right : ...}
     * 里的 {@code right} 也被拆箱，两个参数同时为空时直接 NPE。</p>
     *
     * @param left  左值，可空
     * @param right 右值，可空
     * @return 较小值；两者都为空时返回 {@code null}
     */
    private static Integer minimum(Integer left, Integer right) {
        if (left == null) {
            return right;
        }
        if (right == null) {
            return left;
        }
        return Math.min(left, right);
    }

    private static int zero(Integer value) {
        return value == null ? 0 : value;
    }

    private static int minutes(Date from, Date to) {
        return (int) ((to.getTime() - from.getTime()) / MILLIS_PER_MINUTE);
    }

    private static Date later(Date left, Date right) {
        return left.after(right) ? left : right;
    }

    private static Date earlier(Date left, Date right) {
        return left.before(right) ? left : right;
    }

    private static Date combine(Date day, Date time, boolean nextDay) {
        return HrAttBusinessDate.at(day, time, nextDay);
    }
}
