package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.enums.attendance.HrAttEventTypeEnum;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 员工业务日有效打卡事实索引。
 *
 * <p>结构重建按同方向、节点计划时间与有效事实时间顺序一一匹配；非重建优先沿用
 * 已有节点证据，其次保留提交目标。重建时上下班均顺序取卡，非重建仍上班取最早、下班取最晚。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
final class HrAttPunchFactIndex {

    /**
     * 当前有效需卡节点，用于非重建时校验已有归属和提交目标。
     */
    private final Map<String, HrAttDayNode> activeNodes = new LinkedHashMap<>();

    /**
     * 非重建时已落库的普通事实归属，避免迁移后的事实被旧提交目标拉回。
     */
    private final Map<Long, String> currentNodeKeys = new HashMap<>();
    private final Map<Long, String> nodeKeysById = new HashMap<>();

    /**
     * 各方向下一条可用事实的位置；重建匹配只向后推进，避免后续节点取回更早事实。
     */
    private final Map<Integer, Integer> nextFactIndices = new HashMap<>();

    /**
     * 仅申请和配置重建允许普通事实跨节点重新分配。
     */
    private boolean reassign;

    private final List<HrAttPunchEvent> onFacts = new ArrayList<>();

    private final List<HrAttPunchEvent> offFacts = new ArrayList<>();

    private final Map<Long, HrAttPunchEvent> makeUpById = new HashMap<>();

    /**
     * 已经归属到稳定节点键的补卡，在应下班时间平移后仍优先匹配同一节点。
     */
    private final Map<String, List<HrAttPunchEvent>> currentMakeUps = new HashMap<>();

