package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.bean.BeanUtil;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.enums.attendance.HrAttDayExceptionTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttDayStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttExemptTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttSlotResultEnum;
import com.huake.erp.hr.enums.attendance.HrAttApplyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttNodeResultEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttDayCalcInput;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcReasonEnum;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.List;

/**
 * 人员日结果固定段投影器。
 *
 * <p>把 {@link HrAttDayNode} 的 0..N 节点按<b>班次时段序号 {@code segmentNo}</b>
 * 投影到 {@link HrAttDayResult} 的 on1..off3 固定列。班次只有 1 段时只填第 1 组，
 * 其余组保持 {@code null}；休息日和节假日仅将有效上下班节点的实际时间投影到第一组，应打时间保持空，
 * 工作日加班节点及没有原班次端点的纯中途边界不落固定列，
 * 继承原班次端点的有效推移节点仅为对应槽提供实际打卡时间。</p>
 *
 * <p>三态语义：{@code null} 表示该段不存在，{@code 0} 表示该段存在但结果非管理员
 * 调整，{@code 1} 表示该段结果由管理员调整产生。</p>
 *
 * <p>基础槽锚定原班次端点；非重建更新保留人工结果，申请/配置重建按新计划投影，
 * 中途节点异常独立汇总，均不反写节点。详见
 * 《人员日结果固定段字段改造方案-v1.0.md》。</p>
 *
 * @author lwk
 * @since 2026-10-14
 */
public final class HrAttDaySlotProjector {

    /**
     * 固定段最大段号，与 on1..off3 列一一对应。
     */
    private static final int MAX_SEGMENT = 3;

    private HrAttDaySlotProjector() {
    }

    /**
     * 固定槽字段前缀，限定为三段上下班，供投影与人工调整共用。
     */
    public static final List<String> SLOT_PREFIXES = List.of("on1", "off1", "on2", "off2", "on3", "off3");

    /**
     * 按原班次端点投影固定槽；申请/配置重建及显式时间调整重新计算结果，其他更新保留历史人工槽。
     *
     * <p>基础节点失效时，实际时间取继承同一班次端点的有效推移节点，槽应打时间和结果仍按原端点投影。
     * 不因人工槽移时或消失额外拒绝计算；版本及非重建结构校验由调用方负责。</p>
     *
     * @param result 待写日结果，含原人工槽值
     * @param input 班次、已生效申请与固化覆盖
     * @param nodes 当前全部节点，可包含失效基础节点
     */
    public static void project(HrAttDayResult result, HrAttDayCalcInput input, List<HrAttDayNode> nodes) {
        // 1. 时间调整按当前有效事实重新判定本日全部槽，不让旧人工结果覆盖调整槽及弹性联动槽。
        HrAttDayResult previous = BeanUtil.copyProperties(result, HrAttDayResult.class);
        boolean rebuild = input.getRecalcContext() != null && input.getRecalcContext().getReason().rebuildsPlan();
        boolean preserveManual = !rebuild && (input.getRecalcContext() == null
                || input.getRecalcContext().getReason() != HrAttRecalcReasonEnum.MANUAL_ADJUST);
        clearSlots(result);
        if (HrAttDayNodeCoverComposer.requiresOvertimeNodes(input.getContext())) {
            // 非工作日无应打时间，但已匹配的实际上下班卡仍须同步到日结果。
            for (HrAttDayNode node : nodes) {
                if (!HrAttDayNodeComposer.isValid(node) || !Integer.valueOf(2).equals(node.getNodeScene())) {
                    continue;
                }
                if (Integer.valueOf(1).equals(node.getNodeDirection())) {
                    result.setOn1ActualTime(node.getActualTime());
                } else if (Integer.valueOf(2).equals(node.getNodeDirection())) {
                    result.setOff1ActualTime(node.getActualTime());
                }
            }
            return;
        }
        if (input.getContext().getDayRule() == null || input.getContext().getDayRule().getShift() == null) {
            projectOvertimeSchedule(result, input);
            return;
        }
        Map<String, HrAttDayNode> indexed = new HashMap<>();
        for (HrAttDayNode node : nodes) {
            indexed.put(nodeKey(node), node);
        }
        // 2. 以当前基础点位重投影；重建后不存在的槽由clearSlots清空。
        for (HrAttDayNode basis : baseNodes(input)) {
            int segment = basis.getSegmentNo();
            if (segment < 1 || segment > MAX_SEGMENT) {
                continue;
            }
            boolean on = Integer.valueOf(1).equals(basis.getNodeDirection());
            String prefix = (on ? "on" : "off") + segment;
            HrAttDayNode current = indexed.get(basis.getNodeKey());
            if (current != null) {
                basis.setActualTime(current.getActualTime());
                basis.setNodeResult(current.getNodeResult());
                basis.setExemptFlag(current.getExemptFlag());
                basis.setExemptType(current.getExemptType());
            } else if (!Boolean.TRUE.equals(HrAttPunchNeedResolver.resolve(input.getContext()).getNeedPunch())) {
                basis.setExemptFlag(1);
                basis.setExemptType(HrAttExemptTypeEnum.NO_PUNCH_DAY.getCode());
            }
            if (current == null || !HrAttDayNodeComposer.isValid(current)) {
                basis.setActualTime(movedActualTime(basis, nodes));
            }
            Integer cover = coveredType(input, basis);
            if (cover != null) {
                basis.setExemptFlag(1);
                basis.setExemptType(cover);
            }
            if (HrAttDayNodeComposer.isValid(current)) {
                basis.setScheduledTime(current.getScheduledTime());
            }
            // 不把节点的管理员证据当成新固定槽的调整标记。
            basis.setEvidenceType(null);
            fillSlot(result, basis, segment, on);
            if (preserveManual && Integer.valueOf(1).equals(BeanUtil.getProperty(previous, prefix + "AdminAdjusted"))) {
                BeanUtil.setProperty(result, prefix + "Result", BeanUtil.getProperty(previous, prefix + "Result"));
                BeanUtil.setProperty(result, prefix + "AdminAdjusted", 1);
            }
        }
    }

