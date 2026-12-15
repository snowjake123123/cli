package com.huake.erp.user.aspect;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.db.sql.LogicalOperator;
import com.baomidou.mybatisplus.core.enums.SqlKeyword;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.service.SysRoleDataPermissionService;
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
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 数据权限过滤处理
 *
 * @author xiaokang
 * @since 2023-07-01
 */
@Slf4j
@Aspect
@Component
public class DataScopeAspect {

    /**
     * 数据权限过滤关键字
     */
    private static final String DATA_SCOPE = "dataScope";

    /**
     * 使用原始用户
     */
    private static final Boolean USE_ORIGINAL_USER = true;

    /**
     * 数据权限缓存
     */
    private static final String DATA_SCOPE_USERS = "DATA_SCOPE_USERS";

    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;

    /**
     * 切入前
     *
     * @param point     切点
     * @param dataScope 注解
     */
    @Before("@annotation(dataScope)")
    public void doBefore(JoinPoint point, DataScope dataScope) {
        clearDataScope(point);
        handleDataScope(point, dataScope);
    }

    protected void handleDataScope(JoinPoint joinPoint, DataScope dataScope) {
        // 获取当前的用户
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        if (Objects.isNull(currentUser)) {
            return;
        }
        // 使用原始用户
        if (Objects.equals(dataScope.useOriginalUser(), USE_ORIGINAL_USER)
                && ObjectUtil.isNotNull(currentUser.getOriginalUser())) {
            currentUser = currentUser.getOriginalUser();
        }
        if (!currentUser.getIsTenantAdmin() && !currentUser.isOrgGeneralManager()) {
            PermissionParamVo permissionParamVo = checkDataScope(joinPoint, dataScope);
            // 如果是超级管理员，则不过滤数据
            dataScopeFilter(permissionParamVo, currentUser, dataScope);
        }
    }

    private PermissionParamVo checkDataScope(JoinPoint joinPoint, DataScope dataScope) {
        String[] tableAlias = dataScope.tableAlias();
        String[] tableColumns = dataScope.tableColumn();
        if (ArrayUtil.length(tableAlias) != ArrayUtil.length(tableColumns)) {
            throw new ServiceException(CommonErrorCode.CHECK_DATA_PERMISSION_CONFIGURATION_REASONABLE);
        }
        List<Object> objects = Arrays.stream(joinPoint.getArgs())
                .filter(v -> Objects.nonNull(v) && v instanceof PermissionParamVo).toList();

        if (CollUtil.isEmpty(objects)) {
            // 说明当前方法加了 @DataScope注解 但是未继承PermissionParamVo基类
            throw new ServiceException(CommonErrorCode.CHECK_DATA_PERMISSIONS_ARE_CONFIGURED);
        }
        return (PermissionParamVo) objects.get(0);
    }

    /**
     * 数据范围过滤
     *
     * @param paramVo 切点
     * @param user    用户
     */
    @SuppressWarnings("unchecked")
    public void dataScopeFilter(PermissionParamVo paramVo, SecurityUserInfo user, DataScope dataScope) {
        Set<Long> userIds = new HashSet<>();
        // 优先从线程上下文中获取request 如果为空 则从当前请求上下文中获取
        HttpServletRequest request = HuakeSecurityContextHolder.getRequestContext();
        if (request == null) {
            request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
        }
        Object currentUserAuthScopeUser = request.getAttribute(DATA_SCOPE_USERS);
        if (ObjectUtil.isNotNull(currentUserAuthScopeUser)) {
            userIds.addAll((Set<Long>) currentUserAuthScopeUser);
        } else {
            String menuKey = request.getHeader(CommonConstants.MENU_KEY);
            userIds.addAll(roleDataPermissionService.getCurrentUserAuthScopeUser(user, menuKey));
            request.setAttribute(DATA_SCOPE_USERS, userIds);
        }
        // sql组装
        StringBuilder sqlInjection = buildInjectionSql(dataScope, userIds);
        paramVo.getParams().put(DATA_SCOPE, String.valueOf(sqlInjection));
    }

