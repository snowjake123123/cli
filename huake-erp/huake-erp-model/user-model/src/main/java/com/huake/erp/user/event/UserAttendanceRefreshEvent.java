package com.huake.erp.user.event;

import java.util.List;

/**
 * 用户新增或启用时的同步本地事件，写入前获取组织锁，写入后核对关联员工的考勤归属。
 *
 * @param tenantId 用户所属租户ID
 * @param orgId 用户所属组织ID
 * @param userIds 写入成功后同组织发生变化的用户ID
 * @param beforeWrite 是否处于写入前的加锁阶段
 * @author lwk
 * @since 2026-11-11
 */
public record UserAttendanceRefreshEvent(Long tenantId, Long orgId, List<Long> userIds, boolean beforeWrite) {

    /**
     * 在用户写入前请求考勤模块获取组织锁。
     *
     * @param tenantId 可信租户ID
     * @param orgId 可信组织ID
     * @return 写入前事件
     */
    public static UserAttendanceRefreshEvent beforeWrite(Long tenantId, Long orgId) {
        return new UserAttendanceRefreshEvent(tenantId, orgId, List.of(), true);
    }

    /**
     * 在用户写入成功后请求核对关联员工。
     *
     * @param tenantId 可信租户ID
     * @param orgId 可信组织ID
     * @param userIds 已新增或启用的用户ID
     * @return 写入后事件
     */
    public static UserAttendanceRefreshEvent afterWrite(Long tenantId, Long orgId, List<Long> userIds) {
        return new UserAttendanceRefreshEvent(tenantId, orgId, List.copyOf(userIds), false);
    }
}
