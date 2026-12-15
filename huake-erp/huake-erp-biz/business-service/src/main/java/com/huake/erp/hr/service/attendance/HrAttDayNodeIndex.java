package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 员工业务日节点的内存索引。
 *
 * <p>优先使用持久班次段号，按节点对象建立索引，不把派生列表序号作为身份，
 * 供窗口计算、弹性班处理和事实匹配复用，避免每个节点重复扫描全部节点与班次段。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
final class HrAttDayNodeIndex {

    private final Map<HrAttDayNode, HrAttShiftSegment> segmentByNode = new IdentityHashMap<>();

    private final Map<HrAttShiftSegment, HrAttDayNode> onNodeBySegment = new IdentityHashMap<>();

    private Integer firstOnSegmentNo;

    private Integer lastOffSegmentNo;

    private final List<HrAttDayNode> onNodes;

    private final List<HrAttDayNode> offNodes;

    private HrAttDayNodeIndex(List<HrAttDayNode> onNodes, List<HrAttDayNode> offNodes) {
        this.onNodes = onNodes;
        this.offNodes = offNodes;
    }

    /**
     * 一次建立节点与班次段的内存关系。
     *
     * @param nodes 节点集合
     * @param segments 当日班次段，按段号排序
     * @return 节点索引
     */
    static HrAttDayNodeIndex build(List<HrAttDayNode> nodes, List<HrAttShiftSegment> segments) {
        List<HrAttDayNode> onNodes = new ArrayList<>();
        List<HrAttDayNode> offNodes = new ArrayList<>();
        List<HrAttShiftSegment> onSegments = new ArrayList<>();
        List<HrAttShiftSegment> offSegments = new ArrayList<>();
        if (CollUtil.isNotEmpty(segments)) {
            for (HrAttShiftSegment segment : segments) {
                if (Integer.valueOf(1).equals(segment.getOnPunchFlag())) {
                    onSegments.add(segment);
                }
                if (Integer.valueOf(1).equals(segment.getOffPunchFlag())) {
                    offSegments.add(segment);
                }
            }
        }
        onSegments.sort(Comparator.comparing(HrAttShiftSegment::getSegmentNo,
                Comparator.nullsLast(Integer::compareTo)));
        offSegments.sort(Comparator.comparing(HrAttShiftSegment::getSegmentNo,
                Comparator.nullsLast(Integer::compareTo)));
        Map<Integer, HrAttShiftSegment> segmentByNo = new HashMap<>();
        Map<HrAttShiftSegment, Integer> pairBySegment = new IdentityHashMap<>();
        if (CollUtil.isNotEmpty(segments)) {
            List<HrAttShiftSegment> orderedSegments = new ArrayList<>(segments);
            orderedSegments.sort(Comparator.comparing(HrAttShiftSegment::getSegmentNo,
                    Comparator.nullsLast(Integer::compareTo)));
            for (int i = 0; i < orderedSegments.size(); i++) {
                HrAttShiftSegment segment = orderedSegments.get(i);
                segmentByNo.put(segment.getSegmentNo(), segment);
                pairBySegment.put(segment, i + 1);
            }
        }

        HrAttDayNodeIndex index = new HrAttDayNodeIndex(onNodes, offNodes);
        index.firstOnSegmentNo = onSegments.isEmpty() ? null : onSegments.get(0).getSegmentNo();
        index.lastOffSegmentNo = offSegments.isEmpty() ? null : offSegments.get(offSegments.size() - 1).getSegmentNo();
        List<HrAttDayNode> orderedNodes = nodes == null ? new ArrayList<>()
                : new ArrayList<>(nodes.stream().filter(HrAttDayNodeComposer::isValid).toList());
        orderedNodes.sort(HrAttDayNodeComposer.order());
        int onIndex = 0;
        int offIndex = 0;
        for (HrAttDayNode node : orderedNodes) {
            // 申请节点使用生成时确定的所属段计算窗口，不按列表序号猜测，也不参与弹性平移。
            if (!Integer.valueOf(1).equals(node.getNodeSource())) {
                // 推移的原上班点仍控制本段下班窗口，但按申请边界阈值判定，不参与班次弹性平移。
                HrAttShiftSegment movedSegment = segmentByNo.get(node.getSegmentNo());
                index.segmentByNode.put(node, movedSegment);
                if (movedSegment != null && node.getShiftScheduledTime() != null
                        && Integer.valueOf(1).equals(node.getNodeDirection())) {
                    index.onNodeBySegment.put(movedSegment, node);
                }
                continue;
            }
            restoreSegment(node, segments);
            if (Integer.valueOf(1).equals(node.getNodeDirection())) {
                onNodes.add(node);
                HrAttShiftSegment segment = segmentByNo.get(node.getSegmentNo());
                boolean sequential = false;
                if (segment == null && onIndex < onSegments.size()) {
                    segment = onSegments.get(onIndex);
                    sequential = true;
                }
                index.segmentByNode.put(node, segment);
                if (segment != null) {
                    applyMetadata(node, segment, pairBySegment.get(segment));
                    index.onNodeBySegment.put(segment, node);
                }
                if (node.getSegmentNo() == null || sequential) {
                    onIndex++;
                }
            } else if (Integer.valueOf(2).equals(node.getNodeDirection())) {
                offNodes.add(node);
                HrAttShiftSegment segment = segmentByNo.get(node.getSegmentNo());
                boolean sequential = false;
                if (segment == null && offIndex < offSegments.size()) {
                    segment = offSegments.get(offIndex);
                    sequential = true;
                }
                index.segmentByNode.put(node, segment);
                if (segment != null) {
                    applyMetadata(node, segment, pairBySegment.get(segment));
                }
                if (node.getSegmentNo() == null || sequential) {
                    offIndex++;
                }
            }
        }
        return index;
    }

