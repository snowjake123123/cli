package com.huake.erp.security.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * AI Agent 服务功能组授权查询（租户、组织、用户三级）
 *
 * @author kian
 * @since 2026-10-20
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface AgentServiceAuthorizationMapper {

    /**
     * 查询租户是否开通指定功能组：功能组的菜单在租户的产品版本里，或在管理后台给租户单独开通（与登录取菜单的口径一致）。
     */
    @Select({
            "SELECT COUNT(1)",
            "FROM sys_menu_group smg",
            "INNER JOIN sys_menu_group_relation smgr ON smgr.group_id = smg.group_id",
            "INNER JOIN sys_menu sm ON sm.menu_id = smgr.menu_id AND sm.delete_flag = 0",
            "WHERE smg.group_name = #{groupName} AND smg.delete_flag = 0",
            "  AND (EXISTS (SELECT 1 FROM sys_tenant_expansion ste",
            "               INNER JOIN sys_pv_menu spm ON spm.pv_id = ste.pv_id",
            "               WHERE ste.tenant_id = #{tenantId} AND spm.menu_id = sm.menu_id)",
            "    OR EXISTS (SELECT 1 FROM sys_tenant_menu stm",
            "               WHERE stm.tenant_id = #{tenantId} AND stm.menu_id = sm.menu_id))"
    })
    int countTenantAuthorization(@Param("tenantId") Long tenantId,
                                 @Param("groupName") String groupName);

    /**
     * 查询组织内是否已有角色或用户被分配指定功能组。
     */
    @Select({
            "SELECT COUNT(1)",
            "FROM (",
            "  SELECT srm.menu_id",
            "  FROM sys_role sr",
            "  INNER JOIN sys_role_menu srm ON srm.role_id = sr.role_id",
            "  WHERE sr.tenant_id = #{tenantId} AND sr.org_id = #{orgId} AND sr.role_status = 0",
            "  UNION ALL",
            "  SELECT user_menu.menu_id",
            "  FROM sys_user_menu user_menu",
            "  WHERE user_menu.tenant_id = #{tenantId} AND user_menu.org_id = #{orgId}",
            ") org_menu",
            "INNER JOIN sys_menu_group_relation smgr ON smgr.menu_id = org_menu.menu_id",
            "INNER JOIN sys_menu_group smg ON smg.group_id = smgr.group_id AND smg.delete_flag = 0",
            "INNER JOIN sys_menu sm ON sm.menu_id = org_menu.menu_id AND sm.delete_flag = 0",
            "WHERE smg.group_name = #{groupName}"
    })
    int countOrganizationAuthorization(@Param("tenantId") Long tenantId,
                                       @Param("orgId") Long orgId,
                                       @Param("groupName") String groupName);

    /**
     * 查询当前用户是否通过角色或用户独立菜单获得指定功能组。
     */
    @Select({
            "SELECT COUNT(1)",
            "FROM (",
            "  SELECT srm.menu_id",
            "  FROM sys_user_role sur",
            "  INNER JOIN sys_role sr ON sr.role_id = sur.role_id",
            "  INNER JOIN sys_role_menu srm ON srm.role_id = sr.role_id",
            "  WHERE sur.user_id = #{userId} AND sr.tenant_id = #{tenantId}",
            "    AND sr.org_id = #{orgId} AND sr.role_status = 0",
            "  UNION ALL",
            "  SELECT user_menu.menu_id",
            "  FROM sys_user_menu user_menu",
            "  WHERE user_menu.user_id = #{userId} AND user_menu.tenant_id = #{tenantId}",
            "    AND user_menu.org_id = #{orgId}",
            ") user_grant",
            "INNER JOIN sys_menu_group_relation smgr ON smgr.menu_id = user_grant.menu_id",
            "INNER JOIN sys_menu_group smg ON smg.group_id = smgr.group_id AND smg.delete_flag = 0",
            "INNER JOIN sys_menu sm ON sm.menu_id = user_grant.menu_id AND sm.delete_flag = 0",
            "WHERE smg.group_name = #{groupName}"
    })
    int countUserAuthorization(@Param("tenantId") Long tenantId,
                               @Param("orgId") Long orgId,
                               @Param("userId") Long userId,
                               @Param("groupName") String groupName);
}
