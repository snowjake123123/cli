package com.huake.erp.tenantremove;

import cn.hutool.core.bean.BeanUtil;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.api.dto.TenantRemoveCommandDto;
import com.huake.erp.system.api.dto.TenantRemoveProgressDto;
import com.huake.erp.system.api.feign.RemoteTenantRemoveService;
import com.huake.erp.tenantremove.core.TenantRemoveEngine;
import com.huake.erp.tenantremove.core.TenantRemoveRequest;
import com.huake.erp.tenantremove.core.TenantRemoveResourcePage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;

/**
 * Manager 提交指令及回收执行器回报的内部入口，服务认证不依赖 Nacos 注册。
 *
 * @author sunxk
 * @since 2026-11-05
 */
@RestController
@IgnoreAuth
@RequestMapping("/internal/tenant-remove")
@ConditionalOnProperty(name = "tenant.remove.enabled", havingValue = "true")
public class TenantRemoveCommandController implements RemoteTenantRemoveService {
    /**
     * ERP 负责唯一权威任务状态。
     */
    private final TenantRemoveCoordinator coordinator;
    /**
     * 管理指令凭证，仅允许创建、查询和重试任务。
     */
    private final String commandSecret;
    /**
     * 物理回收执行器凭证，与管理凭证强制分离。
     */
    private final String resourceSecret;

    /**
     * 独立命令与资源凭证必须存在且不同，防止配置误用。
     */
    public TenantRemoveCommandController(TenantRemoveCoordinator coordinator,
                                         @Value("${tenant.remove.secret:}") String commandSecret,
                                         @Value("${tenant.remove.resource-secret:${TENANT_REMOVE_RESOURCE_SECRET:}}") String resourceSecret) {
        this.coordinator = coordinator;
        this.commandSecret = commandSecret;
        this.resourceSecret = resourceSecret;
        TenantRemoveEngine.authorize(commandSecret, commandSecret);
        if (!resourceSecret.isBlank()) {
            TenantRemoveEngine.authorize(resourceSecret, resourceSecret);
            if (commandSecret.equals(resourceSecret)) {
                throw new IllegalArgumentException("租户清理指令凭证与诊断凭证必须使用不同的值");
            }
        }
    }

    /**
     * 固定管理命令，提交后立刻返回持久化任务，不等待删除完成。
     */
    @Override
    @PostMapping("/start")
    public BaseResult<TenantRemoveProgressDto> start(
            @RequestHeader(value = "X-Tenant-Remove-Key", required = false) String credential,
            @RequestBody TenantRemoveCommandDto command) {
        authorize(commandSecret, credential);
        TenantRemoveRequest request = commandRequest(command);
        request.validate();
        return BaseResult.ofSuccess(BeanUtil.copyProperties(coordinator.start(request), TenantRemoveProgressDto.class));
    }

    /**
     * 只查询任务，不允许外部修改执行范围。
     */
    @Override
    @PostMapping("/status")
    public BaseResult<TenantRemoveProgressDto> status(
            @RequestHeader(value = "X-Tenant-Remove-Key", required = false) String credential,
            @RequestBody TenantRemoveCommandDto command) {
        authorize(commandSecret, credential);
        TenantRemoveRequest request = commandRequest(command);
        if (request.getTenantId() == null || request.getTenantId() <= 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "租户 ID 无效，默认租户不允许清理");
        }
        return BaseResult.ofSuccess(BeanUtil.copyProperties(
                coordinator.status(request.getTaskId(), request.getTenantId()), TenantRemoveProgressDto.class));
    }

    /**
     * 失败后继续原任务，不创建替代任务。
     */
    @Override
    @PostMapping("/retry")
    public BaseResult<TenantRemoveProgressDto> retry(
            @RequestHeader(value = "X-Tenant-Remove-Key", required = false) String credential,
            @RequestBody TenantRemoveCommandDto command) {
        authorize(commandSecret, credential);
        TenantRemoveRequest request = commandRequest(command);
        request.validate();
        return BaseResult.ofSuccess(BeanUtil.copyProperties(coordinator.retry(request), TenantRemoveProgressDto.class));
    }

    /**
     * 管理指令只映射租户、任务和操作人，执行范围继续由 ERP 生成。
     */
    private TenantRemoveRequest commandRequest(TenantRemoveCommandDto command) {
        if (command == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "租户清理请求不能为空");
        }
        TenantRemoveRequest request = new TenantRemoveRequest();
        request.setTenantId(command.getTenantId());
        request.setTaskId(command.getTaskId());
        request.setOperatorId(command.getOperatorId());
        return request;
    }

    /**
     * 受信运维方读取权威组织范围及清理时间。
     */
    @PostMapping("/scope")
    public BaseResult<TenantRemoveScopeRespVo> scope(
            @RequestHeader(value = "X-Tenant-Remove-Resource-Key", required = false) String credential,
            @RequestBody TenantRemoveRequest request) {
        authorize(resourceSecret, credential);
        request.validate();
        return BaseResult.ofSuccess(coordinator.scope(request));
    }

    /**
     * 只给回收执行器开放资源清单，不向管理前端暴露会话路径或凭据定位信息。
     */
    @PostMapping("/resources/{service}")
    public BaseResult<TenantRemoveResourcePage> resources(@PathVariable String service,
                                                          @RequestHeader(value = "X-Tenant-Remove-Resource-Key", required = false) String credential,
                                                          @RequestBody TenantRemoveRequest request) throws SQLException {
        authorize(resourceSecret, credential);
        request.validate();
        return BaseResult.ofSuccess(coordinator.resources(service, request));
    }

    /**
     * 内部入口仍校验独立凭证，IgnoreAuth 只绕过用户登录。
     */
    private void authorize(String expected, String actual) {
        try {
            TenantRemoveEngine.authorize(expected, actual);
        } catch (SecurityException exception) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "租户清理服务凭证无效或未提供");
        }
    }
}
