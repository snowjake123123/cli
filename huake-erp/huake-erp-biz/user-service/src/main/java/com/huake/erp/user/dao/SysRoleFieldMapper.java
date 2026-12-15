package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysRoleField;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.entity.SysRuleFieldDefaultHiddle;
import com.huake.erp.model.system.vo.resp.SysFieldSchemeModuleVo;
import com.huake.erp.model.system.vo.resp.SysFieldSchemeVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 租户：菜单-字段权限配置表，在该表配置的字段为不展示的字段表数据库访问层
 *
 * @author wangkai
 * @since 2023-06-28
 */
@Mapper
public interface SysRoleFieldMapper extends BaseMapper<SysRoleField> {

    /**
     * 查询角色的字段权限配置
     *
     * @param menuId 菜单ID
     * @param roleId 角色ID
     * @return 字段权限配置
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysFieldSchemeVo> listRoleField(@Param("menuId") Long menuId,
                                         @Param("orgId") Long orgId,
                                         @Param("roleId") Long roleId);


    /**
     * 查询菜单对应的字段权限配置
     *
     * @param roleId  角色id
     * @param menuIds 菜单ids
     * @return 字段权限配置
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysFieldSchemeVo> listFieldsByRoleIdAndMenuIds(@Param("roleId") Long roleId, @Param("menuIds") Set<Long> menuIds);


    /**
     * 删除角色的字段权限配置
     *
     * @param roleId 角色ID
     * @return 字段权限配置
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteByRole(@Param("roleId") Long roleId);

    /**
     * 删除角色的字段权限配置
     *
     * @param roleIdList 角色ID
     * @return 字段权限配置
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteByRoles(@Param("roleIdList") List<Long> roleIdList);

    SysRuleBill getBillByMenuId(@Param("menuId") Long menuId);

    /**
     * 查询用户在指定方案的填写字段 - 新增/修改页面
     *
     * @param orgId  组织ID
     * @param billId 单据ID
     * @return 字段权限配置
     */
    List<SysFieldSchemeModuleVo> listWriteField(@Param("orgId") Long orgId,
                                                @Param("billId") Long billId);

    /**
     * 查询用户在指定方案的查看字段 - 详情页面
     *
     * @param orgId            组织ID
     * @param menuId           菜单ID
     * @param userId           用户ID
     * @param roleIdList       角色ID集合
     * @param roleSize         角色数量
     * @param schemeCode       方案标识
     * @param isGeneralManager 是否为一般管理员
     * @return 字段权限配置
     */
    List<SysFieldSchemeVo> listReadField(@Param("orgId") Long orgId,
                                         @Param("menuId") Long menuId,
                                         @Param("userId") Long userId,
                                         @Param("roleIdList") Set<Long> roleIdList,
                                         @Param("roleSize") Integer roleSize,
                                         @Param("schemeCode") String schemeCode,
                                         @Param("isGeneralManager") Boolean isGeneralManager);

    /**
     * 获取系统内置的隐藏字段
     *
     * @param schemeIds 方案id集合
     * @return 字段id集合
     */
    List<SysRuleFieldDefaultHiddle> selectHiddenFields(@Param("schemeIds") List<Long> schemeIds);
}
