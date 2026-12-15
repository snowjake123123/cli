package com.huake.erp.user.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.Collection;
import java.util.List;

/**
 * 用户明确选择同步员工离职的本地请求，由人事模块在原事务编排两个状态变更。
 *
 * @author lwk
 * @since 2026-11-10
 */
@Getter
public class UserEmployeeResignRequestedEvent extends ApplicationEvent {

    /**
     * 当前登录用户的可信租户ID。
     */
    private final Long tenantId;

    /**
     * 当前登录用户的可信组织ID。
     */
    private final Long orgId;

    /**
     * 已校验属于当前组织的用户ID。
     */
    private final List<Long> userIds;

    /**
     * 同步业务处理是否全部完成，防止缺少人事监听器时误报成功。
     */
    private boolean completed;

    /**
     * 创建同组织的同步离职请求，不通过MQ或异步线程传递。
     *
     * @param source 发布请求的服务
     * @param tenantId 可信租户ID
     * @param orgId 可信组织ID
     * @param userIds 需要禁用并同步离职的用户ID
     */
    public UserEmployeeResignRequestedEvent(Object source, Long tenantId, Long orgId, Collection<Long> userIds) {
        super(source);
        this.tenantId = tenantId;
        this.orgId = orgId;
        this.userIds = List.copyOf(userIds);
    }

    /**
     * 标记用户禁用、员工履历及考勤联动均已在原事务执行完成。
     */
    public void complete() {
        this.completed = true;
    }
}