    /**
     * 无班次日只回填申请计划时间；实际卡和判定仍由独立的加班节点承载。
     */
    private static void projectOvertimeSchedule(HrAttDayResult result, HrAttDayCalcInput input) {
        LocalDate day = HrAttBusinessDate.of(input.getContext().getBusinessDate());
        Date dayStart = HrAttBusinessDate.startOfDay(day);
        Date nextDay = HrAttBusinessDate.startOfNextDay(day);
        // 输入为有效申请。历史同日有多张时取开始最早的一张，不拼接不存在的申请时段。
        input.getApplies().stream()
                .filter(apply -> HrAttApplyTypeEnum.OVERTIME.getCode().equals(apply.getApplyType()))
                .filter(apply -> apply.getStartTime() != null && apply.getEndTime() != null
                        && apply.getEndTime().after(apply.getStartTime()))
                .filter(apply -> apply.getStartTime().before(nextDay) && apply.getEndTime().after(dayStart))
                .min(Comparator.comparing(HrAttApply::getStartTime))
                .ifPresent(apply -> {
                    Date start = apply.getStartTime();
                    Date end = apply.getEndTime();
                    result.setOn1ScheduledTime(start.before(dayStart) ? dayStart : start);
                    result.setOff1ScheduledTime(end.before(nextDay) ? end : new Date(nextDay.getTime() - 1000));
                });
    }

