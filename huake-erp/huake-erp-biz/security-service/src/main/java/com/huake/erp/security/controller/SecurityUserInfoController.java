package com.huake.erp.security.controller;

import com.huake.erp.common.tools.exception.AccountException;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.security.service.SecurityUserInfoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;

/**
 * SecurityUserInfo 远程调用控制器
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@IgnoreAuth
@Slf4j
@RestController
@RequestMapping("/security/user")
public class SecurityUserInfoController {

    @Resource
    private SecurityUserInfoService securityUserInfoService;

    /**
     * 根据用户ID集合获取用户信息
     *
     * @param userIds 用户ID集合
     * @return 用户信息列表
     */
    @PostMapping("getByUserIds")
    public BaseResult<List<SecurityUserInfo>> getSecurityUserByUserIds(@RequestBody Set<Long> userIds) {
        try {
            List<SecurityUserInfo> userInfos = securityUserInfoService.getSecurityUserByUserIds(userIds);
            return BaseResult.ofSuccess(userInfos);
        } catch (Exception e) {
            log.error("根据用户ID集合获取用户信息失败，userIds: {}", userIds, e);
            return BaseResult.ofFailWithArgs(UserErrorCode.FAILED_TO_OBTAIN_USER_INFORMATION, userIds, e.getMessage());
        }
    }

    /**
     * 根据Token获取用户信息
     * 用于微服务间的用户认证
     *
     * @param token 访问令牌
     * @return 用户信息
     */
    @IgnoreAuth
    @PostMapping("getByToken")
    public BaseResult<SecurityUserInfo> getSecurityUserByToken(@RequestParam("token") String token) {
        try {
            SecurityUserInfo userInfo = securityUserInfoService.getSecurityUserByToken(token);
            return BaseResult.ofSuccess(userInfo);
        } catch (Exception e) {
            log.error("根据Token获取用户信息失败，token: {}...", token.length() > 20 ? token.substring(0, 20) : token, e);
            if (e instanceof AccountException accountException) {
                return BaseResult.ofFail(accountException.getCode(), accountException.getMessage());
            }
            return BaseResult.ofFailWithArgs(UserErrorCode.E12060, e.getMessage());
        }
    }

    /**
     * 根据Token获取简单用户信息
     *
     * @param token 访问令牌
     * @return 简单用户信息
     */
    @IgnoreAuth
    @PostMapping("getSimpleUserInfoByToken")
    public BaseResult<SimpleUserInfo> getSimpleUserInfoByToken(@RequestParam("token") String token) {
        try {
            SimpleUserInfo userInfo = securityUserInfoService.getSimpleUserInfoByToken(token);
            return BaseResult.ofSuccess(userInfo);
        } catch (Exception e) {
            log.error("根据Token获取用户信息失败，token: {}...", token.length() > 20 ? token.substring(0, 20) : token, e);
            if (e instanceof AccountException accountException) {
                return BaseResult.ofFail(accountException.getCode(), accountException.getMessage());
            }
            return BaseResult.ofFail("Token认证失败: " + e.getMessage());
        }
    }
}
