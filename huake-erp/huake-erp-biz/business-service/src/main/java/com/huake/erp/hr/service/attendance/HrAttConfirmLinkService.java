package com.huake.erp.hr.service.attendance;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import com.huake.erp.hr.dao.attendance.HrAttConfirmMapper;
import com.huake.erp.hr.entity.attendance.HrAttConfirm;
import com.huake.erp.hr.entity.attendance.HrAttConfirmEmployee;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.entity.SysScheduleInfo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysScheduleInfoService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 考勤确认消息和日程独立补偿。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Service
@Slf4j
public class HrAttConfirmLinkService {
    @Resource
    private HrAttConfirmMapper confirmMapper;
    @Resource
    private SysScheduleInfoService scheduleInfoService;
    @Resource
    private HrAttConfirmMessageService attConfirmMessageService;
    @Resource
    private HrAttConfirmTimeService timeService;
    @Resource
    private SysUserService sysUserService;

    /**
     * 逐人联动失败只更新各自补偿状态，不改变发送状态。
     */
    public void processPending(Long orgId) {
        List<HrAttConfirmEmployee> rows = new ArrayList<>(confirmMapper.selectPendingLinks(orgId, false, 300));
        rows.addAll(confirmMapper.selectPendingLinks(orgId, true, 100));
        for (HrAttConfirmEmployee row : rows) {
            HrAttConfirmEmployee employee = confirmMapper.selectLinkEmployee(row.getId(), orgId);
            if (employee == null || employee.getSendStatus() != 2 || employee.getAutoWithdrawStatus() != 1) {
                continue;
            }
            if (employee.getScheduleFlag() == 1 && employee.getScheduleId() == null
                    && (employee.getScheduleSyncStatus() == 2 || employee.getScheduleSyncStatus() == 4)
                    && (employee.getScheduleRetryCount() == null || employee.getScheduleRetryCount() < 20)
                    && (employee.getScheduleNextRetryTime() == null || !employee.getScheduleNextRetryTime().after(new Date()))) {
                createSchedule(employee);
            }
            if (employee.getMessageBatchId() == null
                    && (employee.getMessageSyncStatus() == 2 || employee.getMessageSyncStatus() == 4)) {
                attConfirmMessageService.enqueueLegacy(employee.getId(), orgId);
            }
        }
    }

    /**
     * 撤回后清理仍有关联的旧日程。
     */
    public void cancelWithdrawn(Long orgId) {
        List<HrAttConfirmEmployee> rows = new ArrayList<>(confirmMapper.selectCancelledSchedules(orgId, false, 300));
        rows.addAll(confirmMapper.selectCancelledSchedules(orgId, true, 100));
        for (HrAttConfirmEmployee employee : rows) {
            try {
                scheduleInfoService.deleteAttendanceConfirmScheduleInfo(employee.getScheduleId(), orgId);
                confirmMapper.clearCancelledSchedule(employee.getId(), orgId, employee.getScheduleId());
            } catch (RuntimeException exception) {
                failScheduleAction(employee, exception);
            }
        }
    }

    /**
     * 员工或系统确认后，将该发送版本关联的日程标记完成。
     */
    public void completeConfirmed(Long orgId) {
        List<HrAttConfirmEmployee> rows = new ArrayList<>(confirmMapper.selectConfirmedSchedules(orgId, false, 300));
        rows.addAll(confirmMapper.selectConfirmedSchedules(orgId, true, 100));
        for (HrAttConfirmEmployee employee : rows) {
            try {
                scheduleInfoService.updateUserSelfScheduleStatus(employee.getId(),
                        BizSourceBillTypeEnum.ATTENDANCE_CONFIRM.getValue(), employee.getUserId(), false);
                confirmMapper.completeScheduleLink(employee.getId(), orgId, employee.getScheduleId());
            } catch (RuntimeException exception) {
                failScheduleAction(employee, exception);
            }
        }
    }