    /**
     * 汇总最终槽结果和独立节点异常；不修改任何原始节点或申请分钟。
     *
     * @param result 已投影并保留人工覆盖的日结果
     * @param input 当前班次与有效申请
     * @param nodes 当前全部节点
     * @return 有效结果是否齐备，人工槽可替代对应基础节点的未定结果
     */
    public static boolean summarize(HrAttDayResult result, HrAttDayCalcInput input, List<HrAttDayNode> nodes) {
        List<HrAttDayNode> effective = effectiveNodes(result, input, nodes);
        result.setDayExceptionType(dayExceptionType(effective));
        Integer status = null;
        for (int type = 1; type <= 3; type++) {
            final int applyType = type;
            boolean manualOrSlot = SLOT_PREFIXES.stream()
                    .anyMatch(prefix -> Integer.valueOf(applyType).equals(BeanUtil.getProperty(result, prefix + "Result")));
            if (manualOrSlot || hasApply(input, type)) {
                status = type;
                break;
            }
        }
        boolean complete = effective.stream().noneMatch(HrAttDaySlotProjector::hasPendingResult);
        result.setDayStatus(status != null ? status : result.getDayExceptionType() != null
                ? HrAttDayStatusEnum.ABNORMAL.getCode() : complete ? HrAttDayStatusEnum.NORMAL.getCode() : null);
        // 休息/节假日没有应打卡节点才免卡；加班节点仍需正常参与异常与完成度判定。
        if (status == null && result.getDayExceptionType() == null
                && (Integer.valueOf(2).equals(result.getDateType()) || Integer.valueOf(3).equals(result.getDateType()))
                && nodes.stream().filter(HrAttDayNodeComposer::isValid).noneMatch(HrAttPunchFactMatcher::requiresPunch)) {
            result.setDayStatus(HrAttDayStatusEnum.NO_PUNCH.getCode());
        }
        // 工作日的有效节点全部免卡且包含异动豁免时，日结果同样显示无需打卡。
        if (status == null && result.getDayExceptionType() == null && Integer.valueOf(1).equals(result.getDateType())
                && effective.stream().anyMatch(node -> Integer.valueOf(1).equals(node.getExemptFlag())
                && HrAttExemptTypeEnum.CHANGE_EXEMPT.getCode().equals(node.getExemptType()))
                && effective.stream().noneMatch(HrAttPunchFactMatcher::requiresPunch)) {
            result.setDayStatus(HrAttDayStatusEnum.NO_PUNCH.getCode());
        }
        if (input.getContext().getGroup() == null) {
            result.setDayStatus(null);
        }
        result.setAbsentLateCount(count(effective, HrAttNodeResultEnum.ABSENT_LATE));
        result.setSevereLateCount(count(effective, HrAttNodeResultEnum.SEVERE_LATE));
        result.setMissingCount(count(effective, HrAttNodeResultEnum.MISSING));
        result.setLateCount(count(effective, HrAttNodeResultEnum.LATE));
        result.setEarlyLeaveCount(count(effective, HrAttNodeResultEnum.EARLY));
        result.setLateMinutes(effective.stream().filter(node -> !Integer.valueOf(1).equals(node.getExemptFlag()))
                .mapToInt(node -> zero(node.getLateMinutes())).sum());
        result.setEarlyMinutes(effective.stream().filter(node -> !Integer.valueOf(1).equals(node.getExemptFlag()))
                .mapToInt(node -> zero(node.getEarlyMinutes())).sum());
        return complete;
    }

    private static List<HrAttDayNode> baseNodes(HrAttDayCalcInput input) {
        List<HrAttDayNode> bases = HrAttDayNodeComposer.composeBaseNodes(input.getContext(), input.getUser(),
                input.getSegments(), input.getContext().getBusinessDate());
        return HrAttDayNodeComposer.assignNodeKeys(bases);
    }

    /**
     * 基础点位失效后，只从继承相同班次端点的有效需卡节点提取实际时间。
     *
     * @param basis 原班次端点，提供段号、方向和班次应打时间
     * @param nodes 当日全部节点；纯中途、加班、豁免或归属不明的节点不参与
     * @return 上班最早、下班最晚的已匹配实际时间；没有对应有效打卡时为空
     */
    private static Date movedActualTime(HrAttDayNode basis, List<HrAttDayNode> nodes) {
        Date actual = null;
        boolean on = Integer.valueOf(1).equals(basis.getNodeDirection());
        for (HrAttDayNode node : nodes) {
            if (!HrAttPunchFactMatcher.requiresPunch(node) || !Integer.valueOf(1).equals(node.getNodeScene())
                    || node.getShiftScheduledTime() == null
                    || !Objects.equals(basis.getSegmentNo(), node.getSegmentNo())
                    || !Objects.equals(basis.getNodeDirection(), node.getNodeDirection())
                    || !Objects.equals(basis.getScheduledTime(), node.getShiftScheduledTime())
                    || node.getActualTime() == null) {
                continue;
            }
            Date time = node.getActualTime();
            if (actual == null || (on ? time.before(actual) : time.after(actual))) {
                actual = time;
            }
        }
        return actual;
    }

