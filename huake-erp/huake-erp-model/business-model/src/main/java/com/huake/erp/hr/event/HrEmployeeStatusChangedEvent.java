package com.huake.erp.hr.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.Collection;
import java.util.List;

/**
 * 员工任职状态实际写入后的批量事件，由同步监听器参与原人事事务。
 *
 * @author lwk
 * @since 2026-11-03
 */
@Getter
public class HrEmployeeStatusChangedEvent extends ApplicationEvent {

    /**
     * 本批员工所属租户。
     */
    private final Long tenantId;

    /**
     * 本批员工所属组织。
     */
    private final Long orgId;

    /**
     * 任职状态已实际变化的员工档案ID，不包含尚未生效的离职申请。
     */
    private final List<Long> employeeIds;

    /**
     * 创建同一租户组织内的员工状态变更事件。
     *
     * @param source 发布事件的业务服务
     * @param tenantId 可信租户ID
     * @param orgId 可信组织ID
     * @param employeeIds 已更新状态的员工档案ID
     */
    public HrEmployeeStatusChangedEvent(Object source, Long tenantId, Long orgId, Collection<Long> employeeIds) {
        super(source);
        this.tenantId = tenantId;
        this.orgId = orgId;
        this.employeeIds = List.copyOf(employeeIds);
    }
}
