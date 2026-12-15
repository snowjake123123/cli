package com.huake.erp.user.aspect;

import cn.hutool.core.collection.CollUtil;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.HuakeRequestContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysPostService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.vo.resp.CurrUserDeptRespVo;
import com.huake.erp.user.vo.resp.CurrUserPostRespVo;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 权限处理类
 *
 * @author heyangyang
 * @since 2024-12-06
 */
@Slf4j
@Aspect
@Component
public class AccessControlAspect {

    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysPostService sysPostService;

    /**
     * 切入前
     *
     * @param point 切点
     */
    @Before("@annotation(accessControl)")
    public void doBefore(JoinPoint point, AccessControl accessControl) {
        // 获取当前的用户
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(user) || user.isOrgGeneralManager()) {
            return;
        }

        // 获取参数对象
        PermissionParamVo permissionParamVo = getPermissionParamVo(point);
        if (Objects.isNull(permissionParamVo)) {
            return;
        }

        // 获取当前人以及分管下属的权限
        if (accessControl.whetherPenetrateSubLevel()) {
            setPermissionSubLevel(permissionParamVo, user, accessControl);
            return;
        }

        setCurrentUserPermission(permissionParamVo, user);
    }

    /**
     * 设置权限子级
     *
     * @param permissionParamVo 参数对象
     * @param user              用户信息
     * @param accessControl     权限注解
     */
    private void setPermissionSubLevel(PermissionParamVo permissionParamVo, SecurityUserInfo user, AccessControl accessControl) {
        // 获取范围用户id集合
        HttpServletRequest request = HuakeRequestContextHolder.getContext();
        if (Objects.isNull(request)) {
            request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
        }
        String menuKey = request.getHeader(CommonConstants.MENU_KEY);
        log.info("menuKey:{}", menuKey);
        List<Long> userIdsPermission = roleDataPermissionService.getCurrentUserAuthScopeUser(user, menuKey).stream().sorted().toList();
        String menuKeyState = menuKey == null || menuKey.isBlank()
                ? "<missing>"
                : (menuKey.matches("\\d{1,24}") ? menuKey : "<invalid>");
        boolean allScope = userIdsPermission.contains(NumberConstants.LONG_ZERO);
        log.info("权限诊断: traceId={}, uri={}, userId={}, orgId={}, menuKey={}, scopeSize={}, "
                        + "allScope={}, includesSystemCreator={}, permissionFilterApplied={}",
                request.getHeader(AgentCons.TRACE_ID_HEADER), request.getRequestURI(),
                user.getUserId(), user.getOrgId(), menuKeyState, userIdsPermission.size(), allScope,
                userIdsPermission.contains(CommonConstants.SYSTEM_BY),
                CollUtil.isNotEmpty(userIdsPermission) && !allScope);
        // 没有id 获取 存在0 表示全部信息
        if (CollUtil.isEmpty(userIdsPermission) || userIdsPermission.contains(NumberConstants.LONG_ZERO)) {
            return;
        }

        // 当前用户的权限,无需其他权限
        List<Long> currentPermission = Lists.newArrayList(CommonConstants.SYSTEM_BY, user.getUserId());
        if (CollUtil.isEqualList(userIdsPermission, currentPermission)) {
            setCurrentUserPermission(permissionParamVo, user);
            return;
        }

        permissionParamVo.setUserIdsPermission(userIdsPermission);
        if (accessControl.dept()) {
            List<SysDept> sysDepts = sysDeptService.getDeptByUserIds(user.getOrgId(), userIdsPermission);
            permissionParamVo.setDeptIdsPermission(sysDepts.stream().map(SysDept::getDeptId).toList());
        }
        if (accessControl.post()) {
            permissionParamVo.setPostIdsPermission(sysPostService.getPostIdByUserIds(userIdsPermission));
        }
    }

    /**
     * 获取当前人以及分管下属的权限
     *
     * @param permissionParamVo 参数对象
     * @param user              用户信息
     */
    private void setCurrentUserPermission(PermissionParamVo permissionParamVo, SecurityUserInfo user) {
        // 获取当前用户权限
        List<Long> userIdsPermission = Lists.newArrayList(user.getUserId(), CommonConstants.SYSTEM_BY);
        // 获取当前用户部门权限
        List<Long> deptIdsPermission = user.getDeptList().stream().map(CurrUserDeptRespVo::getDeptId).distinct().toList();
        // 获取当前用户岗位权限
        List<Long> postIdsPermission = user.getPostList().stream().map(CurrUserPostRespVo::getPostId).distinct().toList();
        // 只是自己的权限数据调整
        permissionParamVo.setUserIdsPermission(userIdsPermission);
        permissionParamVo.setDeptIdsPermission(deptIdsPermission);
        permissionParamVo.setPostIdsPermission(postIdsPermission);
    }

    private PermissionParamVo getPermissionParamVo(JoinPoint point) {
        PermissionParamVo permissionParamVo = (PermissionParamVo) Arrays.stream(point.getArgs())
                .filter(v -> Objects.nonNull(v) && v instanceof PermissionParamVo).findFirst().orElse(null);
        if (Objects.isNull(permissionParamVo)) {
            return null;
        }

        permissionParamVo.setUserIdsPermission(null);
        permissionParamVo.setDeptIdsPermission(null);
        permissionParamVo.setPostIdsPermission(null);
        return permissionParamVo;
    }
}
