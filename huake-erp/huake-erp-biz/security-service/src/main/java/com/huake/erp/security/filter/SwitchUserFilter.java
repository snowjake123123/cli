package com.huake.erp.security.filter;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.spring.SpringUtil;
import cn.hutool.http.HttpStatus;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.util.ClientTypeUtil;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.common.tools.util.HuakeTokenUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.ClientTypeEnum;
import com.huake.erp.model.base.msg.AuthErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.contants.LoginConstants;
import com.huake.erp.security.handler.SuccessHandler;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.service.SecurityUserInfoService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import java.util.Set;

import static com.huake.erp.common.tools.contants.SecCacheKey.ORIGINAL_ACCESS_TOKEN;


/**
 * 切换用户Filter
 *
 * @author Liuzy
 * @since 2023-07-20
 */
@Slf4j
public class SwitchUserFilter extends OncePerRequestFilter {


    private final SecurityUserInfoService securityUserInfoService;
    private final SuccessHandler successHandler;

    public SwitchUserFilter(SecurityUserInfoService securityUserInfoService, SuccessHandler successHandler) {
        this.securityUserInfoService = securityUserInfoService;
        this.successHandler = successHandler;
    }

    /**
     * 与doFilter相同，但保证在单个请求线程中每个请求只调用一次。
     *
     * @param request     HttpServletRequest
     * @param response    {@link  HttpServletResponse}
     * @param filterChain 链式请求
     * @throws ServletException Servlet 请求或相应过程中出现的异常
     * @throws IOException      HttpServletResponse 流写入时出现的IO 异常
     */

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        if (!SecurityCons.SWITCH_USER_REQUEST_MATCHER.matches(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // 切换接口直接返回响应，不会进入MVC拦截器，入口和出口都需要主动清理线程上下文。
            SecurityUtil.clearUser();
            String tokenValue = HuakeTokenUtil.getToken(request);
            if (CharSequenceUtil.isBlank(tokenValue)) {
                BaseResult<String> result = BaseResult.ofFail(
                        AuthErrorCode.CERTIFICATE_INVALID.getCode(), AuthErrorCode.CERTIFICATE_INVALID.getMessage());
                printResult(response, result);
                return;
            }
            String userId = request.getParameter("userId");
            if (CharSequenceUtil.isBlank(userId)) {
                BaseResult<String> result = BaseResult.ofFail(HttpStatus.HTTP_PRECON_FAILED,
                        "请选择要切换的用户");
                printResult(response, result);
                return;
            }
            // 切换请求只信任本次请求携带的Token，避免读取复用线程中的旧用户。
            SecurityUserInfo currentUser = SecurityUtil.getUser(request);
            if (ObjectUtil.isNull(currentUser)) {
                BaseResult<String> result = BaseResult.ofFail(
                        AuthErrorCode.CERTIFICATE_INVALID.getCode(), AuthErrorCode.CERTIFICATE_INVALID.getMessage());
                printResult(response, result);
                return;
            }

            // 租户管理员会话由 tenantAdminLogin 签发，未装配 deptList/orgId，切入检查登录态后
            // 下游业务取部门/组织会直接 NPE；此处直接阻断管理员切换入口，仅记录审计日志。
            if (Boolean.TRUE.equals(currentUser.getIsTenantAdmin())) {
                log.warn("拦截租户管理员切换用户：管理员会话未装配部门/组织信息，禁止切入检查登录态。"
                                + "管理员userId={}, 目标userId={}, clientIp={}",
                        currentUser.getUserId(), userId, request.getRemoteAddr());
                BaseResult<String> result = BaseResult.ofFail(HttpStatus.HTTP_FORBIDDEN,
                        "租户管理员账号不支持切换用户，请使用组织用户账号登录后操作");
                printResult(response, result);
                return;
            }

            // APP端切换账号时，校验目标用户在当前用户的授权范围内
            String clientType = ClientTypeUtil.getClientType(request);
            if (CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())) {
                if (!validateSwitchAuthScope(currentUser, Long.valueOf(userId), response)) {
                    return;
                }
            }

            //被检查用户信息
            SecurityUserInfo targetUser = securityUserInfoService.loadUserByUsername(userId);
            SecurityUserInfo originalUser = ObjectUtil.isNull(currentUser.getOriginalUser())
                    ? currentUser : currentUser.getOriginalUser();
            targetUser.setOriginalUser(originalUser);

            //如果被检查用户是原始用户，判定为切回原账号
            if (ObjectUtil.isNotNull(currentUser.getOriginalUser())
                    && Objects.equals(originalUser.getAccountId(), targetUser.getAccountId())) {
                request.setAttribute(LoginConstants.LOGIN_TYPE, LoginConstants.SWITCH_SOURCE_VALUE);
                //删除请求中的原用户信息
                request.removeAttribute(LoginConstants.ORIGINAL_USER_TOKEN);
                String originalUserTokenKey = SecCacheKey.ORIGINAL_ACCESS_USER + originalUser.getUserId();
                //删除记录的被检查token
                String originalAccessKey = ORIGINAL_ACCESS_TOKEN + tokenValue;
                RedisUtil.strDelByKeys(originalUserTokenKey, originalAccessKey);
            } else {
                request.setAttribute(LoginConstants.LOGIN_TYPE, LoginConstants.LOGIN_TYPE_VALUE);
                String key = SecCacheKey.ORIGINAL_ACCESS_USER + originalUser.getUserId();
                String originalToken = tokenValue;
                //若上次切换过，取上次的原用户token
                if (Boolean.TRUE.equals(RedisUtil.strExistKey(key))) {
                    originalToken = RedisUtil.strGet(key);
                }
                request.setAttribute(LoginConstants.ORIGINAL_USER_TOKEN, originalToken);
            }

            // 切换处理期间保留目标用户上下文，供成功处理器及其扩展逻辑获取。
            SecurityUtil.setUser(targetUser);
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            successHandler.onAuthenticationSuccess(request, response, authentication);
        } finally {
            SecurityUtil.clearUser();
        }
    }

    /**
     * APP端切换账号授权范围校验
     * <p>
     * 校验目标用户是否在当前用户（或原始用户）的数据权限范围内。
     * 仅APP端切换时执行此校验，PC端保持原有行为不变。
     * 切回原账号时不做校验（目标用户就是原始用户）。
     * </p>
     *
     * @param currentUser 当前登录用户
     * @param targetUserId 目标用户ID
     * @param response    HttpServletResponse
     * @return true=校验通过，false=校验失败（已写入响应）
     */
    private boolean validateSwitchAuthScope(SecurityUserInfo currentUser, Long targetUserId,
                                            HttpServletResponse response) throws IOException {
        // 如果是切回原账号，不做授权范围校验
        if (ObjectUtil.isNotNull(currentUser.getOriginalUser())
                && Objects.equals(currentUser.getOriginalUser().getUserId(), targetUserId)) {
            return true;
        }

        // 获取用于判断授权范围的用户（检查登录状态下使用原始用户）
        SecurityUserInfo scopeUser = currentUser;
        if (ObjectUtil.isNotNull(currentUser.getOriginalUser())
                && !Objects.equals(currentUser.getOriginalUser().getUserId(), currentUser.getUserId())) {
            scopeUser = currentUser.getOriginalUser();
        }

        // 排除自身切换
        if (Objects.equals(scopeUser.getUserId(), targetUserId)) {
            return true;
        }

        try {
            // 使用SpringUtil延迟获取Bean，避免security-service与user-service循环依赖
            SysRoleDataPermissionService roleDataPermissionService =
                    SpringUtil.getBean(SysRoleDataPermissionService.class);
            Set<Long> authScopeUserIds = roleDataPermissionService.getCurrentUserAuthScopeUserIds(scopeUser);

            // 授权范围包含0L表示全部权限
            if (CollUtil.isNotEmpty(authScopeUserIds)
                    && (authScopeUserIds.contains(0L) || authScopeUserIds.contains(targetUserId))) {
                return true;
            }

            log.warn("APP切换账号授权范围校验失败, 当前用户userId={}, 目标用户userId={}",
                    scopeUser.getUserId(), targetUserId);
            BaseResult<String> result = BaseResult.ofFail(HttpStatus.HTTP_FORBIDDEN,
                    "无权切换到该用户");
            printResult(response, result);
            return false;
        } catch (Exception e) {
            log.error("APP切换账号授权范围校验异常", e);
            BaseResult<String> result = BaseResult.ofFail(HttpStatus.HTTP_INTERNAL_ERROR,
                    "切换账号校验失败，请重试");
            printResult(response, result);
            return false;
        }
    }

    private void printResult(HttpServletResponse response, BaseResult<String> result) throws IOException {
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Type", "application/json;charset=utf-8");
        response.getWriter().write(result.toString());
        response.getWriter().flush();
        response.getWriter().close();
    }
}
