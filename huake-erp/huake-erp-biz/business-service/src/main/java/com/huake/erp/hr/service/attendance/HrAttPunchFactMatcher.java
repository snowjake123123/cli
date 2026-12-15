package com.huake.erp.hr.service.attendance;

import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.enums.attendance.HrAttEventTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttNodeResultEnum;
import com.huake.erp.hr.service.attendance.internal.model.HrAttDayCalcInput;
import com.huake.erp.hr.service.attendance.internal.result.HrAttPunchMatchResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 打卡事实与节点的统一匹配器。
 *
 * <p>把原先散落在 {@code HrAttDayCalcService} 内的匹配、阈值判定、下班窗口联动、
 * 弹性班平移与缺卡补记集中到一处，使重算路径、定点打卡路径和打卡预判共用同一口径。</p>
 *
 * <p>本类为纯内存计算，不读数据库、不写缓存。节点由本类就地改写，需要落库的增量
 * 放在 {@link HrAttPunchMatchResult} 中由调用方批量处理。</p>
 *
 * <p>统一规则：</p>
 * <ul>
 *     <li>豁免节点由豁免标记表达，应打卡节点匹配完成后再挂接剩余事实供展示；</li>
 *     <li>非重建时上班取最早有效卡、下班取最晚有效卡；重建时上下班均按时间顺序一一取卡；</li>
 *     <li>申请、配置重建按节点和有效事实时间顺序重新归属，其他入口保留已有证据或提交目标；</li>
 *     <li>补卡证据优先于普通原始卡（由 HrAttPunchFactIndex 保证）；</li>
 *     <li>窗口结束且无有效卡才形成缺卡；</li>
 *     <li>下班窗口起点随同段上班卡联动，弹性班末段下班计划随首个上班卡平移。</li>
 * </ul>
 *
 * @author lwk
 * @since 2026-10-12
 */
public final class HrAttPunchFactMatcher {

    private HrAttPunchFactMatcher() {
    }

    /**
     * 兼容全量匹配入口：保留事实提交目标并计算节点结果；业务重算使用携带输入的重载。
     *
     * @param nodes    当日最终节点
     * @param facts    当日全部有效打卡事实
     * @param shift    当日班次
     * @param segments 当日班次时段
     * @param now      当前计算时间
     * @return 需要落库的增量；节点已就地改写
     */
    public static HrAttPunchMatchResult matchAll(List<HrAttDayNode> nodes, List<HrAttPunchEvent> facts,
                                                 HrAttShift shift, List<HrAttShiftSegment> segments, Date now) {
        return matchAll(nodes, HrAttPunchFactIndex.build(facts, nodes), shift, segments, lateAllowance(shift, null), now);
    }

    /**
     * 按业务来源匹配：申请或配置重建重新分配普通事实，其他入口保留已有节点证据。
     *
     * @param nodes 当日最终节点
     * @param input 已装载的事实、旧节点和服务端重算来源
     * @param now 当前计算时间
     * @return 需要落库的节点增量
     */
    public static HrAttPunchMatchResult matchAll(List<HrAttDayNode> nodes, HrAttDayCalcInput input, Date now) {
        boolean reassign = input.getRecalcContext() != null && input.getRecalcContext().getReason().rebuildsPlan();
        HrAttPunchFactIndex factIndex = HrAttPunchFactIndex.build(
                input.getFacts(), nodes, input.getExistingNodes(), reassign);
        HrAttShift shift = input.getContext().getDayRule() == null ? null : input.getContext().getDayRule().getShift();
        int allowance = lateAllowance(shift, input.getContext().getPreviousLateAllowanceMinutes());
        return matchAll(nodes, factIndex, shift, input.getSegments(), allowance, now);
    }