    /**
     * 人工槽只替代对应基础点位，中途及加班节点始终独立参与异常汇总。
     */
    private static List<HrAttDayNode> effectiveNodes(HrAttDayResult result, HrAttDayCalcInput input,
                                                    List<HrAttDayNode> nodes) {
        Map<String, String> basisSlots = new HashMap<>();
        for (HrAttDayNode basis : baseNodes(input)) {
            if (basis.getSegmentNo() >= 1 && basis.getSegmentNo() <= MAX_SEGMENT) {
                basisSlots.put(basis.getNodeKey(),
                        (Integer.valueOf(1).equals(basis.getNodeDirection()) ? "on" : "off") + basis.getSegmentNo());
            }
        }
        List<HrAttDayNode> effective = new ArrayList<>();
        Set<String> represented = new HashSet<>();
        for (HrAttDayNode node : nodes) {
            if (!HrAttDayNodeComposer.isValid(node)) {
                continue;
            }
            String prefix = basisSlots.get(nodeKey(node));
            if (prefix != null && Integer.valueOf(1).equals(BeanUtil.getProperty(result, prefix + "AdminAdjusted"))) {
                effective.add(manualNode(result, prefix, node));
                represented.add(prefix);
            } else {
                effective.add(node);
            }
        }
        for (String prefix : SLOT_PREFIXES) {
            if (!represented.contains(prefix)
                    && Integer.valueOf(1).equals(BeanUtil.getProperty(result, prefix + "AdminAdjusted"))) {
                effective.add(manualNode(result, prefix, new HrAttDayNode()));
            }
        }
        return effective;
    }

    private static HrAttDayNode manualNode(HrAttDayResult result, String prefix, HrAttDayNode original) {
        HrAttDayNode effective = BeanUtil.copyProperties(original, HrAttDayNode.class);
        Integer code = BeanUtil.getProperty(result, prefix + "Result");
        Integer nodeResult = null;
        if (code != null) {
            nodeResult = switch (code) {
                case 4 -> HrAttNodeResultEnum.ABSENT_LATE.getCode();
                case 5 -> HrAttNodeResultEnum.SEVERE_LATE.getCode();
                case 6 -> HrAttNodeResultEnum.MISSING.getCode();
                case 7 -> HrAttNodeResultEnum.LATE.getCode();
                case 8 -> HrAttNodeResultEnum.EARLY.getCode();
                default -> HrAttNodeResultEnum.NORMAL.getCode();
            };
        }
        effective.setNodeResult(nodeResult);
        if (code == null || code != 4 && code != 5 && code != 7) {
            effective.setLateMinutes(0);
        }
        if (!Integer.valueOf(8).equals(code)) {
            effective.setEarlyMinutes(0);
        }
        return effective;
    }

    private static Integer coveredType(HrAttDayCalcInput input, HrAttDayNode basis) {
        Integer covered = null;
        for (HrAttApply apply : input.getApplies()) {
            Integer type = apply.getApplyType();
            if (type == null || type < 1 || type > 3) {
                continue;
            }
            boolean hit = HrAttDayNodeCoverComposer.applyRanges(input, apply).stream()
                    .anyMatch(range -> HrAttDayNodeCoverComposer.coversNode(basis, range));
            if (hit && (covered == null || type < covered)) {
                covered = type;
            }
        }
        return covered;
    }

