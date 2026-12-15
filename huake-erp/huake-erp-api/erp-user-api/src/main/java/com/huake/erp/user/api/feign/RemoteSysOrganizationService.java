package com.huake.erp.user.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.ApiOperation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

/**
 * 组织信息表(SysOrganization)表远程调用接口
 *
 * @author 杨海生
 * @since 2025-07-15
 */
@FeignClient(contextId = "remoteSysOrganizationService", value = ServiceNameConstants.USER_SERVICE, path = "/user/org")
public interface RemoteSysOrganizationService {

    /**
     * 获取所有组织id集合 (用于历史数据的修复/初始化等操作)
     *
     * @return key: orgId value tenantId
     */
    @ApiOperation(value = "获取所有组织id集合")
    @GetMapping("allOrgMap")
    @IgnoreAuth
    BaseResult<Map<Long, Long>> getAllOrganizationMap();
}
