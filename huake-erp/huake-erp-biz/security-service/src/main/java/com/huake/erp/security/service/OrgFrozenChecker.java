package com.huake.erp.security.service;

/**
 * 组织本位币切换冻结检查（GGXM-2285）。
 *
 * <p>实现在 business-service（双源判定：Redis 标记 + 批次表冻结态），登录链路经此接口回调，
 * 避免 security-service 对 business-service 的模块循环依赖（business 依赖 security）。
 * 冻结窗口内该组织用户禁止登录（已登录会话由 LoginFilter 封窗拒绝）。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
public interface OrgFrozenChecker {

    /**
     * 判断组织是否处于本位币切换冻结窗口。
     *
     * @param orgId 组织id
     * @return true=冻结中
     */
    boolean isFrozen(Long orgId);
}
