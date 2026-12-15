package com.huake.erp.security.service;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.dao.AgentServiceAuthorizationMapper;
import com.huake.erp.security.model.AgentServiceAccessStatus;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
/**
 * 「我的令牌」（AI Agent 服务）租户、组织、用户三级授权校验（功能组名称见配置 agent.service.menu-group-name）
 *
 * @author kian
 * @since 2026-10-20
 */
@Service
public class AgentServiceAuthorizationService {

    public static final String TENANT_DENIED_MESSAGE =
            "您所在企业未开通「我的令牌」，请联系管理员开通后使用。";
    public static final String ORGANIZATION_DENIED_MESSAGE =
            "您所在组织还没有角色被授予「我的令牌」，请联系管理员在角色权限中授权后使用。";
    public static final String USER_DENIED_MESSAGE =
            "您未被授予「我的令牌」，请联系管理员在角色权限中授权后使用。";

    @Resource
    private AgentServiceAuthorizationMapper authorizationMapper;

    @Value("${agent.service.menu-group-name:AI Agent 服务}")
    private String menuGroupName;

    /**
     * 校验当前登录用户。
     */
    public AgentServiceAccessStatus checkCurrentUser() {
        return check(SecurityUtil.getUser());
    }

    /**
     * 按租户、组织、用户顺序校验，确保错误提示准确。
     */
    public AgentServiceAccessStatus check(SecurityUserInfo user) {
        if (user == null) {
            return denied(false, false, false, USER_DENIED_MESSAGE);
        }

        Long tenantId = user.getTenantId();
        boolean tenantAuthorized = tenantId != null
                && authorizationMapper.countTenantAuthorization(tenantId, menuGroupName) > 0;
        if (!tenantAuthorized) {
            return denied(false, false, false, TENANT_DENIED_MESSAGE);
        }

        Long orgId = user.getOrgId();
        boolean organizationAuthorized = orgId != null
                && authorizationMapper.countOrganizationAuthorization(tenantId, orgId, menuGroupName) > 0;
        if (!organizationAuthorized) {
            return denied(true, false, false, ORGANIZATION_DENIED_MESSAGE);
        }

        Long userId = user.getUserId();
        boolean userAuthorized = userId != null
                && authorizationMapper.countUserAuthorization(
                tenantId, orgId, userId, menuGroupName) > 0;
        if (!userAuthorized) {
            return denied(true, true, false, USER_DENIED_MESSAGE);
        }

        return new AgentServiceAccessStatus(true, true, true, true, "");
    }

    private AgentServiceAccessStatus denied(boolean tenantAuthorized,
                                          boolean organizationAuthorized,
                                          boolean userAuthorized,
                                          String message) {
        return new AgentServiceAccessStatus(tenantAuthorized, organizationAuthorized,
                userAuthorized, false, message);
    }
}
