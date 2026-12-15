package com.huake.erp.tenantremove;

import com.huake.erp.tenantremove.core.TenantRemoveProgress;
import com.huake.erp.tenantremove.core.TenantRemoveRequest;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;

import java.util.List;

/**
 * 受信资源执行器读取的权威范围，不向管理前端开放。
 *
 * @author sunxk
 * @since 2026-11-05
 */
@Getter
public class TenantRemoveScopeRespVo {

    @ApiModelProperty("任务 ID")
    private final String taskId;
    @ApiModelProperty("租户 ID，字符串避免长整型精度丢失")
    private final String tenantId;
    @ApiModelProperty("初始组织范围，包含逻辑删除组织")
    private final List<String> orgIds;
    @ApiModelProperty("当前任务状态")
    private final String status;
    @ApiModelProperty("禁用登录及撤销会话的完成时间，不代表后台停写")
    private final String loginBlockedAt;
    @ApiModelProperty("全部准备完成后的登录撤销请求时间，UTC")
    private final String loginRequestedAt;
    @ApiModelProperty("首次进入资源清理阶段的时间，UTC")
    private final String resourcesReadyAt;
    @ApiModelProperty("临时清单和主记录旧引用清空的时间，UTC")
    private final String cleanupReadyAt;

    /**
     * 仅复制资源执行器所需范围，不包含业务正文。
     */
    public TenantRemoveScopeRespVo(TenantRemoveRequest request, TenantRemoveProgress progress,
                                   String loginRequestedAt, String resourcesReadyAt, String cleanupReadyAt) {
        this.taskId = request.getTaskId();
        this.tenantId = String.valueOf(request.getTenantId());
        this.orgIds = request.getOrgIds().stream().map(String::valueOf).toList();
        this.status = progress.getStatus();
        this.loginBlockedAt = request.getLoginBlockedAt();
        this.loginRequestedAt = loginRequestedAt;
        this.resourcesReadyAt = resourcesReadyAt;
        this.cleanupReadyAt = cleanupReadyAt;
    }
}
