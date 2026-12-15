package com.huake.erp.system.api.feign;

import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.api.dto.TenantRemoveCommandDto;
import com.huake.erp.system.api.dto.TenantRemoveProgressDto;
import com.huake.erp.system.api.feign.config.TenantRemoveFeignConfiguration;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

/**
 * 通过 Nacos 调用 ERP 租户清理指令，使用专用凭证而非目标租户登录身份。
 *
 * @author sunxk
 * @since 2026-11-26
 */
@FeignClient(contextId = "remoteTenantRemoveService", value = "${tenant.remove.erp-service:jh-main-biz}",
        path = "${tenant.remove.erp-context-path:}/internal/tenant-remove", configuration = TenantRemoveFeignConfiguration.class)
public interface RemoteTenantRemoveService {

    /**
     * 发起异步清理任务，返回持久化进度。
     *
     * @param credential 与 ERP 相同的租户清理专用凭证
     * @param request 目标租户、任务 ID 和管理操作人
     * @return ERP 权威任务进度
     */
    @IgnoreAuth
    @PostMapping("/start")
    BaseResult<TenantRemoveProgressDto> start(@RequestHeader("X-Tenant-Remove-Key") String credential,
                                             @RequestBody TenantRemoveCommandDto request);

    /**
     * 按任务或租户查询进度，不触发删除。
     *
     * @param credential 与 ERP 相同的租户清理专用凭证
     * @param request 目标租户及可选任务 ID
     * @return ERP 权威任务进度
     */
    @IgnoreAuth
    @PostMapping("/status")
    BaseResult<TenantRemoveProgressDto> status(@RequestHeader("X-Tenant-Remove-Key") String credential,
                                              @RequestBody TenantRemoveCommandDto request);

    /**
     * 故障排除后继续原任务，不另建任务。
     *
     * @param credential 与 ERP 相同的租户清理专用凭证
     * @param request 原任务及目标租户、管理操作人
     * @return ERP 权威任务进度
     */
    @IgnoreAuth
    @PostMapping("/retry")
    BaseResult<TenantRemoveProgressDto> retry(@RequestHeader("X-Tenant-Remove-Key") String credential,
                                             @RequestBody TenantRemoveCommandDto request);
}