    /**
     * 先按计划时间匹配上班，再准备全部下班窗口并顺序匹配，重建时同方向事实只向后消费。
     *
     * @param nodes 当日节点，保持调用方原有展示顺序
     * @param factIndex 本次匹配模式的事实索引
     * @param shift 当日班次
     * @param segments 当日班次段
     * @param allowance 首个上班节点合计可晚到分钟
     * @param now 当前计算时间
     * @return 需要落库的增量
     */
    private static HrAttPunchMatchResult matchAll(List<HrAttDayNode> nodes, HrAttPunchFactIndex factIndex,
                                                  HrAttShift shift, List<HrAttShiftSegment> segments,
                                                  int allowance, Date now) {
        HrAttPunchMatchResult result = new HrAttPunchMatchResult();
        if (nodes == null || nodes.isEmpty()) {
            return result;
        }
        HrAttDayNodeIndex nodeIndex = HrAttDayNodeIndex.build(nodes, segments);
        Set<Long> consumed = new HashSet<>();
        Map<HrAttDayNode, HrAttDayNode> snapshots = new IdentityHashMap<>();
        nodes.forEach(node -> snapshots.put(node, snapshot(node)));
        List<HrAttDayNode> ordered = new ArrayList<>(nodes);
        ordered.sort(Comparator.comparing(HrAttDayNode::getNodeDirection).thenComparing(HrAttDayNodeComposer.order()));
        boolean offWindowsPrepared = false;

        for (HrAttDayNode node : ordered) {
            if (!offWindowsPrepared && Integer.valueOf(2).equals(node.getNodeDirection())) {
                // 全部上班结果已确定，一次准备所有下班窗口，不能拿尚未联动的宽窗口抢卡。
                for (HrAttDayNode offNode : nodes) {
                    if (requiresPunch(offNode) && Integer.valueOf(2).equals(offNode.getNodeDirection())) {
                        updateOffWindowStart(offNode, nodeIndex, nodeIndex.segmentOf(offNode));
                    }
                }
                offWindowsPrepared = true;
            }
            HrAttDayNode snapshot = snapshots.get(node);
            HrAttShiftSegment segment = nodeIndex.segmentOf(node);
            // 无效与全覆盖免卡优先于旧人工结果，不能被历史证据重新激活。
            if (!HrAttDayNodeComposer.isValid(node)) {
                HrAttDayNodeComposer.invalidate(node);
                collect(node, snapshot, result);
                continue;
            }
            if (Integer.valueOf(1).equals(node.getExemptFlag())) {
                continue;
            }
            HrAttDayNodeComposer.clearResult(node);
            Date windowStart = node.getWindowStart();
            node.setWindowStart(HrAttDayNodeComposer.effectiveWindowStart(node, nodes));
            HrAttPunchEvent selected = factIndex.select(node, consumed);
            node.setWindowStart(windowStart);
            if (selected == null) {
                markMissing(node, now);
                collect(node, snapshot, result);
                continue;
            }
            consumed.add(selected.getId());
            applyFact(node, selected, shift, segment, allowance, nodeIndex);
            if (nodeIndex.firstOnNode(node)) {
                HrAttPunchEvent timingFact = selected;
                if (shift != null && Integer.valueOf(2).equals(shift.getShiftType())
                        && HrAttEventTypeEnum.MAKE_UP.getCode().equals(selected.getEventType())) {
                    // 补卡修正节点结果，弹性下班继续使用原本能匹配到该节点的普通上班卡。
                    timingFact = factIndex.selectRegular(node, consumed);
                    if (timingFact != null) {
                        consumed.add(timingFact.getId());
                    }
                }
                if (timingFact != null) {
                    adjustOffTime(nodeIndex, shift, node, timingFact.getEventTime(), allowance);
                }
            }
            collect(node, snapshot, result);
        }
        matchExemptNodes(ordered, factIndex, consumed, snapshots, result);
        return result;
    }

