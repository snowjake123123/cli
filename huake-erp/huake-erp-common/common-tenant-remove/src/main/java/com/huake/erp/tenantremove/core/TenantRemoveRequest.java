package com.huake.erp.tenantremove.core;

import java.util.ArrayList;
import java.util.List;

/**
 * ERP 发给执行器的专用协议；范围来自平台数据库，不接受 SQL、库名或表名。
 *
 * @author sunxk
 * @since 2026-11-05
 */
public class TenantRemoveRequest {

    /**
     * 同一全局任务在五个服务中使用相同 ID，供幂等和断点恢复使用。
     */
    private String taskId;

    /**
     * 目标租户，系统默认租户 1 永远不允许清理。
     */
    private Long tenantId;

    /**
     * 发起管理操作的人员，只用于平台审计，不代表目标租户的登录身份。
     */
    private Long operatorId;

    /**
     * 资源清单游标，格式由执行器生成，不能作为 SQL 使用。
     */
    private String cursor;

    /**
     * ERP 固化的全部组织 ID，含逻辑删除组织，不能随重试改变。
     */
    private List<Long> orgIds = new ArrayList<>();

    /**
     * ERP 完成禁用登录及撤销会话后的 UTC 屏障，不代表后台任务停写。
     */
    private String loginBlockedAt;

    /**
     * 读取全局任务 ID。
     */
    public String getTaskId() {
        return taskId;
    }

    /**
     * 设置全局任务 ID。
     */
    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    /**
     * 读取目标租户 ID。
     */
    public Long getTenantId() {
        return tenantId;
    }

    /**
     * 设置目标租户 ID。
     */
    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    /**
     * 读取平台操作人 ID。
     */
    public Long getOperatorId() {
        return operatorId;
    }

    /**
     * 设置平台操作人 ID。
     */
    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    /**
     * 读取服务端资源游标。
     */
    public String getCursor() {
        return cursor;
    }

    /**
     * 设置下一页资源游标。
     */
    public void setCursor(String cursor) {
        this.cursor = cursor;
    }

    /**
     * 读取不可变组织范围。
     */
    public List<Long> getOrgIds() {
        return orgIds;
    }

    /**
     * 设置 ERP 查询得到的组织范围。
     */
    public void setOrgIds(List<Long> orgIds) {
        this.orgIds = orgIds;
    }

    /**
     * 读取不可变的登录撤销屏障时间。
     */
    public String getLoginBlockedAt() {
        return loginBlockedAt;
    }

    /**
     * 设置不可变的登录撤销屏障时间。
     */
    public void setLoginBlockedAt(String loginBlockedAt) {
        this.loginBlockedAt = loginBlockedAt;
    }

    /**
     * 拒绝默认租户、无效身份和超长游标；本协议独立于业务公共模型，使用 JDK 校验。
     */
    public void validate() {
        if (tenantId == null || tenantId <= 1 || taskId == null || !taskId.matches("[a-zA-Z0-9-]{1,64}")
                || orgIds == null || orgIds.stream().anyMatch(id -> id == null || id <= 0)
                || cursor != null && cursor.length() > 16384) {
            throw new IllegalArgumentException("租户清理范围无效，请检查任务 ID、租户 ID、组织范围和资源游标；默认租户不允许清理");
        }
    }
}
