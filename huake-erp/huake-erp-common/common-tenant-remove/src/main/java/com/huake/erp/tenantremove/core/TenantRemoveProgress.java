package com.huake.erp.tenantremove.core;

import java.util.List;

/**
 * 持久化清理进度；百分比按照实际完成步骤计算，成功前不返回 100。
 *
 * @author sunxk
 * @since 2026-11-05
 */
public class TenantRemoveProgress {
    /**
     * 任务唯一标识，跨服务保持一致。
     */
    private String taskId;
    /**
     * 租户 ID 使用字符串传输，避免浏览器长整型精度丢失。
     */
    private String tenantId;
    /**
     * 持久化任务状态，等待和失败均不表示完成。
     */
    private String status;
    /**
     * 当前实际执行阶段。
     */
    private String stage;
    /**
     * 失败诊断，仅有清理权限的管理人员可见。
     */
    private String message;
    /**
     * 步骤完成比例，最终真实回收前小于 100。
     */
    private int percentage;
    /**
     * 尚待完成的登录撤销或实际回收资源类型。
     */
    private List<String> pendingResources = List.of();

    /**
     * 读取任务 ID。
     */
    public String getTaskId() {
        return taskId;
    }

    /**
     * 设置任务 ID。
     */
    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    /**
     * 读取租户 ID。
     */
    public String getTenantId() {
        return tenantId;
    }

    /**
     * 设置租户 ID。
     */
    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    /**
     * 读取任务状态。
     */
    public String getStatus() {
        return status;
    }

    /**
     * 设置任务状态。
     */
    public void setStatus(String status) {
        this.status = status;
    }

    /**
     * 读取执行阶段。
     */
    public String getStage() {
        return stage;
    }

    /**
     * 设置执行阶段。
     */
    public void setStage(String stage) {
        this.stage = stage;
    }

    /**
     * 读取失败诊断。
     */
    public String getMessage() {
        return message;
    }

    /**
     * 设置失败诊断。
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * 读取步骤进度。
     */
    public int getPercentage() {
        return percentage;
    }

    /**
     * 读取待回收项。
     */
    public List<String> getPendingResources() {
        return pendingResources;
    }

    /**
     * 设置待回收项。
     */
    public void setPendingResources(List<String> pendingResources) {
        this.pendingResources = pendingResources;
    }

    /**
     * 设置步骤进度并限制在 0-100。
     */
    public void setPercentage(int percentage) {
        this.percentage = Math.max(0, Math.min(100, percentage));
    }
}