    private static boolean hasApply(HrAttDayCalcInput input, int type) {
        Date day = input.getContext().getBusinessDate();
        Date end = HrAttDayCalcService.applyRangeEnd(day, input.getSegments());
        return input.getApplies().stream().filter(apply -> Integer.valueOf(type).equals(apply.getApplyType()))
                .anyMatch(apply -> HrAttApplyTypeEnum.TRAVEL.getCode().equals(type)
                        ? HrAttDayNodeCoverComposer.applyRanges(input, apply).stream()
                                .anyMatch(range -> range[0].before(end) && range[1].after(day))
                        : apply.getStartTime() != null && apply.getEndTime() != null
                                && apply.getStartTime().before(end) && apply.getEndTime().after(day));
    }

    private static String nodeKey(HrAttDayNode node) {
        return node.getNodeKey() == null
                ? HrAttDayNodeComposer.buildNodeKey(node.getNodeDirection(), node.getScheduledTime()) : node.getNodeKey();
    }

    private static int count(List<HrAttDayNode> nodes, HrAttNodeResultEnum result) {
        return (int) nodes.stream().filter(node -> !Integer.valueOf(1).equals(node.getExemptFlag())
                && result.getCode().equals(node.getNodeResult())).count();
    }

    /**
     * 判断节点是否仍待判定结果，豁免节点已完成。
     *
     * @param node 当日有效节点
     * @return 是否待判定
     */
    static boolean hasPendingResult(HrAttDayNode node) {
        return !Integer.valueOf(1).equals(node.getExemptFlag())
                && HrAttNodeResultEnum.normalize(node.getNodeResult()) == null;
    }

    private static int zero(Integer value) {
        return value == null ? 0 : value;
    }


    /**
     * 保留导入的旧投影入口；原生日重算使用包含班次和申请输入的三参重载。
     *
     * <p>每次重算先整体清空，避免段数由多变小后残留上一版段值。</p>
     *
     * @param result 待写入的日结果
     * @param nodes  当日有效节点
     */
    public static void project(HrAttDayResult result, List<HrAttDayNode> nodes) {
        clearSlots(result);
        if (CollUtil.isEmpty(nodes)) {
            return;
        }
        for (HrAttDayNode node : nodes) {
            Integer segmentNo = node.getSegmentNo();
            // 加班节点不占班次固定段；段号越界说明该节点不属于 1..3 段班次时段
            if (segmentNo == null || segmentNo < 1 || segmentNo > MAX_SEGMENT
                    || !Integer.valueOf(1).equals(node.getNodeScene())) {
                continue;
            }
            fillSlot(result, node, segmentNo, Integer.valueOf(1).equals(node.getNodeDirection()));
        }
    }

    /**
     * 计算人员日结果状态。
     *
     * <p>判定顺序固定：请假 &gt; 外出 &gt; 出差 &gt; 异常 &gt; 正常，命中即短路。
     * 同时存在申请覆盖与异常节点时取申请类型，异常细分由
     * {@link #dayExceptionType} 承载。</p>
     *
     * @param nodes         当日有效节点
     * @param leaveMinutes  当日请假覆盖分钟
     * @param outMinutes    当日外出覆盖分钟
     * @param travelMinutes 当日出差覆盖分钟
     * @return 日结果编码
     */
    public static Integer dayStatus(List<HrAttDayNode> nodes, int leaveMinutes, int outMinutes, int travelMinutes) {
        if (leaveMinutes > 0) {
            return HrAttDayStatusEnum.LEAVE.getCode();
        }
        if (outMinutes > 0) {
            return HrAttDayStatusEnum.OUT.getCode();
        }
        if (travelMinutes > 0) {
            return HrAttDayStatusEnum.TRAVEL.getCode();
        }
        return dayExceptionType(nodes) == null
                ? HrAttDayStatusEnum.NORMAL.getCode() : HrAttDayStatusEnum.ABNORMAL.getCode();
    }

