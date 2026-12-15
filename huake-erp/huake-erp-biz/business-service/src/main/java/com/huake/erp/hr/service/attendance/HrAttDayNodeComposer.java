package com.huake.erp.hr.service.attendance;

import cn.hutool.core.date.DateUtil;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.enums.attendance.HrAttSourceEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.security.model.SimpleUserInfo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

/**
 * 行政考勤基础班次节点组装器。
 *
 * <p>本类只负责把已装配好的考勤组、业务日期和班次时段转换为基础上下班节点，
 * 不读取数据库、不匹配打卡事实，也不处理申请覆盖。后续申请切分和节点合并统一接在该输出之后。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
public final class HrAttDayNodeComposer {

    /**
     * node_key 中的时间部分格式。
     */
    private static final DateTimeFormatter SCHEDULED_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private HrAttDayNodeComposer() {
    }

    /**
     * 节点按计划时间、方向、业务键和ID稳定排序，不依赖派生序号。
     *
     * @return 读取与计算共用的节点比较器
     */
    public static Comparator<HrAttDayNode> order() {
        return Comparator.comparing(HrAttDayNode::getScheduledTime, Comparator.nullsLast(Date::compareTo))
                .thenComparing(HrAttDayNode::getNodeDirection, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(HrAttDayNode::getNodeKey, Comparator.nullsLast(String::compareTo))
                .thenComparing(HrAttDayNode::getId, Comparator.nullsLast(Long::compareTo));
    }

    /**
     * 为读取或计算的节点派生本次列表顺序和名称，不修改节点身份或结果。
     *
     * @param nodes 原节点集合，可为空或不可变列表
     * @return 排序并填充展示属性的新列表
     */
    public static List<HrAttDayNode> describe(List<HrAttDayNode> nodes) {
        List<HrAttDayNode> ordered = nodes == null ? new ArrayList<>() : new ArrayList<>(nodes);
        ordered.sort(order());
        for (int index = 0; index < ordered.size(); index++) {
            HrAttDayNode node = ordered.get(index);
            node.setSeqNo(index + 1);
            node.setNodeName(nodeName(node.getNodeDirection()));
        }
        return ordered;
    }

    /**
     * 按方向派生节点展示名称。
     *
     * @param direction 方向：1上班 2下班
     * @return 派生名称；方向非法时为空
     */
    public static String nodeName(Integer direction) {
        if (!Integer.valueOf(1).equals(direction) && !Integer.valueOf(2).equals(direction)) {
            return null;
        }
        return Integer.valueOf(1).equals(direction) ? "上班" : "下班";
    }

    /**
     * 按班次时段生成基础上下班节点。
     *
     * @param context    已装配的员工业务日上下文
     * @param user       当前用户
     * @param segments   当前班次时段，调用方需按 segmentNo 升序传入
     * @param createTime 本次计算生成节点的创建时间
     * @return 基础节点列表；没有有效班次时返回空列表
     */
    public static List<HrAttDayNode> composeBaseNodes(HrAttPunchDayContext context, SimpleUserInfo user,
                                                      List<HrAttShiftSegment> segments, Date createTime) {
        HrAttShift shift = context == null || context.getDayRule() == null
                ? null : context.getDayRule().getShift();
        if (shift == null || context.getGroup() == null || context.getBusinessDate() == null
                || segments == null || segments.isEmpty()) {
            return new ArrayList<>();
        }
        List<HrAttDayNode> nodes = new ArrayList<>();
        int seq = 1;
        int workPairNo = 1;
        boolean firstOn = true;
        for (HrAttShiftSegment segment : segments) {
            Date onTime = combine(context.getBusinessDate(), segment.getOnTime(), false);
            Date offTime = combine(context.getBusinessDate(), segment.getOffTime(),
                    Integer.valueOf(1).equals(segment.getOffNextDayFlag()));
            if (Integer.valueOf(1).equals(segment.getOnPunchFlag())) {
                int allowance = firstOn ? HrAttPunchFactMatcher.lateAllowance(shift, context.getPreviousLateAllowanceMinutes()) : 0;
                HrAttDayNode node = newNode(context, user, onTime,
                        DateUtil.offsetMinute(onTime, -zero(segment.getOnEarlyMinutes())),
                        DateUtil.offsetMinute(onTime, zero(segment.getOnAbsentMinutes()) + allowance), createTime);
                firstOn = false;
                node.setSeqNo(seq++);
                node.setNodeDirection(1);
                node.setNodeName("上班");
                setPairMetadata(node, segment, workPairNo);
                nodes.add(node);
            }
            if (Integer.valueOf(1).equals(segment.getOffPunchFlag())) {
                HrAttDayNode node = newNode(context, user, offTime, onTime,
                        DateUtil.offsetMinute(offTime, zero(segment.getOffDelayMinutes())), createTime);
                node.setSeqNo(seq++);
                node.setNodeDirection(2);
                node.setNodeName("下班");
                setPairMetadata(node, segment, workPairNo);
                nodes.add(node);
            }
            workPairNo++;
        }
        return nodes;
    }

    /**
     * 为节点生成稳定业务键。
     *
     * <p>键格式 {@code N:{方向}:{yyyyMMddHHmm}}，与「同一分钟、同卡类型合并为一个节点」
     * 的既有口径一致：同方向同分钟必然是同一节点，不同分钟必是不同节点。</p>
     *
     * <p><b>调用时机必须在「节点合并完成后、事实匹配之前」。</b>
     * 事实匹配中的下班联动（{@code adjustOffTime}）会改写 scheduledTime，
     * 若在平移之后生成键，键就会随打卡事实漂移，重算仍会导致节点 id 变化。
     * 本方法在平移之前调用，键只由班次配置与申请覆盖决定，与打卡事实无关。</p>
     *
     * <p>第三步接入申请覆盖后，合并可能改变节点集合，届时需再次调用本方法重新赋键。</p>
     *
     * @param nodes 节点列表，可为空
     * @return 入参列表，便于链式调用
     */
    public static List<HrAttDayNode> assignNodeKeys(List<HrAttDayNode> nodes) {
        if (nodes == null) {
            return List.of();
        }
        for (HrAttDayNode node : nodes) {
            node.setNodeKey(isUnscheduledOvertime(node) ? unscheduledOvertimeKey(node.getNodeDirection())
                    : buildNodeKey(node.getNodeDirection(), node.getScheduledTime()));
        }
        return nodes;
    }

    /** 无计划时间的非工作日加班节点。 */
    static boolean isUnscheduledOvertime(HrAttDayNode node) {
        return Integer.valueOf(2).equals(node.getNodeScene()) && node.getScheduledTime() == null;
    }

    /** 员工业务日内按方向保留同一节点身份。 */
    static String unscheduledOvertimeKey(Integer direction) {
        return "OT:" + direction;
    }

    /** 下班打卡须晚于该业务日的有效上班事实，节点保存的规则窗口仍为整天。 */
    static Date effectiveWindowStart(HrAttDayNode node, List<HrAttDayNode> nodes) {
        if (!isUnscheduledOvertime(node) || !Integer.valueOf(2).equals(node.getNodeDirection())
                || Integer.valueOf(1).equals(node.getExemptFlag())) {
            return node.getWindowStart();
        }
        return nodes.stream().filter(HrAttDayNodeComposer::isUnscheduledOvertime)
                .filter(on -> Integer.valueOf(1).equals(on.getNodeDirection())
                        && HrAttBusinessDate.isSameDay(on.getAttendanceDate(), node.getAttendanceDate()))
                .filter(HrAttDayCalculator::hasAttendancePunch)
                .map(on -> new Date((on.getActualTime().getTime() / 1000 + 1) * 1000))
                .findFirst().orElse(null);
    }

    /** 无计划加班节点的整秒窗口包含结束时刻所在的一整秒。 */
    static boolean windowExpired(HrAttDayNode node, Date time) {
        Date end = node.getWindowEnd();
        return end != null && (isUnscheduledOvertime(node)
                ? time.getTime() / 1000 > end.getTime() / 1000 : time.after(end));
    }

    /**
     * 生成单个节点的稳定业务键。
     *
     * @param direction 节点方向：1上班 2下班
     * @param scheduled 计划时间
     * @return 业务键；方向或计划时间为空时返回 null
     */
    public static String buildNodeKey(Integer direction, Date scheduled) {
        if (direction == null || scheduled == null) {
            return null;
        }
        return "N:" + direction + ":"
                + SCHEDULED_TIME_FORMAT.format(LocalDateTime.ofInstant(
                scheduled.toInstant(), HrAttBusinessDate.ZONE));
    }

    /**
     * 判断节点是否有效，兼容旧缓存中尚无有效标记的节点。
     *
     * @param node 节点
     * @return 是否有效
     */
    public static boolean isValid(HrAttDayNode node) {
        return node != null && !Integer.valueOf(0).equals(node.getValidFlag());
    }

    /**
     * 清空当前计算结果，不删除原始打卡事实。
     *
     * @param node 待重新计算的节点
     */
    public static void clearResult(HrAttDayNode node) {
        node.setActualTime(null);
        node.setNodeResult(null);
        node.setEvidenceType(null);
        node.setEvidenceId(null);
        node.setLateMinutes(0);
        node.setEarlyMinutes(0);
    }

    /**
     * 保留节点身份与计划，将节点置为无效并清空结果。
     *
     * @param node 不再参与当前有效计划的节点
     */
    public static void invalidate(HrAttDayNode node) {
        node.setValidFlag(0);
        node.setExemptFlag(0);
        node.setExemptType(null);
        clearResult(node);
    }

    private static HrAttDayNode newNode(HrAttPunchDayContext context, SimpleUserInfo user,
                                        Date scheduled, Date start, Date end, Date createTime) {
        HrAttDayNode node = new HrAttDayNode();
        node.setUserId(user.getUserId());
        node.setEmployeeId(context.getOwner() == null ? null : context.getOwner().getEmployeeId());
        node.setAttendanceDate(context.getBusinessDate());
        node.setNodeScene(1);
        node.setNodeSource(1);
        node.setScheduledTime(scheduled);
        node.setShiftScheduledTime(scheduled);
        node.setGroupVersionId(context.getGroupVersionId());
        node.setWindowStart(start);
        node.setWindowEnd(end);
        node.setExemptFlag(0);
        node.setLateMinutes(0);
        node.setEarlyMinutes(0);
        node.setSource(HrAttSourceEnum.NATIVE.getCode());
        node.setCreateTime(createTime);
        node.setOrgId(user.getOrgId());
        node.setTenantId(user.getTenantId());
        return node;
    }

    private static void setPairMetadata(HrAttDayNode node, HrAttShiftSegment segment, int workPairNo) {
        node.setSegmentNo(segment.getSegmentNo());
        node.setWorkPairNo(workPairNo);
    }

    private static Date combine(Date day, Date time, boolean nextDay) {
        return HrAttBusinessDate.at(day, time, nextDay);
    }

    private static int zero(Integer value) {
        return value == null ? 0 : value;
    }
}
