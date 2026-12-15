package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrEmployeeFileMapper;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.HrEmployeeFileJob;
import com.huake.erp.hr.enums.HrEmploymentStatusEnum;
import com.huake.erp.hr.event.HrEmployeeStatusChangedEvent;
import com.huake.erp.hr.service.attendance.HrAttPersonnelChangeService;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.event.UserEmployeeResignRequestedEvent;
import com.huake.erp.user.service.SysUserExpansionService;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 员工离职与组织用户禁用的同步联动，任职状态和账号权限保持独立。
 *
 * @author lwk
 * @since 2026-11-10
 */
@Slf4j
@Service
public class HrEmployeeUserLifecycleService {
    @Resource
    private HrEmployeeFileMapper employeeMapper;
    @Resource
    private HrEmployeeFileJobService jobService;
    @Resource
    private HrEmployeeLeaveService leaveService;
    @Resource
    private HrAttPersonnelChangeService attendancePersonnel;
    @Resource
    private SysUserExpansionService userExpansionService;
    @Resource
    private SysUserService userService;

    /**
     * 明确勾选同步离职时，先校验整批关联员工，再在原事务禁用用户并办理员工离职。
     *
     * @param event 用户禁用且同步离职的本地请求
     */
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void onResignRequested(UserEmployeeResignRequestedEvent event) {
        // 1. 与人事离职入口采用相同锁顺序，离职申请冲突必须在修改用户状态之前返回。
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (!Objects.equals(simpleUser.getTenantId(), event.getTenantId())
                || !Objects.equals(simpleUser.getOrgId(), event.getOrgId())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        log.info("用户禁用同步离职开始，orgId={}，users={}", event.getOrgId(), event.getUserIds().size());
        attendancePersonnel.lock(event.getTenantId(), event.getOrgId());
        List<Long> employeeIds = employeeMapper.selectList(new LambdaQueryWrapper<HrEmployeeFileBase>()
                        .eq(HrEmployeeFileBase::getOrgId, event.getOrgId())
                        .in(HrEmployeeFileBase::getUserId, event.getUserIds()).last("FOR SHARE")).stream()
                .map(HrEmployeeFileBase::getId).toList();
        leaveService.assertNoPendingLeave(event.getOrgId(), employeeIds);
        Date leaveDate = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(new Date()));
        List<HrEmployeeFileJob> jobs = pendingJobs(event.getOrgId(), employeeIds, leaveDate);
        // 2. 复用完整用户禁用链路；此处使用原请求类型，不会再次请求员工离职。
        disableUsers(event.getUserIds());
        jobService.resignEmployees(event.getOrgId(), jobs, leaveDate);
        if (!jobs.isEmpty()) {
            attendancePersonnel.refresh(event.getTenantId(), event.getOrgId(),
                    jobs.stream().map(HrEmployeeFileJob::getEmployeeId).toList(), true);
        }
        event.complete();
        log.info("用户禁用同步离职完成，orgId={}，users={}，employees={}",
                event.getOrgId(), event.getUserIds().size(), jobs.size());
    }

    /**
     * 任职状态实际落为离职后，只禁用同组织仍启用的绑定用户，不反向触发员工离职。
     * 先禁用用户再处理设备绑定，保持用户行锁在设备绑定行锁之前。
     *
     * @param event 当前租户组织内已落账的员工任职状态事件
     */
    @Order(Ordered.HIGHEST_PRECEDENCE)
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void onEmployeeStatusChanged(HrEmployeeStatusChangedEvent event) {
        if (event.getEmployeeIds().isEmpty()) {
            return;
        }
        // 1. 定时生效也可进入此处；安装事件的可信组织上下文，结束后恢复原调用方。
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        boolean installed = previous == null || !Objects.equals(previous.getTenantId(), event.getTenantId())
                || !Objects.equals(previous.getOrgId(), event.getOrgId());
        try {
            if (installed) {
                SecurityUtil.setUser(SecurityUserInfo.build(event.getTenantId(), event.getOrgId(), CommonConstants.SYSTEM_BY));
            }
            List<HrEmployeeFileJob> resigned = jobService.list(new LambdaQueryWrapper<HrEmployeeFileJob>()
                    .eq(HrEmployeeFileJob::getOrgId, event.getOrgId())
                    .in(HrEmployeeFileJob::getEmployeeId, event.getEmployeeIds())
                    .eq(HrEmployeeFileJob::getEmployeeStatus, HrEmploymentStatusEnum.RESIGNED.getVal()).last("FOR SHARE"));
            if (resigned.isEmpty()) {
                return;
            }
            Set<Long> users = employeeMapper.selectList(new LambdaQueryWrapper<HrEmployeeFileBase>()
                            .eq(HrEmployeeFileBase::getOrgId, event.getOrgId())
                            .in(HrEmployeeFileBase::getId, resigned.stream().map(HrEmployeeFileJob::getEmployeeId).toList())
                            .last("FOR SHARE"))
                    .stream().map(HrEmployeeFileBase::getUserId).filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toSet());
            if (users.isEmpty()) {
                return;
            }
            // 2. 仅处理仍启用的用户，组合禁用流程已改过用户状态时自然终止双向联动。
            List<Long> enabled = userService.list(new LambdaQueryWrapper<SysUser>()
                            .eq(SysUser::getOrgId, event.getOrgId()).in(SysUser::getUserId, users)
                            .eq(SysUser::getUserStatus, EnableDisableEnum.ENABLE.getValue()).last("FOR SHARE")).stream()
                    .map(SysUser::getUserId).toList();
            if (!enabled.isEmpty()) {
                disableUsers(enabled);
                log.info("员工离职自动禁用用户完成，orgId={}，users={}", event.getOrgId(), enabled.size());
            }
        } finally {
            if (installed) {
                SecurityUtil.clearUser();
                if (previous != null) {
                    SecurityUtil.setUser(previous);
                }
            }
        }
    }

    /**
     * 在禁用前校验关联员工工作信息，已离职员工跳过且不覆盖原离职日期。
     */
    private List<HrEmployeeFileJob> pendingJobs(Long orgId, List<Long> employeeIds, Date leaveDate) {
        if (employeeIds.isEmpty()) {
            return List.of();
        }
        List<HrEmployeeFileJob> jobs = jobService.list(new LambdaQueryWrapper<HrEmployeeFileJob>()
                .eq(HrEmployeeFileJob::getOrgId, orgId).in(HrEmployeeFileJob::getEmployeeId, employeeIds).last("FOR SHARE"));
        if (jobs.size() != employeeIds.size()) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_STATUS_ERROR);
        }
        List<HrEmployeeFileJob> pending = jobs.stream()
                .filter(job -> !Objects.equals(job.getEmployeeStatus(), HrEmploymentStatusEnum.RESIGNED.getVal())).toList();
        if (pending.stream().anyMatch(job -> job.getEmployeeStatus() == null || job.getEntryDate() != null
                && HrAttBusinessDate.of(job.getEntryDate()).isAfter(HrAttBusinessDate.of(leaveDate)))) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_STATUS_ERROR);
        }
        return pending;
    }

    /**
     * 复用现有默认组织、认证、签名、设备与销售目标联动，不调用仅改状态的底层方法。
     */
    private void disableUsers(List<Long> userIds) {
        EnableOrDisableReqVo request = new EnableOrDisableReqVo();
        request.setIdList(userIds);
        request.setStatus(EnableDisableEnum.DISABLE.getValue());
        BaseResult<Integer> result = userExpansionService.enableOrDisable(request);
        if (!result.isSuccess()) {
            throw new ServiceException(result.errorCode(), result.getArgs());
        }
    }
}