    /**
     * 构建数据权限注入 SQL（供非切面场景复用，确保与 @DataScope 切面同口径）
     * <p>
     * 与 {@link #buildInjectionSql(DataScope, Set)} 逻辑完全一致，
     * 默认 logicalOperator=OR、isSubLastQuota=false，单表单字段场景。
     * 空集合返回 " and false "；含 0 返回空串（最大权限，不过滤）。
     *
     * @param userIds     数据权限范围内的用户ID集合
     * @param tableAlias  表别名（如 "u"）
     * @param tableColumn 表字段名（如 "user_id"）
     * @return SQL 注入片段
     */
    public static String buildDataScopeSql(Set<Long> userIds, String tableAlias, String tableColumn) {
        return buildInjectionSql(userIds, new String[]{tableAlias}, new String[]{tableColumn},
                LogicalOperator.OR, false).toString();
    }

    private static StringBuilder buildInjectionSql(DataScope dataScope, Set<Long> userIds) {
        return buildInjectionSql(userIds, dataScope.tableAlias(), dataScope.tableColumn(),
                dataScope.logicalOperator(), dataScope.isSubLastQuota());
    }

    /**
     * 数据权限 SQL 注入核心实现
     * <p>
     * 空集合 → " and false "（无任何权限）
     * 含 0   → 空串（最大权限，不过滤）
     * 多个   → AND (alias.column IN (1,2,3))
     * 单个   → AND (alias.column = (1))
     *
     * @param userIds          权限范围内的用户ID集合
     * @param tableAlias       表别名数组
     * @param tableColumns     表字段数组
     * @param logicalOperator  多字段时的逻辑运算符
     * @param isSubLastQuota   是否截取最后一个右括号
     * @return SQL 注入片段
     */
    private static StringBuilder buildInjectionSql(Set<Long> userIds, String[] tableAlias, String[] tableColumns,
                                                    LogicalOperator logicalOperator, boolean isSubLastQuota) {
        if (CollUtil.isEmpty(userIds)) {
            // 如果未查询到数据授权信息 说明没有任何权限
            return new StringBuilder(" and false ");
        }
        if (userIds.contains(0L)) {
            // 数据权限包含0 说明拥有当前菜单最大权限
            return new StringBuilder();
        }
        StringBuilder sqlInjection = new StringBuilder(" ");
        sqlInjection.append(SqlKeyword.AND).append(" (");


        // 拼接授权范围内的userIds
        String permission = userIds.toString();
        permission = permission.replace("[", " (");
        permission = permission.replace("]", ") ");

        int index = 0;
        for (String tableAlia : tableAlias) {
            sqlInjection.append(tableAlia);
            sqlInjection.append(".");
            sqlInjection.append(tableColumns[index]).append(" ");
            if (CollUtil.size(userIds) == 1) {
                sqlInjection.append(StringPool.EQUALS);
            } else {
                sqlInjection.append(SqlKeyword.IN);
            }
            sqlInjection.append(permission);
            if (index != tableAlias.length - 1) {
                sqlInjection.append(logicalOperator.name()).append(" ");
            }
            index++;
        }
        // final sql eg: and (u.user_id in (1,2,3) or u.user_id in (1,2,3))
        if (!isSubLastQuota) {
            sqlInjection.append(" )");
        }
        return sqlInjection;
    }


    /**
     * 拼接权限sql前先清空params.dataScope参数防止注入
     */
    private void clearDataScope(final JoinPoint joinPoint) {
        List<Object> objects = Arrays.stream(joinPoint.getArgs())
                .filter(v -> Objects.nonNull(v) && v instanceof PermissionParamVo).toList();
        for (Object o : objects) {
            PermissionParamVo baseEntity = (PermissionParamVo) o;
            baseEntity.getParams().put(DATA_SCOPE, "");
        }
    }
}