    /**
     * 查询节点对应的班次段。
     *
     * @param node 节点
     * @return 班次段，无法关联时返回空
     */
    HrAttShiftSegment segmentOf(HrAttDayNode node) {
        return node == null ? null : segmentByNode.get(node);
    }

    /**
     * 判断节点是否为当天第一个上班节点。
     *
     * @param node 节点
     * @return 是否为首个上班节点
     */
    boolean firstOnNode(HrAttDayNode node) {
        return node != null && Integer.valueOf(1).equals(node.getNodeDirection())
                && Integer.valueOf(1).equals(node.getNodeSource())
                && firstOnSegmentNo != null && Objects.equals(firstOnSegmentNo, node.getSegmentNo());
    }

    /**
     * 根据班次段反查对应的上班节点。
     *
     * @param segment 班次段
     * @return 上班节点，未配置上班打卡时返回空
     */
    HrAttDayNode onNodeOf(HrAttShiftSegment segment) {
        return onNodeBySegment.get(segment);
    }

    /**
     * 查询当天最后一个下班节点。
     *
     * @return 最后一个下班节点，未配置下班打卡时返回空
     */
    HrAttDayNode lastOffNode() {
        return offNodes.stream().filter(node -> Objects.equals(lastOffSegmentNo, node.getSegmentNo()))
                .findFirst().orElse(null);
    }

    private static void restoreSegment(HrAttDayNode node, List<HrAttShiftSegment> segments) {
        if (node.getSegmentNo() != null || CollUtil.isEmpty(segments) || node.getNodeKey() == null) {
            return;
        }
        for (HrAttShiftSegment segment : segments) {
            boolean on = Integer.valueOf(1).equals(node.getNodeDirection());
            String key = HrAttDayNodeComposer.buildNodeKey(node.getNodeDirection(),
                    HrAttDayTimeRanges.at(node.getAttendanceDate(), on ? segment.getOnTime() : segment.getOffTime(),
                            !on && Integer.valueOf(1).equals(segment.getOffNextDayFlag())));
            if (Objects.equals(key, node.getNodeKey())) {
                node.setSegmentNo(segment.getSegmentNo());
                return;
            }
        }
    }

    private static void applyMetadata(HrAttDayNode node, HrAttShiftSegment segment, Integer workPairNo) {
        node.setSegmentNo(segment.getSegmentNo());
        node.setWorkPairNo(workPairNo);
    }

}
