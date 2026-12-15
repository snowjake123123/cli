package com.huake.erp.user.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.api.dto.UserSignContentDto;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 用户签名内容远程调用接口
 *
 * @author 杨海生
 * @since 2025-7-25
 */
@Api(tags = "用户签名内容远程调用接口")
@FeignClient(contextId = "remoteUserSignContentService", value = ServiceNameConstants.USER_SERVICE, path = "/user/signContent")
public interface RemoteUserSignContentService {

    /**
     * 获取用户签名内容（包含用户信息、岗位信息、组织信息）
     *
     * @param userId 用户ID
     * @return 用户签名内容信息
     */
    @ApiOperation(value = "获取用户签名内容")
    @GetMapping("getUserSignContent")
    BaseResult<UserSignContentDto> getUserSignContent(@RequestParam("userId") Long userId);
}
