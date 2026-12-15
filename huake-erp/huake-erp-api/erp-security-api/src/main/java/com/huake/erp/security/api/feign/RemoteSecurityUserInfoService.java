package com.huake.erp.security.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Set;

/**
 * 远程调用 SecurityUserInfoService 的 Feign 客户端
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@IgnoreAuth
@FeignClient(contextId = "remoteSecurityUserInfoService", value = ServiceNameConstants.SECURITY_SERVICE, path = "security/user")
public interface RemoteSecurityUserInfoService {

    /**
     * 根据用户ID集合获取用户信息
     *
     * @param userIds 用户ID集合
     * @return 用户信息列表
     */
    @PostMapping("getByUserIds")
    BaseResult<List<SecurityUserInfo>> getSecurityUserByUserIds(@RequestBody Set<Long> userIds);

    /**
     * 根据Token获取用户信息
     *
     * @return 用户信息
     */
    @PostMapping("getByToken")
    BaseResult<SecurityUserInfo> getSecurityUserByToken(@RequestParam("token") String token);

    /**
     * 根据Token获取简单用户信息
     *
     * @return 用户信息
     */
    @PostMapping("getSimpleUserInfoByToken")
    BaseResult<SimpleUserInfo> getSimpleUserInfoByToken(@RequestParam("token") String token);
}