    /**
     * 免卡节点按方向和计划时间重新匹配剩余事实，保留免卡结果且不触发下班联动。
     */
    private static void matchExemptNodes(List<HrAttDayNode> ordered, HrAttPunchFactIndex factIndex,
                                         Set<Long> consumed, Map<HrAttDayNode, HrAttDayNode> snapshots,
                                         HrAttPunchMatchResult result) {
        factIndex.restartSequentialSelection();
        for (HrAttDayNode node : ordered) {
            if (!HrAttDayNodeComposer.isValid(node) || !Integer.valueOf(1).equals(node.getExemptFlag())) {
                continue;
            }
            HrAttDayNodeComposer.clearResult(node);
            HrAttPunchEvent fact = factIndex.select(node, consumed);
            if (fact != null) {
                consumed.add(fact.getId());
                attachFact(node, fact);
            }
            collect(node, snapshots.get(node), result);
        }
    }

    /**
     * 使用已有节点证据和本次事件执行兼容匹配。
     *
     * <p>已有证据按当前节点重建内存目标，本次事件保留提交目标；仅收集实际变化的节点。</p>
     *
     * @param nodes    当日节点
     * @param event    本次新增的打卡事实
     * @param shift    当日班次
     * @param segments 当日班次时段
     * @param now      当前计算时间
     * @return 需要落库的增量；节点已就地改写
     */
    public static HrAttPunchMatchResult matchHit(List<HrAttDayNode> nodes, HrAttPunchEvent event,
                                                 HrAttShift shift, List<HrAttShiftSegment> segments, Date now) {
        if (event == null) {
            return new HrAttPunchMatchResult();
        }
        Map<Long, HrAttPunchEvent> facts = new LinkedHashMap<>();
        for (HrAttDayNode node : nodes) {
            if (!HrAttDayNodeComposer.isValid(node) || node.getEvidenceId() == null || node.getActualTime() == null
                    || Integer.valueOf(1).equals(node.getEvidenceType())
                    || (!requiresPunch(node) && !Integer.valueOf(3).equals(node.getEvidenceType()))) {
                continue;
            }
            HrAttPunchEvent fact = new HrAttPunchEvent();
            fact.setId(node.getEvidenceId());
            fact.setEventTime(node.getActualTime());
            fact.setValidStatus(1);
            fact.setCountResultFlag(1);
            fact.setEventType(Integer.valueOf(2).equals(node.getEvidenceType()) ? 3 : node.getNodeDirection());
            fact.setTargetScheduledTime(node.getScheduledTime());
            fact.setTargetNodeScene(node.getNodeScene());
            facts.put(fact.getId(), fact);
        }
        facts.put(event.getId(), event);
        return matchAll(nodes, new ArrayList<>(facts.values()), shift, segments, now);
    }

    /**
     * 根据节点有效性和免卡标记判断打卡资格；计算结果不参与资格判断。
     *
     * @param node 当前节点
     * @return 是否需要打卡
     */
    public static boolean requiresPunch(HrAttDayNode node) {
        return HrAttDayNodeComposer.isValid(node) && !Integer.valueOf(1).equals(node.getExemptFlag());
    }

    /**
     * 按班次自身的弹性额度判定节点结果，适用于没有前日数据的调用。
     *
     * @param node 节点
     * @param shift 当日班次
     * @param segment 所属班次段
     * @param firstOn 是否为当天首个班次上班节点
     */
    public static void evaluate(HrAttDayNode node, HrAttShift shift, HrAttShiftSegment segment, boolean firstOn) {
        evaluate(node, shift, segment, firstOn ? lateAllowance(shift, null) : 0);
    }