    private HrAttPunchFactIndex(List<HrAttPunchEvent> facts) {
        if (CollUtil.isEmpty(facts)) {
            return;
        }
        // 只让有效且可计入结果的事实参与匹配，更新前已失效的旧卡不能再次挂接。
        List<HrAttPunchEvent> orderedFacts = new ArrayList<>(facts.stream()
                .filter(Objects::nonNull)
                .filter(fact -> Integer.valueOf(1).equals(fact.getValidStatus())
                        && Integer.valueOf(1).equals(fact.getCountResultFlag())
                        && fact.getEventTime() != null).toList());
        orderedFacts.sort(Comparator.comparing(HrAttPunchEvent::getEventTime,
                Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(HrAttPunchEvent::getId, Comparator.nullsLast(Comparator.naturalOrder())));
        for (HrAttPunchEvent fact : orderedFacts) {
            if (HrAttEventTypeEnum.ON_DUTY.getCode().equals(fact.getEventType())) {
                onFacts.add(fact);
            } else if (HrAttEventTypeEnum.OFF_DUTY.getCode().equals(fact.getEventType())) {
                offFacts.add(fact);
            } else if (HrAttEventTypeEnum.MAKE_UP.getCode().equals(fact.getEventType())) {
                makeUpById.put(fact.getId(), fact);
            }
        }
    }

    /**
     * 创建事实索引。
     *
     * @param facts 当日有效打卡事实
     * @return 事实索引
     */
    static HrAttPunchFactIndex build(List<HrAttPunchEvent> facts) {
        return new HrAttPunchFactIndex(facts);
    }

    /**
     * 建立当前结构的目标索引，已存在的目标节点优先保留其原始事实。
     *
     * @param facts 有效事实
     * @param nodes 当前节点结构
     * @return 事实索引
     */
    static HrAttPunchFactIndex build(List<HrAttPunchEvent> facts, List<HrAttDayNode> nodes) {
        return build(facts, nodes, List.of(), false);
    }

    /**
     * 根据重建权限建立事实归属，不改写原始事实的提交目标。
     *
     * @param facts 有效事实
     * @param nodes 本次节点结构
     * @param existingNodes 已落库节点及证据
     * @param reassign 是否允许按新结构重新分配普通事实
     * @return 事实索引
     */
    static HrAttPunchFactIndex build(List<HrAttPunchEvent> facts, List<HrAttDayNode> nodes,
                                    List<HrAttDayNode> existingNodes, boolean reassign) {
        HrAttPunchFactIndex index = new HrAttPunchFactIndex(facts);
        index.reassign = reassign;
        if (CollUtil.isNotEmpty(nodes)) {
            nodes.stream().filter(HrAttPunchFactMatcher::requiresPunch).sorted(HrAttDayNodeComposer.order())
                    .forEach(node -> index.activeNodes.put(node.getNodeKey(), node));
        }
        if (CollUtil.isNotEmpty(existingNodes)) {
            for (HrAttDayNode node : existingNodes) {
                if (node.getId() != null && node.getNodeKey() != null) {
                    index.nodeKeysById.put(node.getId(), node.getNodeKey());
                }
                if (!HrAttPunchFactMatcher.requiresPunch(node) || !index.activeNodes.containsKey(node.getNodeKey())) {
                    continue;
                }
                if (!reassign && node.getActualTime() != null && node.getEvidenceId() != null
                        && Integer.valueOf(3).equals(node.getEvidenceType())) {
                    index.currentNodeKeys.put(node.getEvidenceId(), node.getNodeKey());
                } else if (Integer.valueOf(2).equals(node.getEvidenceType())) {
                    HrAttPunchEvent makeUp = index.makeUpById.get(node.getEvidenceId());
                    if (makeUp != null && makeUp.getTargetNodeId() == null && makeUp.getPatchApplyId() == null) {
                        index.bindMakeUp(node, makeUp);
                    }
                }
            }
            index.bindTargetedMakeUps(nodes, existingNodes);
        }
        return index;
    }

    /**
     * 新补卡只沿用持久化节点 ID 对应的稳定键，避免重算时落到同一时刻的其他节点。
     */
    private void bindTargetedMakeUps(List<HrAttDayNode> nodes, List<HrAttDayNode> existingNodes) {
        if (CollUtil.isEmpty(nodes) || makeUpById.isEmpty()
                || existingNodes.stream().anyMatch(node -> node.getNodeKey() == null || node.getNodeKey().isEmpty())) {
            return;
        }
        Set<String> validKeys = nodes.stream().filter(HrAttDayNodeComposer::isValid)
                .map(HrAttDayNode::getNodeKey).collect(Collectors.toSet());
        Map<Long, HrAttDayNode> nodesById = new HashMap<>();
        for (HrAttDayNode node : existingNodes) {
            if (node.getId() != null && HrAttDayNodeComposer.isValid(node) && validKeys.contains(node.getNodeKey())) {
                nodesById.put(node.getId(), node);
            }
        }
        for (HrAttPunchEvent fact : makeUpById.values()) {
            HrAttDayNode node = nodesById.get(fact.getTargetNodeId());
            if (node != null && Objects.equals(node.getNodeDirection(), fact.getTargetNodeDirection())) {
                bindMakeUp(node, fact);
            }
        }
    }

    /**
     * 第二轮从各方向的首条事实重新查找，已经使用的事实仍由调用方排除。
     */
    void restartSequentialSelection() {
        nextFactIndices.clear();
    }

    private void bindMakeUp(HrAttDayNode node, HrAttPunchEvent fact) {
        currentMakeUps.computeIfAbsent(node.getNodeKey(), key -> new ArrayList<>()).add(fact);
    }

    /**
     * 按节点窗口选择一条未消费事实。
     *
     * @param node 待匹配节点
     * @param consumed 已被其他节点使用的事实ID
     * @return 命中的事实；没有可用事实时返回空
     */
    HrAttPunchEvent select(HrAttDayNode node, Set<Long> consumed) {
        if (node.getWindowStart() == null || node.getWindowEnd() == null) {
            return null;
        }
        List<HrAttPunchEvent> bound = currentMakeUps.getOrDefault(node.getNodeKey(), List.of());
        List<HrAttPunchEvent> preferred = bound.stream()
                .filter(fact -> !consumed.contains(fact.getId()))
                .filter(fact -> fact.getTargetNodeId() != null || (!fact.getEventTime().before(node.getWindowStart())
                        && !fact.getEventTime().after(node.getWindowEnd())))
                .sorted(Comparator.comparing(HrAttPunchEvent::getEventTime)
                        .thenComparing(HrAttPunchEvent::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        if (!preferred.isEmpty()) {
            return Integer.valueOf(1).equals(node.getNodeDirection())
                    ? preferred.get(0) : preferred.get(preferred.size() - 1);
        }
        return selectRegular(node, consumed);
    }

    /**
     * 按现有目标归属和窗口选普通打卡，弹性下班也使用该事实。
     */
    HrAttPunchEvent selectRegular(HrAttDayNode node, Set<Long> consumed) {
        List<HrAttPunchEvent> regular = source(node);
        if (reassign) {
            return selectSequential(node, regular, consumed);
        }
        HrAttPunchEvent first = null;
        HrAttPunchEvent last = null;
        HrAttPunchEvent targetedFirst = null;
        HrAttPunchEvent targetedLast = null;
        int regularIndex = lowerBound(regular, node.getWindowStart());
        // 补卡只在上方精确目标分支消费，不能退化为其他场景或方向的普通事实。
        while (inWindow(regular, regularIndex, node.getWindowEnd())) {
            HrAttPunchEvent fact = regular.get(regularIndex++);
            if (consumed.contains(fact.getId()) || !assignedTo(node, fact)) {
                continue;
            }
            if (first == null) {
                first = fact;
            }
            last = fact;
            if (Objects.equals(currentNodeKeys.get(fact.getId()), node.getNodeKey()) || targeted(node, fact)) {
                if (targetedFirst == null) {
                    targetedFirst = fact;
                }
                targetedLast = fact;
            }
        }
        if (targetedFirst != null) {
            return Integer.valueOf(1).equals(node.getNodeDirection()) ? targetedFirst : targetedLast;
        }
        return Integer.valueOf(1).equals(node.getNodeDirection()) ? first : last;
    }

    /**
     * 非重建保留当前归属或原提交目标，不能把已迁移的事实拉回旧目标。
     *
     * @param node 待匹配节点
     * @param fact 普通上下班事实
     * @return 事实是否归属本节点
     */
    private boolean assignedTo(HrAttDayNode node, HrAttPunchEvent fact) {
        if (HrAttDayNodeComposer.isUnscheduledOvertime(node)) {
            return Integer.valueOf(2).equals(fact.getTargetNodeScene())
                    && (fact.getTargetNodeId() == null
                    || Objects.equals(node.getNodeKey(), nodeKeysById.get(fact.getTargetNodeId())));
        }
        if (targetsUnscheduledOvertime(fact)) {
            return false;
        }
        String currentKey = currentNodeKeys.get(fact.getId());
        String targetKey = currentKey == null
                ? HrAttDayNodeComposer.buildNodeKey(fact.getEventType(), fact.getTargetScheduledTime()) : currentKey;
        return targetKey == null || !activeNodes.containsKey(targetKey) || Objects.equals(targetKey, node.getNodeKey());
    }

    /**
     * 重建时为当前节点选取同方向最早的合法事实，成功后只向后匹配。
     *
     * <p>窗口按事实发生时间判断；不以重算时刻排除历史窗口。补卡在精确目标分支
     * 优先占位，不消耗普通事实序列；无匹配时保留事实供后续节点判断。</p>
     *
     * @param node 按计划时间顺序处理的节点
     * @param facts 同方向、按时间和ID升序排列的有效普通事实
     * @param consumed 已使用的事实ID
     * @return 最早可用事实，没有合法事实时为空
     */
    private HrAttPunchEvent selectSequential(HrAttDayNode node, List<HrAttPunchEvent> facts, Set<Long> consumed) {
        int index = Math.max(nextFactIndices.getOrDefault(node.getNodeDirection(), 0),
                lowerBound(facts, node.getWindowStart()));
        while (inWindow(facts, index, node.getWindowEnd())) {
            HrAttPunchEvent fact = facts.get(index++);
            if (!consumed.contains(fact.getId()) && HrAttPunchFactMatcher.matchedByEvent(node, fact)
                    && (!(HrAttDayNodeComposer.isUnscheduledOvertime(node)
                    || targetsUnscheduledOvertime(fact))
                    || assignedTo(node, fact))) {
                nextFactIndices.put(node.getNodeDirection(), index);
                return fact;
            }
        }
        return null;
    }

    private boolean targetsUnscheduledOvertime(HrAttPunchEvent fact) {
        return Integer.valueOf(2).equals(fact.getTargetNodeScene())
                && fact.getTargetNodeId() != null && fact.getTargetScheduledTime() == null;
    }

    private boolean inWindow(List<HrAttPunchEvent> facts, int index, Date windowEnd) {
        return index < facts.size() && facts.get(index).getEventTime() != null
                && !facts.get(index).getEventTime().after(windowEnd);
    }

    private int lowerBound(List<HrAttPunchEvent> facts, Date windowStart) {
        int low = 0;
        int high = facts.size();
        while (low < high) {
            int mid = (low + high) >>> 1;
            Date eventTime = facts.get(mid).getEventTime();
            if (eventTime == null || eventTime.before(windowStart)) {
                low = mid + 1;
            } else {
                high = mid;
            }
        }
        return low;
    }

    private List<HrAttPunchEvent> source(HrAttDayNode node) {
        if (Integer.valueOf(1).equals(node.getNodeDirection())) {
            return onFacts;
        }
        if (Integer.valueOf(2).equals(node.getNodeDirection())) {
            return offFacts;
        }
        return List.of();
    }

    private boolean targeted(HrAttDayNode node, HrAttPunchEvent fact) {
        return Objects.equals(fact.getTargetScheduledTime(), node.getScheduledTime())
                && Objects.equals(fact.getTargetNodeScene(), node.getNodeScene());
    }

}
