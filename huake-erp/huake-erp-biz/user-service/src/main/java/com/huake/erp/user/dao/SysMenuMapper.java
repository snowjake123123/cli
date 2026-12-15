package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.base.model.node.TreeNode;
import com.huake.erp.user.entity.SysMenu;
import com.huake.erp.user.vo.resp.SysMenuPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 针对表【sys_menu(菜单权限表)】的数据库操作Mapper
 *
 * @author admin
 * @Entity com.huake.base.admin.SysMenu
 * @since 2022-10-31 13:36:20
 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {


    /**
     * 菜单列表
     *
     * @return 菜单列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysMenu> selectMenuList();

    /**
     * 查询所有可配置字段方案的菜单
     *
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysMenu> findAllListForScheme();

    /**
     * 查询用户可配置字段方案的菜单
     *
     * @param menuIds 菜单id
     * @return 租戶id
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysMenu> findListForSchemeByUser(@Param("menuIds") List<Long> menuIds);

    /**
     * 逻辑删除菜单
     *
     * @param idList 菜单ids
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    Integer updateMenuStatus(@Param("idList") List<Long> idList);

    /**
     * 校验菜单名是否存在
     *
     * @param menuName 菜单名
     * @param parentId 夫id
     * @return 是否存在
     */
    @InterceptorIgnore(tenantLine = "true")
    SysMenu checkMenuNameUnique(@Param("menuName") String menuName, @Param("parentId") Long parentId);

    /**
     * 菜单树
     *
     * @return 菜单树
     */
    @InterceptorIgnore(tenantLine = "true")
    List<TreeNode> menuTree();

    /**
     * 查询租户菜单权限
     *
     * @param tenantId 租户id
     * @return 菜单
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysMenuPageVo> getTenantMenuList(@Param("tenantId") Long tenantId);

    /**
     * 根据版本号查询租户菜单权限id
     *
     * @param pvId 版本号
     * @return 菜单
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> getPvMenuList(@Param("pvId") Long pvId);

    /**
     * 查询指定权限标志的菜单id集合
     *
     * @param permissionPrefixs 权限标志前缀集合
     * @return 查询公司管理的权限
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> getAppointMenuList(@Param("permissionPrefixs") List<String> permissionPrefixs);

    /**
     * 查询指定权限标志的菜单id集合，排除指定的权限标识
     *
     * @param permissionPrefixs     权限标志前缀集合
     * @param excludedPermissions   需要排除的权限标识集合
     * @return 菜单id集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> getAppointMenuListExcluded(@Param("permissionPrefixs") List<String> permissionPrefixs,
                                          @Param("excludedPermissions") List<String> excludedPermissions);

    String getUserPermissionStr(@Param("userId") Long userId,
                                @Param("tenantId") Long tenantId,
                                @Param("orgId") Long orgId,
                                @Param("per") String per);

    /**
     * 根据父id查询用户单据菜单权限
     *
     * @param userId    用户id
     * @param tenantId  租户id
     * @param orgId     组织id
     * @param parentIds 父id集合
     * @return
     */
    String getUserPermissionStrByParentId(@Param("userId") Long userId,
                                          @Param("tenantId") Long tenantId,
                                          @Param("orgId") Long orgId,
                                          @Param("parentIds") List<Long> parentIds);

    /**
     * 查询租户对应版本的所有菜单
     *
     * @param tenantId 租户id
     * @return
     */
    List<SysMenu> findTenantMenus(@Param("tenantId") Long tenantId);

    List<String> getUserPermissionList(@Param("userId") Long userId,
                                       @Param("tenantId") Long tenantId,
                                       @Param("orgId") Long orgId,
                                       @Param("per") String per);

    List<String> getUserPermissionListByParentId(@Param("userId") Long userId,
                                                 @Param("tenantId") Long tenantId,
                                                 @Param("orgId") Long orgId,
                                                 @Param("parentIds") List<Long> parentIds);
}




