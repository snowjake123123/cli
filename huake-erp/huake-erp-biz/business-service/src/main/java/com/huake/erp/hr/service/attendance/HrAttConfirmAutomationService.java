package com.huake.erp.hr.service.attendance;

import com.huake.erp.hr.dao.attendance.HrAttConfirmMapper;
import com.huake.erp.hr.entity.attendance.HrAttConfirmEmployee;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmChangeDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmOrgDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * 考勤确认定时补偿入口。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Service
@Slf4j
public class HrAttConfirmAutomationService {
    @Resource
    private HrAttConfirmMapper confirmMapper;
    @Resource
    private HrAttConfirmService confirmService;
    @Resource
    private HrAttConfirmChangeService changeService;
    @Resource
    private HrAttConfirmLinkService linkService;
    @Resource
    private HrAttConfirmMessageService attConfirmMessageService;

    /**
     * 每次处理有界批量，单人失败不影响其他人员。
     */
    public List<HrAttConfirmOrgDto> pendingOrgs() {
        return confirmMapper.selectPendingOrgs();
    }

    /**
     * 在已设置的组织安全上下文中处理到期的确认。
     */
    public int autoConfirmDue(Long orgId) {
        int completed = 0;
        for (HrAttConfirmEmployee employee : confirmMapper.selectAutoDueEmployees(orgId, 500)) {
            try {
                confirmService.autoConfirm(employee.getId(), employee.getOrgId());
                completed++;
            } catch (RuntimeException exception) {
                log.warn("考勤自动确认失败，confirmEmployeeId={}", employee.getId(), exception);
            }
        }
        return completed;
    }

    /**
     * 失败和待处理的自动撤回逐条补偿。
     */
    public int processPendingChanges(Long orgId) {
        int processed = 0;
        List<HrAttConfirmChangeDto> changes = new ArrayList<>(confirmMapper.selectPendingChanges(orgId, false, 300));
        changes.addAll(confirmMapper.selectPendingChanges(orgId, true, 100));
        for (HrAttConfirmChangeDto change : changes) {
            try {
                changeService.processOne(change.getId(), change.getOrgId());
                processed++;
            } catch (RuntimeException exception) {
                changeService.markFailed(change.getId(), change.getOrgId(), exception);
            }
        }
        return processed;
    }

    /**
     * 消息、日程及撤回取消独立补偿。
     */
    public void processLinks(Long orgId) {
        linkService.cancelWithdrawn(orgId);
        linkService.processPending(orgId);
        linkService.completeConfirmed(orgId);
        attConfirmMessageService.processPending(orgId);
    }
}
