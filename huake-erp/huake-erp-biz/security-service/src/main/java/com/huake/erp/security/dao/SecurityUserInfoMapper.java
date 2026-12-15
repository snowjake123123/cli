package com.huake.erp.security.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.vo.resp.CurrUserDeptRespVo;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import com.huake.erp.user.vo.resp.CurrUserOrgRespVo;
import com.huake.erp.user.vo.resp.CurrUserPostRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * @author xiaokang
 * @since 2022-12-08
 */
@Mapper
public interface SecurityUserInfoMapper extends BaseMapper<SecurityUserInfo> {


    /**
     * 登录通过account获取到userId 根据userId查询用户信息
     *
     * @param userId 用户ID
     * @return {#SecurityUserInfo}
     */
    @InterceptorIgnore(tenantLine = "true")
    SecurityUserInfo findUserByUserId(@Param("userId") Long userId);


    /**
     * 查询用户角色
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return #{@link SysPostVo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysRole> findUserRole(@Param("orgId") Long orgId, @Param("userId") Long userId);


    /**
     * 查询用户岗位
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return #{@link SysPostVo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CurrUserPostRespVo> findUserPost(@Param("orgId") Long orgId, @Param("userId") Long userId);


    /**
     * 查询用户部门
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return #{@link SysDept}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CurrUserDeptRespVo> findUserDept(@Param("orgId") Long orgId, @Param("userId") Long userId);

    /**
     * 根据用户名查询用户所属组织机构
     *
     * @param userId 用户登录名
     * @return SecurityUserInfo
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CurrUserOrgRespVo> findOrgByUserId(@Param("userId") Long userId);


    /**
     * 设置用户默认组织机构id
     *
     * @param tenantId 租户ID
     * @param orgId    组织机构Id
     * @param userId   userId
     */
    @InterceptorIgnore(tenantLine = "true")
    void setUserDefaultOrg(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId, @Param("userId") Long userId);


    /**
     * 获取用户菜单 包含用户角色的菜单和用户自定义授权菜单
     *
     * @param orgId  组织机构Id
     * @param userId 用户Id
     * @return List<SysMenu>
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CurrUserMenuRespVo> queryUserMenuByUserId(@Param("orgId") Long orgId, @Param("userId") Long userId);


    /**
     * 查询有效的用户信息
     *
     * @param userIds 用户ID
     * @return #{@link SecurityUserInfo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SecurityUserInfo> getSecurityUserByUserIds(@Param("userIds") Set<Long> userIds);

    @InterceptorIgnore(tenantLine = "true")
    boolean checkUserOrgStatus(@Param("userId") Long userId, @Param("orgId") Long orgId);

    /**
     * 根据权限前缀查询菜单id
     *
     * @param permissionPrefixList 权限前缀
     * @param ignorePermissions    忽略权限标志
     * @return 查询结果
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CurrUserMenuRespVo> getAppointMenuPermissionList(@Param("permissionPrefixList") List<String> permissionPrefixList,
                                                          @Param("ignorePermissions") List<String> ignorePermissions);
}
