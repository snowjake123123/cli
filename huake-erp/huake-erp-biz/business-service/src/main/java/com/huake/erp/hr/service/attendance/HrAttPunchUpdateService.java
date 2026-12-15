package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttPunchEventMapper;
import com.huake.erp.hr.dao.attendance.HrAttFieldPunchApplyMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.enums.attendance.HrAttEventTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttNodeResultEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 首页、预判和提交共用的打卡更新资格及待审批外勤匹配。
 */
@Service
public class HrAttPunchUpdateService {

    @Resource
    private HrAttFieldPunchApplyMapper fieldPunchApplyMapper;

    @Resource
    private HrAttPunchEventMapper punchEventMapper;

    /** 员工业务日锁内只替换指定状态的旧事实。 */
    void invalidateReplacedEvent(Long eventId, int expectedCountFlag, Long operatorId, Date now) {
        int affected = punchEventMapper.update(null, new LambdaUpdateWrapper<HrAttPunchEvent>()
                .eq(HrAttPunchEvent::getId, eventId)
                .eq(HrAttPunchEvent::getValidStatus, 1)
                .eq(HrAttPunchEvent::getCountResultFlag, expectedCountFlag)
                .set(HrAttPunchEvent::getValidStatus, 2)
                .set(HrAttPunchEvent::getInvalidReasonType, 1)
                .set(HrAttPunchEvent::getUpdateBy, operatorId)
                .set(HrAttPunchEvent::getUpdateTime, now));
        if (affected != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
    }

    /**
     * 一次查询所需业务日的待审批外勤。历史未记录节点ID时使用原节点特征匹配。
     */
    Map<Long, List<HrAttPunchEvent>> pendingEvents(SimpleUserInfo user, List<HrAttDayNode> nodes) {
        List<HrAttDayNode> requiredNodes = nodes.stream().filter(HrAttPunchFactMatcher::requiresPunch).toList();
        List<LocalDate> days = requiredNodes.stream()
                .map(node -> HrAttBusinessDate.of(node.getAttendanceDate())).distinct().toList();
        if (days.isEmpty()) {
            return Map.of();
        }
        Map<LocalDate, List<HrAttPunchEvent>> byDay = fieldPunchApplyMapper.selectPendingEvents(
                        user.getTenantId(), user.getOrgId(), user.getUserId(), days, PcsFlowStateEnum.PENDING.getCode())
                .stream().collect(Collectors.groupingBy(event -> HrAttBusinessDate.of(event.getAttendanceDate())));
        Map<Long, List<HrAttPunchEvent>> result = new HashMap<>();
        for (HrAttDayNode node : requiredNodes) {
            List<HrAttPunchEvent> matches = byDay.getOrDefault(HrAttBusinessDate.of(node.getAttendanceDate()), List.of())
                    .stream().filter(event -> matchesNode(node, event)).toList();
            if (!matches.isEmpty()) {
                result.put(node.getId(), matches);
            }
        }
        return result;
    }

    /**
     * 返回无法更新的业务原因，允许更新时为空。待审批事实保留为旧卡来源。
     */
    static ErrorCodeModel updateError(HrAttDayNode node, Date windowStart, HrAttPunchEvent effective,
                                      List<HrAttPunchEvent> pending, Date now) {
        if (!HrAttPunchFactMatcher.requiresPunch(node)) {
            return HrErrorCode.HR_ATT_PUNCH_NOT_REQUIRED;
        }
        if (effective == null && pending.isEmpty()) {
            return HrErrorCode.HR_ATT_PUNCH_UPDATE_EVENT_MISSING;
        }
        if (HrAttEventTypeEnum.ON_DUTY.getCode().equals(node.getNodeDirection())) {
            if (effective != null && !HrAttNodeResultEnum.NORMAL.getCode().equals(node.getNodeResult())) {
                return HrErrorCode.HR_ATT_PUNCH_UPDATE_ON_ABNORMAL;
            }
            Date scheduled = node.getScheduledTime();
            Date punched = effective != null ? effective.getEventTime() : pending.get(0).getEventTime();
            if (scheduled == null || punched == null) {
                return HrErrorCode.HR_ATT_PUNCH_UPDATE_ON_ABNORMAL;
            }
            if (afterScheduledMinute(now, scheduled) || afterScheduledMinute(punched, scheduled)) {
                return HrErrorCode.HR_ATT_PUNCH_UPDATE_ON_TOO_LATE;
            }
        }
        return inWindow(node, windowStart, now) ? null : HrErrorCode.HR_ATT_PUNCH_WINDOW_CLOSED;
    }

    /** 使用实际开放窗口判断，沿用整秒加班节点的窗口末端口径。 */
    static boolean inWindow(HrAttDayNode node, Date windowStart, Date now) {
        return windowStart != null && node.getWindowEnd() != null
                && !now.before(windowStart) && !HrAttDayNodeComposer.windowExpired(node, now);
    }

    /** 已绑定的节点ID优先，旧事实通过业务日内的方向、场景及应打时间定位。 */
    static boolean matchesNode(HrAttDayNode node, HrAttPunchEvent event) {
        if (event.getTargetNodeId() != null) {
            return Objects.equals(node.getId(), event.getTargetNodeId());
        }
        return Objects.equals(node.getNodeDirection(), event.getEventType())
                && Objects.equals(node.getNodeScene(), event.getTargetNodeScene())
                && Objects.equals(node.getScheduledTime(), event.getTargetScheduledTime());
    }

    /** 应上班分钟包含整分钟，跨自然日仍按完整时间比较。 */
    private static boolean afterScheduledMinute(Date time, Date scheduled) {
        return Math.floorDiv(time.getTime(), 60_000L) > Math.floorDiv(scheduled.getTime(), 60_000L);
    }
}
