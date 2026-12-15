package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.hr.dao.attendance.HrAttDeviceBindMapper;
import com.huake.erp.hr.event.HrEmployeeStatusChangedEvent;
import com.huake.erp.user.event.UserDisabledEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 在用户禁用、员工离职的原事务内同步失效设备绑定，不依赖考勤组或MQ。
 *
 * @author lwk
 * @since 2026-11-03
 */
@Slf4j
@Service
public class HrAttDeviceBindLifecycleService {

    @Resource
    private HrAttDeviceBindMapper deviceBindMapper;

    @Resource
    private HrAttDeviceBindService deviceBindService;

    /**
     * 用户禁用后批量失效绑定；异常向上抛出，使禁用和绑定状态整体回滚。
     *
     * @param event 原事务发布的用户禁用事件
     */
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void onUserDisabled(UserDisabledEvent event) {
        if (CollUtil.isEmpty(event.getUserIds())) {
            return;
        }
        int expired = deviceBindService.expireUsers(deviceBindMapper.selectDisabledUsers(event.getUserIds()));
        log.info("用户禁用设备失效完成，users={}，bindings={}", event.getUserIds().size(), expired);
    }

    /**
     * 员工状态落账后，仅失效当前已离职人员的绑定，重新入职不恢复旧绑定。
     *
     * @param event 原事务发布的同租户组织员工状态事件
     */
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void onEmployeeStatusChanged(HrEmployeeStatusChangedEvent event) {
        if (CollUtil.isEmpty(event.getEmployeeIds())) {
            return;
        }
        int expired = deviceBindService.expireUsers(deviceBindMapper.selectResignedUsers(
                event.getTenantId(), event.getOrgId(), event.getEmployeeIds()));
        log.info("员工状态变更设备失效完成，orgId={}，employees={}，bindings={}",
                event.getOrgId(), event.getEmployeeIds().size(), expired);
    }
}
