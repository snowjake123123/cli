package com.huake.erp.security.agent;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.config.agent.AgentRequestContext;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.agent.AgentTeamUserRespVo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Resource;

/**
 * 令牌管理（系统设置 → 安全设置 → 令牌管理）的范围：按该页面的数据权限（未单独配置时取角色数据权限）
 * 查看、销毁范围内人员的令牌与指令记录，与网页查看业务数据的范围一致
 *
 * @author kian
 * @since 2026-11-16
 */
@Slf4j
@Service
public class AgentTeamService {

    /** 数据权限最大范围标识 */
    private static final long ALL_SCOPE = 0L;

    @Resource
    private SysRoleDataPermissionService dataPermissionService;

    @Resource
    private SysUserQueryService sysUserQueryService;

    @Resource
    private AgentTokenService tokenService;

    /**
     * 当前用户在当前组织数据权限内的用户（含本人）
     *
     * @return 用户 ID → 用户
     */
    public Map<Long, SysUser> scopeUsers() {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user == null || user.getOrgId() == null || user.getUserId() == null || Boolean.TRUE.equals(user.getIsTenantAdmin())) {
            return Map.of();
        }
        Set<Long> scope;
        try {
            scope = dataPermissionService.getCurrentUserAuthScopeUser(user, CharSequenceUtil.emptyToNull(AgentRequestContext.header(CommonConstants.MENU_KEY)));
        } catch (Exception e) {
            // 未配置角色等情况：只看本人
            log.warn("Agent团队范围计算失败，按本人处理: userId={}, error={}", user.getUserId(), e.getMessage());
            scope = Set.of(user.getUserId());
        }
        boolean all = CollUtil.emptyIfNull(scope).contains(ALL_SCOPE);
        Set<Long> allowed = scope;
        return CollUtil.emptyIfNull(sysUserQueryService.getSysUserByOrgId(user.getOrgId())).stream()
                .filter(u -> u.getUserId() != null && (all || allowed.contains(u.getUserId()) || Objects.equals(u.getUserId(), user.getUserId())))
                .collect(Collectors.toMap(SysUser::getUserId, u -> u, (a, b) -> a, LinkedHashMap::new));
    }

    /**
     * 令牌管理可见的人员（当前组织、数据权限内，含本人），可按人员再筛选
     *
     * @param userIdList 人员筛选，空为全部；只在范围内生效
     * @return 用户 ID → 用户
     */
    public Map<Long, SysUser> scopeTokenOwners(Collection<Long> userIdList) {
        return scopeUsers().values().stream()
                .filter(u -> CollUtil.isEmpty(userIdList) || userIdList.contains(u.getUserId()))
                .collect(Collectors.toMap(SysUser::getUserId, u -> u, (a, b) -> a, LinkedHashMap::new));
    }

    /**
     * 范围内有过令牌的人员（人员筛选项）
     *
     * @return 人员
     */
    public List<AgentTeamUserRespVo> users() {
        Map<Long, SysUser> owners = scopeTokenOwners(null);
        Set<Long> withTokens = tokenService.usersWithTokens(owners.keySet());
        return owners.entrySet().stream()
                .filter(e -> withTokens.contains(e.getKey()))
                .map(e -> {
                    AgentTeamUserRespVo vo = new AgentTeamUserRespVo();
                    vo.setUserId(e.getValue().getUserId());
                    vo.setUserName(e.getValue().getRealName());
                    return vo;
                })
                .sorted(Comparator.comparing(AgentTeamUserRespVo::getUserName, Comparator.nullsLast(String::compareTo)))
                .collect(Collectors.toList());
    }
}
