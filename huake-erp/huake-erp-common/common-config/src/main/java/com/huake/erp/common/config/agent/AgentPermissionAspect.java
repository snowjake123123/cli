package com.huake.erp.common.config.agent;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;

/**
 * AI Agent 接口功能权限切面（在审计切面之内执行，拒绝也会被审计）
 *
 * @author kian
 * @since 2026-10-20
 */
@Slf4j
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 110)
public class AgentPermissionAspect {

    /** 拥有全部权限的通配权限码 */
    private static final String ALL_PERMISSION = "*:*:*";

    /**
     * 校验认证、功能权限并设置数据权限菜单
     *
     * @param joinPoint  切点
     * @param permission 注解
     * @return 业务结果或无权限结果
     * @throws Throwable 业务异常
     */
    @Around("@annotation(permission)")
    public Object check(ProceedingJoinPoint joinPoint, AgentPermission permission) throws Throwable {
        HttpServletRequest request = AgentRequestContext.currentRequest();
        // Agent 接口只接受令牌认证的请求，登录态 Bearer 请求不得访问
        if (request == null || !AgentRequestContext.isAgentRequest()) {
            return BaseResult.ofFail(AgentErrorCode.TOKEN_INVALID);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Map<String, Long> grantedMenus = grantedMenus(user);
        if (permission.anyOf().length > 0 && !grantedMenus.containsKey(ALL_PERMISSION)
                && Arrays.stream(permission.anyOf()).noneMatch(grantedMenus::containsKey)) {
            log.warn("Agent功能权限拒绝: userId={}, method={}, required={}", user.getUserId(),
                    joinPoint.getSignature().toShortString(), Arrays.toString(permission.anyOf()));
            return BaseResult.ofFail(AgentErrorCode.FORBIDDEN);
        }
        applyMenuKey(request, permission, grantedMenus);
        return joinPoint.proceed();
    }

    /**
     * 当前用户拥有的权限码 → 菜单 ID
     *
     * @param user 当前用户
     * @return 权限码映射
     */
    private Map<String, Long> grantedMenus(SecurityUserInfo user) {
        Map<String, Long> granted = new HashMap<>();
        List<CurrUserMenuRespVo> menuList = user == null ? null : user.getMenuList();
        if (CollUtil.isEmpty(menuList)) {
            return granted;
        }
        for (CurrUserMenuRespVo menu : menuList) {
            if (menu != null && CharSequenceUtil.isNotBlank(menu.getPermission())) {
                granted.putIfAbsent(menu.getPermission(), menu.getMenuId());
            }
        }
        return granted;
    }

    /**
     * 把数据权限依据页面的 menuId 写入 MenuKey 请求头
     *
     * @param request      当前请求
     * @param permission   注解
     * @param grantedMenus 当前用户权限码映射
     */
    private void applyMenuKey(HttpServletRequest request, AgentPermission permission, Map<String, Long> grantedMenus) {
        AgentRequestWrapper wrapper = unwrap(request);
        if (wrapper == null) {
            return;
        }
        // 与网页同口径：指定了 menu 时只按该页面取数据范围，用户没有该页面权限则不带页面（按角色基础数据权限），
        // 不回退到其他页签；未指定 menu 时取 anyOf 中用户拥有的第一个。客户端自带的 MenuKey 一律不生效
        String[] candidates = permission.menu().length > 0 ? permission.menu() : permission.anyOf();
        Long menuId = Arrays.stream(candidates)
                .map(grantedMenus::get)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        if (menuId != null) {
            wrapper.putHeader(CommonConstants.MENU_KEY, String.valueOf(menuId));
        } else {
            wrapper.removeHeader(CommonConstants.MENU_KEY);
        }
    }

    /**
     * 从请求链中找到 Agent 请求包装
     *
     * @param request 请求
     * @return 包装，未找到返回 null
     */
    private AgentRequestWrapper unwrap(HttpServletRequest request) {
        Object current = request;
        while (current instanceof HttpServletRequestWrapper servletRequestWrapper) {
            if (current instanceof AgentRequestWrapper agentRequestWrapper) {
                return agentRequestWrapper;
            }
            current = servletRequestWrapper.getRequest();
        }
        return null;
    }
}