    /**
     * 节点阈值判定，供打卡预判与匹配过程共用同一口径。
     *
     * @param node    节点；实际时间需已就位
     * @param shift   当日班次
     * @param segment 节点所属班次段，可为空
     * @param allowance 当前节点可抵扣的晚到分钟
     */
    private static void evaluate(HrAttDayNode node, HrAttShift shift, HrAttShiftSegment segment, int allowance) {
        node.setLateMinutes(0);
        node.setEarlyMinutes(0);
        if (Integer.valueOf(2).equals(node.getNodeScene())) {
            node.setNodeResult(HrAttNodeResultEnum.NORMAL.getCode());
            return;
        }
        boolean on = Integer.valueOf(1).equals(node.getNodeDirection());
        int difference = on ? positiveMinutes(node.getScheduledTime(), node.getActualTime())
                : positiveMinutes(node.getActualTime(), node.getScheduledTime());
        int code = HrAttNodeResultEnum.NORMAL.getCode();
        // 申请边界只按考勤组对应申请类型的阈值判定，不能叠加班次迟到、早退规则。
        if (node.getBoundaryToleranceMinutes() == null && segment != null && shift != null) {
            int adjusted = on ? Math.max(0, difference - allowance) : difference;
            if (on) {
                node.setLateMinutes(adjusted);
                if (Integer.valueOf(1).equals(shift.getAbsentLateFlag()) && adjusted >= zero(shift.getAbsentLateMinutes())) {
                    code = HrAttNodeResultEnum.ABSENT_LATE.getCode();
                } else if (Integer.valueOf(1).equals(shift.getSevereLateFlag())
                        && adjusted >= zero(shift.getSevereLateMinutes())) {
                    code = HrAttNodeResultEnum.SEVERE_LATE.getCode();
                } else if (adjusted > zero(segment.getOnLateMinutes())) {
                    code = HrAttNodeResultEnum.LATE.getCode();
                }
            } else {
                node.setEarlyMinutes(adjusted);
                // 每段独立按分钟差判早退；阈值为0时，实际打卡分钟早于应打分钟即记早退。
                if (adjusted > zero(segment.getOffEarlyMinutes())) {
                    code = HrAttNodeResultEnum.EARLY.getCode();
                }
            }
        }
        if (node.getBoundaryToleranceMinutes() != null) {
            if (on) {
                node.setLateMinutes(Math.max(zero(node.getLateMinutes()), difference));
            } else {
                node.setEarlyMinutes(Math.max(zero(node.getEarlyMinutes()), difference));
            }
            int boundary = difference > node.getBoundaryToleranceMinutes()
                    ? on ? HrAttNodeResultEnum.LATE.getCode() : HrAttNodeResultEnum.EARLY.getCode()
                    : HrAttNodeResultEnum.NORMAL.getCode();
            if (node.getBoundaryAbsentMinutes() != null && difference > node.getBoundaryAbsentMinutes()) {
                boundary = HrAttNodeResultEnum.MISSING.getCode();
            }
            if (severity(boundary) > severity(code)) {
                code = boundary;
            }
        }
        node.setNodeResult(code);
    }

    private static int severity(int code) {
        if (code == HrAttNodeResultEnum.MISSING.getCode()) {
            return 5;
        }
        if (code == HrAttNodeResultEnum.ABSENT_LATE.getCode()) {
            return 4;
        }
        if (code == HrAttNodeResultEnum.SEVERE_LATE.getCode()) {
            return 3;
        }
        if (code == HrAttNodeResultEnum.LATE.getCode() || code == HrAttNodeResultEnum.EARLY.getCode()) {
            return 2;
        }
        return 1;
    }

    /**
     * 下班节点窗口起点联动。
     *
     * <p>同段上班卡尚未命中时窗口起点顺延到上班卡窗口结束；命中且结果正常时回到计划时间；
     * 否则顺延到上班卡实际时间。</p>
     *
     * @param offNode   下班节点
     * @param nodeIndex 节点索引
     * @param segment   节点所属班次段
     */
    static void updateOffWindowStart(HrAttDayNode offNode, HrAttDayNodeIndex nodeIndex,
                                     HrAttShiftSegment segment) {
        if (Integer.valueOf(2).equals(offNode.getNodeScene())
                || segment == null || !Integer.valueOf(1).equals(segment.getOnPunchFlag())) {
            return;
        }
        HrAttDayNode onNode = nodeIndex.onNodeOf(segment);
        if (onNode == null) {
            return;
        }
        if (onNode.getActualTime() == null) {
            offNode.setWindowStart(onNode.getWindowEnd());
        } else if (HrAttNodeResultEnum.NORMAL.getCode().equals(onNode.getNodeResult())) {
            offNode.setWindowStart(onNode.getScheduledTime());
        } else {
            offNode.setWindowStart(onNode.getActualTime());
        }
    }