    /**
     * 以确认单创建人身份创建当前发送版本的日程，失败由原补偿机制重试。
     */
    private void createSchedule(HrAttConfirmEmployee employee) {
        try {
            HrAttConfirm confirm = confirmMapper.selectConfirm(employee.getConfirmId(), employee.getOrgId());
            if (confirm == null || !JHLongUtil.isNotNullOrZero(confirm.getCreateBy())) {
                throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
            }
            SysUser creator = sysUserService.getUserInfoByUserId(confirm.getCreateBy());
            if (creator == null || !Objects.equals(creator.getOrgId(), employee.getOrgId())
                    || !Objects.equals(creator.getTenantId(), employee.getTenantId())
                    || StrUtil.isBlank(creator.getRealName())) {
                throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
            }
            SecurityUserInfo creatorUser = SecurityUserInfo.build(employee.getTenantId(), employee.getOrgId(), confirm.getCreateBy());
            creatorUser.setRealName(creator.getRealName());
            SysScheduleInfo schedule = new SysScheduleInfo();
            schedule.setScheduleType(2);
            schedule.setTargetType(BizSourceBillTypeEnum.ATTENDANCE_CONFIRM.getValue());
            schedule.setTargetId(employee.getId());
            schedule.setTargetCode(employee.getStatMonth());
            schedule.setTargetShowStr(employee.getEmployeeName());
            schedule.setBusinessType(BizSourceBillTypeEnum.ATTENDANCE_CONFIRM.getValue());
            schedule.setBusinessId(employee.getId());
            schedule.setCalendarTime(employee.getScheduleTime());
            schedule.setScheduleContent(employee.getStatMonth() + "考勤确认");
            schedule.setIsRemind(true);
            // 日程服务以分钟接收提前量，使用创建时保存的小时配置换算。
            schedule.setEarlyRemindMinute(timeService.scheduleRemindMinutes(employee));
            schedule.setRemindUsers(Set.of(new UserIdName(employee.getUserId(), employee.getEmployeeName())));
            // 公共字段从线程身份自动填充；两个上下文都切换，避免任务身份或轻量缓存覆盖创建人。
            SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
            SimpleUserInfo previousSimple = SimpleUserContextHolder.getContext();
            try {
                HuakeSecurityContextHolder.setContext(creatorUser);
                SimpleUserContextHolder.setContext(SimpleUserInfo.from(creatorUser));
                scheduleInfoService.insert(schedule, creatorUser);
            } finally {
                if (previous == null) {
                    HuakeSecurityContextHolder.clearContext();
                } else {
                    HuakeSecurityContextHolder.setContext(previous);
                }
                if (previousSimple == null) {
                    SimpleUserContextHolder.clearContext();
                } else {
                    SimpleUserContextHolder.setContext(previousSimple);
                }
            }
            if (confirmMapper.updateScheduleLink(employee.getId(), employee.getOrgId(),
                    employee.getCurrentSnapshotId(), schedule.getScheduleId()) != 1) {
                scheduleInfoService.deleteAttendanceConfirmScheduleInfo(schedule.getScheduleId(), employee.getOrgId());
            }
        } catch (RuntimeException exception) {
            confirmMapper.failScheduleLink(employee.getId(), employee.getOrgId(),
                    employee.getCurrentSnapshotId(), String.valueOf(HrErrorCode.HR_ATT_CONFIRM_SCHEDULE_FAILED.getCode()));
            logScheduleFailure(employee, exception);
        }
    }

    /** 日程取消或完成失败也受退避及最大次数约束，避免占满队首。 */
    private void failScheduleAction(HrAttConfirmEmployee employee, RuntimeException exception) {
        confirmMapper.failScheduleAction(employee, String.valueOf(HrErrorCode.HR_ATT_CONFIRM_SCHEDULE_FAILED.getCode()));
        logScheduleFailure(employee, exception);
    }

    /** 重试耗尽保留失败状态和错误日志，交由管理员处理。 */
    private void logScheduleFailure(HrAttConfirmEmployee employee, RuntimeException exception) {
        if (employee.getScheduleRetryCount() != null && employee.getScheduleRetryCount() + 1 >= 20) {
            log.error("考勤确认日程重试耗尽，转人工处置，confirmEmployeeId={}", employee.getId(), exception);
        } else {
            log.warn("考勤确认日程联动失败，confirmEmployeeId={}", employee.getId(), exception);
        }
    }
}
