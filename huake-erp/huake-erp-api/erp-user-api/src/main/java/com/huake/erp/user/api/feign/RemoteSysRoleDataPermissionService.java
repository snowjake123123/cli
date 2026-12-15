package com.huake.erp.user.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.ApiOperation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Set;

/**
 * 数据权限范围远程调用接口
 *
 * @author 杨海生
 * @date 2025-07-15
 */
@FeignClient(contextId = "remoteSysRoleDataPermissionService", value = ServiceNameConstants.USER_SERVICE, path = "/user/role-data-permission")
public interface RemoteSysRoleDataPermissionService {

    /**
     * 查询当前人的数据权限范围
     * PS：返回空说明无权限  返回最大权限标识0 最大权限说明不受权限控制
     *
     * @return 该用户在该菜单下的权限范围
     */
    @ApiOperation(value = "查询当前人的数据权限范围")
    @GetMapping("getCurrentUserAuthScopeUserIds")
    BaseResult<Set<Long>> getCurrentUserAuthScopeUserIds();
}
