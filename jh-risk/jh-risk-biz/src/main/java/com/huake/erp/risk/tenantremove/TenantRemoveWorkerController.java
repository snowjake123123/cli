package com.huake.erp.risk.tenantremove;

import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.tenantremove.core.TenantRemoveDiagnosticException;
import com.huake.erp.tenantremove.core.TenantRemoveEngine;
import com.huake.erp.tenantremove.core.TenantRemoveProgress;
import com.huake.erp.tenantremove.core.TenantRemoveRequest;
import com.huake.erp.tenantremove.core.TenantRemoveResourcePage;
import com.huake.erp.tenantremove.core.TenantRemoveSqlRetry;
import lombok.extern.slf4j.Slf4j;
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
import java.util.List;
import java.util.Set;

/**
 * 专用内部清理协议；忽略自然人登录校验后，仍必须验证专用服务凭证。
 *
 * @author sunxk
 * @since 2026-11-05
 */
@RestController
@Slf4j
@IgnoreAuth
@RequestMapping("/internal/tenant-remove/worker")
@ConditionalOnProperty(name = "tenant.remove.enabled", havingValue = "true")
public class TenantRemoveWorkerController {
    /**
     * 本服务事务执行器，不能由请求切换数据源。
     */
    private final TenantRemoveWorker worker;
    /**
     * 内部命令凭证，启用功能时强制校验。
     */
    private final String secret;

    /**
     * 启用时拒绝缺失凭证的配置，防止匿名访问。
     */
    public TenantRemoveWorkerController(TenantRemoveWorker worker, @Value("${tenant.remove.secret:}") String secret) {
        this.worker = worker;
        this.secret = secret;
        TenantRemoveEngine.authorize(secret, secret);
    }

    /**
     * 只向持有服务凭证的回收执行方提供资源定位信息。
     */
    @PostMapping("/resources")
    public BaseResult<TenantRemoveResourcePage> resources(
            @RequestHeader(value = "X-Tenant-Remove-Key", required = false) String credential,
            @RequestBody TenantRemoveRequest request) throws SQLException {
        try {
            TenantRemoveEngine.authorize(secret, credential);
        } catch (SecurityException exception) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "租户清理服务凭证无效或未提供");
        }
        request.validate();
        return BaseResult.ofSuccess(worker.resources(request));
    }

    /**
     * 按未删除业务表逐页直接清理资源，调用者只能传入任务范围和游标。
     */
    @PostMapping("/cleanup")
    public BaseResult<?> cleanup(
            @RequestHeader(value = "X-Tenant-Remove-Key", required = false) String credential,
            @RequestBody TenantRemoveRequest request) throws SQLException {
        TenantRemoveResourcePage page = resources(credential, request).getData();
        try {
            worker.cleanup(request);
            return BaseResult.ofSuccess(new TenantRemoveResourcePage(List.of(), page.nextCursor(), page.hasMore()));
        } catch (RuntimeException exception) {
            String message = "清理风控服务资源失败，请检查服务日志后继续原任务";
            log.error("删除租户资源失败，taskId={}，tenantId={}", request.getTaskId(), request.getTenantId(), exception);
            TenantRemoveProgress diagnostic = new TenantRemoveProgress();
            diagnostic.setMessage(message);
            return BaseResult.ofFail(500, message, diagnostic);
        }
    }

    /**
     * action 为固定运维动作，不能携带表名、SQL 或客户端提供的访问地址。
     */
    @PostMapping("/{action}")
    public BaseResult<TenantRemoveProgress> execute(@PathVariable String action,
                                                    @RequestHeader(value = "X-Tenant-Remove-Key", required = false) String credential,
                                                    @RequestBody TenantRemoveRequest request) throws SQLException {
        try {
            TenantRemoveEngine.authorize(secret, credential);
        } catch (SecurityException exception) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "租户清理服务凭证无效或未提供");
        }
        if (!Set.of("prepare", "ready", "delete", "verify", "finish").contains(action)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "不支持的租户清理操作");
        }
        request.validate();
        try {
            // 事务代理返回异常后再重试，禁止在同一事务内继续执行。
            return BaseResult.ofSuccess(TenantRemoveSqlRetry.execute(() -> worker.execute(action, request)));
        } catch (TenantRemoveDiagnosticException exception) {
            // Worker 的事务已回滚；诊断放在 data 中，避免 msg 被统一国际化覆盖。
            TenantRemoveProgress diagnostic = new TenantRemoveProgress();
            diagnostic.setMessage(exception.getMessage());
            return BaseResult.ofFail(500, exception.getMessage(), diagnostic);
        }
    }
}