    /**
     * 合并弹性额度与前一日晚走换得的可晚到分钟。
     */
    static int lateAllowance(HrAttShift shift, Integer previousAllowance) {
        int elastic = shift != null && Integer.valueOf(2).equals(shift.getShiftType()) ? zero(shift.getFlexLateMinutes()) : 0;
        return elastic + zero(previousAllowance);
    }

    /**
     * 末段下班节点随首个上班卡平移；弹性班只使用班次自身额度。
     *
     * @param nodeIndex 节点索引
     * @param shift     当日班次
     * @param firstOn   当天首个上班节点
     * @param actualOn  用于联动下班的实际上班时间
     * @param allowance 首个上班节点合计可晚到分钟，供固定班下班联动使用
     */
    private static void adjustOffTime(HrAttDayNodeIndex nodeIndex, HrAttShift shift, HrAttDayNode firstOn,
                                      Date actualOn, int allowance) {
        boolean elastic = shift != null && Integer.valueOf(2).equals(shift.getShiftType());
        if ((!elastic && allowance == 0) || actualOn == null) {
            return;
        }
        HrAttDayNode lastOff = nodeIndex.lastOffNode();
        if (lastOff == null) {
            return;
        }
        int offset = offTimeOffset(shift, firstOn.getScheduledTime(), actualOn, allowance);
        lastOff.setScheduledTime(offsetMinutes(lastOff.getBaseScheduledTime() == null
                ? lastOff.getScheduledTime() : lastOff.getBaseScheduledTime(), offset));
        lastOff.setWindowEnd(offsetMinutes(lastOff.getBaseWindowEnd() == null
                ? lastOff.getWindowEnd() : lastOff.getBaseWindowEnd(), offset));
    }

    /**
     * 计算应下班时间相对原班次的偏移分钟。弹性班的晚走豁免只用于上班。
     *
     * @param shift 当日班次
     * @param scheduledOn 首个班次上班节点的计划时间
     * @param actualOn 用于联动下班的实际上班时间，可空
     * @param allowance 首个上班节点合计可晚到分钟
     * @return 下班偏移分钟，负数表示提前
     */
    static int offTimeOffset(HrAttShift shift, Date scheduledOn, Date actualOn, int allowance) {
        int late = positiveMinutes(scheduledOn, actualOn);
        if (shift == null || !Integer.valueOf(2).equals(shift.getShiftType())) {
            return Math.min(late, allowance);
        }
        int early = positiveMinutes(actualOn, scheduledOn);
        return Math.min(late, zero(shift.getFlexLateMinutes())) - Math.min(early, zero(shift.getFlexEarlyMinutes()));
    }

    /**
     * 判断节点是否被指定打卡事实命中（方向一致且事件时间落在节点窗口内）。
     *
     * @param node  节点
     * @param event 打卡事实
     * @return 是否命中
     */
    static boolean matchedByEvent(HrAttDayNode node, HrAttPunchEvent event) {
        return Objects.equals(node.getNodeDirection(), event.getEventType())
                && event.getEventTime() != null
                && node.getWindowStart() != null
                && node.getWindowEnd() != null
                && !event.getEventTime().before(node.getWindowStart())
                && !event.getEventTime().after(node.getWindowEnd());
    }

    /**
     * 把命中事实写入节点并完成判定。
     */
    private static void applyFact(HrAttDayNode node, HrAttPunchEvent fact, HrAttShift shift,
                                  HrAttShiftSegment segment, int allowance, HrAttDayNodeIndex nodeIndex) {
        attachFact(node, fact);
        boolean firstOnNode = nodeIndex.firstOnNode(node);
        evaluate(node, shift, segment, firstOnNode ? allowance : 0);
    }