    /**
     * 计算日结果异常类型，取当日命中的最高优先级。
     *
     * @param nodes 当日有效节点
     * @return 异常类型编码；无异常节点时返回 {@code null}
     */
    public static Integer dayExceptionType(List<HrAttDayNode> nodes) {
        if (CollUtil.isEmpty(nodes)) {
            return null;
        }
        for (HrAttDayExceptionTypeEnum exception : HrAttDayExceptionTypeEnum.values()) {
            boolean hit = nodes.stream()
                    .anyMatch(node -> !Integer.valueOf(1).equals(node.getExemptFlag())
                            && exception.getNodeResult().getCode().equals(node.getNodeResult()));
            if (hit) {
                return exception.getCode();
            }
        }
        return null;
    }

    /**
     * 解析单节点的固定段打卡结果。
     *
     * @param node 当日节点
     * @return 固定段结果编码；节点结果未定时返回 {@code null}
     */
    public static Integer slotResult(HrAttDayNode node) {
        if (Integer.valueOf(1).equals(node.getExemptFlag())) {
            return HrAttSlotResultEnum.ofExemptType(node.getExemptType()).getCode();
        }
        HrAttSlotResultEnum result = HrAttSlotResultEnum.ofNodeResult(node.getNodeResult());
        return result == null ? null : result.getCode();
    }

    private static void fillSlot(HrAttDayResult result, HrAttDayNode node, int segmentNo, boolean onDuty) {
        Date scheduled = node.getScheduledTime();
        Date actual = node.getActualTime();
        Integer slotResult = slotResult(node);
        // 段存在即写入 0 或 1；段不存在由 clearSlots 保持 null
        Integer adjusted = Integer.valueOf(1).equals(node.getEvidenceType()) ? 1 : 0;
        switch (segmentNo) {
            case 1:
                if (onDuty) {
                    result.setOn1ScheduledTime(scheduled);
                    result.setOn1ActualTime(actual);
                    result.setOn1Result(slotResult);
                    result.setOn1AdminAdjusted(adjusted);
                } else {
                    result.setOff1ScheduledTime(scheduled);
                    result.setOff1ActualTime(actual);
                    result.setOff1Result(slotResult);
                    result.setOff1AdminAdjusted(adjusted);
                }
                break;
            case 2:
                if (onDuty) {
                    result.setOn2ScheduledTime(scheduled);
                    result.setOn2ActualTime(actual);
                    result.setOn2Result(slotResult);
                    result.setOn2AdminAdjusted(adjusted);
                } else {
                    result.setOff2ScheduledTime(scheduled);
                    result.setOff2ActualTime(actual);
                    result.setOff2Result(slotResult);
                    result.setOff2AdminAdjusted(adjusted);
                }
                break;
            default:
                if (onDuty) {
                    result.setOn3ScheduledTime(scheduled);
                    result.setOn3ActualTime(actual);
                    result.setOn3Result(slotResult);
                    result.setOn3AdminAdjusted(adjusted);
                } else {
                    result.setOff3ScheduledTime(scheduled);
                    result.setOff3ActualTime(actual);
                    result.setOff3Result(slotResult);
                    result.setOff3AdminAdjusted(adjusted);
                }
                break;
        }
    }

    private static void clearSlots(HrAttDayResult result) {
        result.setOn1ScheduledTime(null);
        result.setOn1ActualTime(null);
        result.setOn1Result(null);
        result.setOn1AdminAdjusted(null);
        result.setOff1ScheduledTime(null);
        result.setOff1ActualTime(null);
        result.setOff1Result(null);
        result.setOff1AdminAdjusted(null);
        result.setOn2ScheduledTime(null);
        result.setOn2ActualTime(null);
        result.setOn2Result(null);
        result.setOn2AdminAdjusted(null);
        result.setOff2ScheduledTime(null);
        result.setOff2ActualTime(null);
        result.setOff2Result(null);
        result.setOff2AdminAdjusted(null);
        result.setOn3ScheduledTime(null);
        result.setOn3ActualTime(null);
        result.setOn3Result(null);
        result.setOn3AdminAdjusted(null);
        result.setOff3ScheduledTime(null);
        result.setOff3ActualTime(null);
        result.setOff3Result(null);
        result.setOff3AdminAdjusted(null);
    }
}