    private static void attachFact(HrAttDayNode node, HrAttPunchEvent fact) {
        node.setActualTime(fact.getEventTime());
        node.setEvidenceType(HrAttEventTypeEnum.MAKE_UP.getCode().equals(fact.getEventType()) ? 2 : 3);
        node.setEvidenceId(fact.getId());
    }

    /**
     * 窗口已结束且尚无实际卡时补记缺卡。
     */
    private static void markMissing(HrAttDayNode node, Date now) {
        if (node.getActualTime() == null && HrAttDayNodeComposer.windowExpired(node, now)) {
            node.setNodeResult(HrAttNodeResultEnum.MISSING.getCode());
            node.setEvidenceType(4);
        }
    }

    /**
     * 节点发生变化时加入落库集合。
     *
     * @param node     节点
     * @param snapshot 匹配前的快照
     * @param result   匹配结果
     */
    private static void collect(HrAttDayNode node, HrAttDayNode snapshot, HrAttPunchMatchResult result) {
        if (changed(snapshot, node)) {
            result.addChangedNode(node);
        }
    }

    /**
     * 抽取参与变化判定的字段作为快照。
     *
     * @param node 节点
     * @return 快照节点
     */
    private static HrAttDayNode snapshot(HrAttDayNode node) {
        HrAttDayNode copy = new HrAttDayNode();
        copy.setValidFlag(node.getValidFlag());
        copy.setLateMinutes(node.getLateMinutes());
        copy.setEarlyMinutes(node.getEarlyMinutes());
        copy.setNodeResult(node.getNodeResult());
        copy.setActualTime(node.getActualTime());
        copy.setEvidenceType(node.getEvidenceType());
        copy.setEvidenceId(node.getEvidenceId());
        copy.setWindowStart(node.getWindowStart());
        copy.setWindowEnd(node.getWindowEnd());
        copy.setScheduledTime(node.getScheduledTime());
        return copy;
    }

    /**
     * 判断节点是否相对快照发生变化。
     *
     * @param snapshot 匹配前快照
     * @param node     当前节点
     * @return 是否变化
     */
    private static boolean changed(HrAttDayNode snapshot, HrAttDayNode node) {
        return !Objects.equals(snapshot.getValidFlag(), node.getValidFlag())
                || !Objects.equals(snapshot.getLateMinutes(), node.getLateMinutes())
                || !Objects.equals(snapshot.getEarlyMinutes(), node.getEarlyMinutes())
                || !Objects.equals(snapshot.getNodeResult(), node.getNodeResult())
                || !Objects.equals(snapshot.getActualTime(), node.getActualTime())
                || !Objects.equals(snapshot.getEvidenceType(), node.getEvidenceType())
                || !Objects.equals(snapshot.getEvidenceId(), node.getEvidenceId())
                || !Objects.equals(snapshot.getWindowStart(), node.getWindowStart())
                || !Objects.equals(snapshot.getWindowEnd(), node.getWindowEnd())
                || !Objects.equals(snapshot.getScheduledTime(), node.getScheduledTime());
    }

    private static Date offsetMinutes(Date date, int minutes) {
        return date == null ? null : new Date(date.getTime() + minutes * 60_000L);
    }

    /**
     * 将两个时刻分别截断到分钟后计算正向差值，保留跨日的时间差。
     *
     * @param start 起点
     * @param end   终点
     * @return 正向分钟差；时刻为空或终点分钟不晚于起点分钟时返回 0
     */
    private static int positiveMinutes(Date start, Date end) {
        if (start == null || end == null) {
            return 0;
        }
        long startMinute = Math.floorDiv(start.getTime(), 60_000L);
        long endMinute = Math.floorDiv(end.getTime(), 60_000L);
        return (int) Math.max(0, endMinute - startMinute);
    }

    private static int zero(Integer value) {
        return value == null ? 0 : value;
    }
}
