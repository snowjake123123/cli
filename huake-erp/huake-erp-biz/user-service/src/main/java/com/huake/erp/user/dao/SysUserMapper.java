package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.co.vo.resp.CoConferenceUserInfoRespVo;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.vo.req.app.SysAppDeptReqVo;
import com.huake.erp.model.system.vo.resp.app.SysAppEmailUserRespVo;
import com.huake.erp.system.api.dto.WmsUserCandidateDto;
import com.huake.erp.system.api.dto.WmsUserCandidatePageReqDto;
import com.huake.erp.system.api.dto.WmsUserCandidateResolveReqDto;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserDept;
import com.huake.erp.user.vo.req.SysUserByRoleReq;
import com.huake.erp.user.vo.req.SysUserReqVo;
import com.huake.erp.user.vo.req.SysUsersOwnerPermissionDataVo;
import com.huake.erp.user.vo.req.UserImportFromTenantPageReqVo;
import com.huake.erp.user.vo.resp.PostFunnelVo;
import com.huake.erp.user.vo.resp.RoleFunnelVo;
import com.huake.erp.user.vo.resp.SysAccountOrgStatusVo;
import com.huake.erp.user.vo.resp.SysTenantOrgVo;
import com.huake.erp.user.vo.resp.SysUserDeptReportVo;
import com.huake.erp.user.vo.resp.SysUserElectronicSignVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.user.vo.resp.SysUserSimple;
import com.huake.erp.user.vo.resp.SysUserVo;
import com.huake.erp.user.vo.resp.UserImportFromTenantPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.io.Serializable;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 针对表【sys_user(用户的信息表)】的数据库操作Mapper
 *
 * @author admin
 * @since 2022-10-31
 */
@Mapper
public interface SysUserMapper extends JhBaseMapper<SysUser> {

    /**
     * 仅批量修改默认组织标识，禁止用旧用户对象覆盖并发变更的账号状态。
     *
     * @param users 用户ID及目标默认组织标识
     * @return 实际更新行数
     */
    int updateDefaultOrgFlags(@Param("users") List<SysUser> users);

    /**
     * 分页查询 WMS 当前组织可用用户候选。
     *
     * @param page 分页参数
     * @param req WMS 候选条件
     * @param orgId 当前组织 ID
     * @return 用户候选分页
     */
    Page<WmsUserCandidateDto> pageWmsUserCandidates(
            Page<WmsUserCandidateDto> page,
            @Param("req") WmsUserCandidatePageReqDto req,
            @Param("orgId") Long orgId);

    /**
     * 批量解析 WMS 制单人候选。
     *
     * @param req 批量解析条件
     * @param orgId 当前组织 ID
     * @return 轻量用户候选
     */
    List<WmsUserCandidateDto> resolveWmsUserCandidates(
            @Param("req") WmsUserCandidateResolveReqDto req,
            @Param("orgId") Long orgId);

    /**
     * 通过角色ID查询用户
     *
     * @param reqVo 入参
     * @param page  分页模型
     * @return #{@link SysUserSimple}
     */
    Page<SysUserSimple> pageByRole(@Param("req") SysUserByRoleReq reqVo,
                                   Page<SysUserSimple> page);


    /**
     * 通过用户ids查询用户部门名称
     *
     * @param userIds 用户ids
     * @param orgId   组织id
     * @return #{@link SysUserSimple}
     */
    List<SysUserSimple> getUserDeptNameByUserIds(@Param("userIds") List<Long> userIds, @Param("orgId") Long orgId);

    /**
     * 通过部门ids查询用户
     *
     * @param deptIds 部门ids
     * @return #{@link SysUser}
     */
    List<SysUser> selectUserByDeptIds(@Param("deptIds") List<Long> deptIds);

    /**
     * 通过部门ids查询用户
     *
     * @param deptIds 部门ids
     * @return #{@link SysUser}
     */
    List<SysUser> selectDataScopeUserByDeptIds(@Param("deptIds") List<Long> deptIds, @Param("reqVo") PermissionParamVo permissionParamVo);

    /**
     * 用户分页列表
     *
     * @param page    分页参数
     * @param sysUser 用户查询条件
     * @return #{@link SysUserVo}
     */
    @DataScope(tableAlias = "u", tableColumn = "user_id")
    Page<SysUserVo> selectUserPage(Page<SysUserVo> page, @Param("user") SysUserReqVo sysUser);

    /**
     * 是否存在无部门用户（空桶判定，与用户列表同口径数据范围）
     *
     * @param reqVo 查询条件（orgId）
     * @return 无部门用户数量
     */
    @DataScope(tableAlias = "u", tableColumn = "user_id")
    int countUserWithoutDept(@Param("user") SysUserReqVo reqVo);

    Page<SysUserVo> selectUserPageNoDataPermission(Page<SysUserVo> page, @Param("user") SysUserReqVo sysUser);

    /**
     * 用户分页列表
     *
     * @param page    分页参数
     * @param sysUser 用户查询条件
     * @return #{@link SysUserVo}
     */
    @DataScope(tableAlias = "u", tableColumn = "user_id", useOriginalUser = true)
    Page<SysUserVo> selectUserPageForOriginalUser(Page<SysUserVo> page, @Param("user") SysUserReqVo sysUser);

    Page<SysUserVo> selectUserPageForOriginalUserNoDataPermission(Page<SysUserVo> page, @Param("user") SysUserReqVo sysUser);

    /**
     * 从租户导入用户-源组织用户分页列表
     *
     * @param page 分页参数
     * @param req  查询条件
     * @return #{@link UserImportFromTenantPageVo}
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<UserImportFromTenantPageVo> selectUserPageForImportFromTenant(Page<UserImportFromTenantPageVo> page,
                                                                       @Param("req") UserImportFromTenantPageReqVo req);


    /**
     * 用户列表
     *
     * @param sysUser 用户查询条件
     * @return #{@link SysUserVo}
     */
    List<SysUserListVo> selectUserList(@Param("user") SysUserReqVo sysUser);

    @InterceptorIgnore(tenantLine = "true")
    List<SysUserListVo> selectUserList(@Param("user") SysUserReqVo sysUser, Long orgId);

    /**
     * 根据用户ids用户列表
     *
     * @param ids   用ids
     * @param orgId 组织id
     * @return #{@link SysUserVo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUserListVo> selectUserListByIds(@Param("ids") List<Long> ids,
                                            @Param("orgId") Long orgId);

    /**
     * 查询当前操作人权限范围内的用户信息
     *
     * @param permissionDataVo 查询条件
     * @return 权限范围内用户
     */
    @DataScope(tableAlias = "u", tableColumn = "user_id")
    List<SysUserListVo> selectPermissionUserData(@Param("permissionDataVo") SysUsersOwnerPermissionDataVo permissionDataVo);


    List<SysUserListVo> getUserLimitList(@Param("user") SysUserReqVo userReqVo);

    /**
     * 逻辑删除用户
     *
     * @param userIds 用户ids
     * @return int
     */
    int updateUserStatus(@Param("userIds") List<Long> userIds);

    /**
     * 查询我作为上属的所有下属用户ID、递归 不包含我自己
     *
     * @param userId   用户id
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return int
     */
    Set<Long> selectUserAsLeader(@Param("userId") Long userId, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    Set<Long> selectUserAsImmediateLeader(@Param("userId") Long userId, @Param("orgId") Long orgId);


    /**
     * 查找用户本人以及下属的id信息
     *
     * @param userIds  用户id
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return int
     */
    Set<Long> selectUsersLeader(@Param("userIds") List<Long> userIds, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 查询用户的直属领导 递归上级直属领导的上级直属领导
     *
     * @param userIds  用户id
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return int
     */
    Set<Long> selectUsersImmediateLeaders(@Param("userIds") List<Long> userIds, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 查询我以及我的上属的所有用户ID、递归
     *
     * @param userId 用户id
     * @param orgId  组织ID
     * @return int
     */
    Set<Long> selectUserLeader(@Param("userId") Long userId, @Param("orgId") Long orgId,
                               @Param("tenantId") Long tenantId);

    /**
     * 查找组织总经理
     *
     * @param orgId    组织id
     * @param roleCode 角色编码
     */
    @InterceptorIgnore(tenantLine = "true")
    SysUser selectOrgGeneralManager(@Param("orgId") Long orgId, @Param("roleCode") String roleCode);

    /**
     * 查找用户本人以及下属的id信息
     *
     * @param userIds 用户id集合
     * @param orgId   组织id
     * @return 本人以及下属的id信息
     */
    Set<Long> selectUsersSubordinate(@Param("userIds") List<Long> userIds, @Param("orgId") Long orgId);


    /**
     * 通过组织ID和工号查询用户
     *
     * @param orgId      组织ID
     * @param userNoList 工号集合
     * @return 用户对象信息
     */
    List<SysUser> selectUserByOrgAndNoList(@Param("orgId") Long orgId, @Param("userNoList") List<String> userNoList);

    /**
     * 修改用户密码
     *
     * @param userId 用户id
     * @param pass   新密码
     * @return int
     */
    Integer changePwd(@Param("userId") Long userId, @Param("pass") String pass);

    /**
     * 查找当前用户作为直属主管 + 分管领导 + 部门负责人的下级成员id 包含自己 不查询部门的下级部门...
     *
     * @param userId   用户id
     * @param tenantId 租户id
     * @param orgId    组织id
     * @return int
     */
    Set<Long> selectLeaderSelfAndSubUserIds(@Param("userId") Long userId,
                                            @Param("orgId") Long orgId,
                                            @Param("tenantId") Long tenantId);


    /**
     * 获取当前用户作为主管的所有下属用户id
     *
     * @param userId    当前登录用户id
     * @param orgId     当前组织id
     * @param isManager 是否是主管
     * @return 用户id
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> listSubordinate(@Param("userId") Long userId,
                               @Param("orgId") Long orgId,
                               @Param("isManager") Boolean isManager);

    /**
     * 批量查询用户 忽略租户
     *
     * @param userIds 用户ids
     * @return #{@link SysUser}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> getUserByIds(@Param("userIds") List<Long> userIds);

    /** 查询历史禁用用户，供销售目标历史修正使用。 */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> selectSaleQuotaHistoryDisabledUsers(@Param("orgId") Long orgId,
                                                      @Param("userIds") List<Long> userIds);

    @InterceptorIgnore(tenantLine = "true")
    Long countEmployeeArchiveByIdentity(@Param("orgId") Long orgId,
                                        @Param("tenantId") Long tenantId,
                                        @Param("phone") String phone);

    /**
     * 获取id值最大的用户编号
     *
     * @param tenantId 租户id
     * @return 用户编号
     */
    @InterceptorIgnore(tenantLine = "true")
    String getMaxUserId(@Param("tenantId") Long tenantId);

    /**
     * 获取当前组织部门用户关系
     *
     * @param orgId 当前组织
     * @return 用户部门集合
     */
    List<SysUserDept> selectUserAndDept(@Param("orgId") Long orgId);

    /**
     * 获取当前节点下所有子节点id
     *
     * @param reqVo 请求参数
     * @return 子节点id
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectChildNode(@Param("reqVo") SysUserReqVo reqVo);

    /**
     * 根据 ID 查询
     *
     * @param id 主键ID
     */
    @Override
    @InterceptorIgnore(tenantLine = "true")
    SysUser selectById(Serializable id);

    List<SysUserListVo> getUserListByIds(@Param("userIds") Collection<Long> userIds,
                                         @Param("orgId") Long orgId);

    Set<SysUserListVo> getUserListByIds(@Param("userIds") Set<Long> userIds,
                                        @Param("orgId") Long orgId);

    List<SysUser> listByRoleIds(@Param("roleIds") List<Long> roleIds);

    /**
     * app端根据部门获取员工信息
     *
     * @param page  分页模型
     * @param reqVo 请求参数
     * @return 员工信息
     */
    Page<SysAppEmailUserRespVo> listAppUserByDept(Page<SysAppEmailUserRespVo> page, @Param("reqVo") SysAppDeptReqVo reqVo);

    /**
     * 销售询价单接收人下拉列表
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 用户列表
     */
    Page<SysUserListVo> listInquiryReceiver(Page<SysUserListVo> page, @Param("reqVo") SysUserReqVo reqVo);

    /**
     * 会议管理模块查看参会人员信息接口
     *
     * @param page    分页模型
     * @param userIds 用户id
     * @param orgId   组织id
     * @return 人员信息列表
     */
    Page<CoConferenceUserInfoRespVo> listByParticipantsMeetingUserIds(Page<CoConferenceUserInfoRespVo> page,
                                                                      @Param("userIds") List<Long> userIds,
                                                                      @Param("orgId") Long orgId);

    List<SysUserDeptReportVo> selectUserDept(@Param("deptIds") List<Long> deptIds);

    /**
     * 根据用户id查询用户id及姓名对象集合
     *
     * @param userSet 用户id
     * @return 用户id及姓名对象集合
     */
    Set<UserIdName> listIdNameByUserIds(@Param("userSet") Set<Long> userSet);


    /**
     * 根据组织id获取当前组织的全部用户信息
     *
     * @param orgId 组织id
     * @return 当前组织的全部用户集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> listSysUserByOrgId(@Param("orgId") Long orgId);


    /**
     * 查询账号在所有租户下启动的组织信息
     *
     * @param accountId 账号ID
     * @return #{@link SysTenantOrgVo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysTenantOrgVo> getTenantOrgByAccountId(@Param("accountId") Long accountId);

    /**
     * 查询账号在所有租户下的组织用户及启用状态（含已禁用用户，不含已删除的用户、组织、租户）
     *
     * @param accountId 账号ID
     * @return #{@link SysAccountOrgStatusVo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysAccountOrgStatusVo> listAccountOrgStatus(@Param("accountId") Long accountId);

    /**
     * 按用户ID查询账号ID（跨租户）
     *
     * @param userIds 用户ID
     * @return 账号ID
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> listAccountIdsByUserIds(@Param("userIds") Collection<Long> userIds);

    /**
     * 查询账号在指定租户的所有可用的组织
     *
     * @param accountId 账号ID
     * @param tenantId  租户ID
     * @return #{@link SysTenantOrgVo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysTenantOrgVo> getAccountTenantOrg(@Param("accountId") Long accountId, @Param("tenantId") Long tenantId);

    /**
     * 批量设为默认组织
     *
     * @param orgId      组织ID
     * @param accountIds 账号ID
     */
    Integer setDefaultOrg(@Param("orgId") Long orgId, @Param("accountIds") List<Long> accountIds);

    /**
     * 企微异步任务按显式租户和组织读取待禁用ERP用户。
     */
    @InterceptorIgnore(tenantLine = "true")
    SysUser selectForWecomDisable(@Param("userId") Long userId,
                                  @Param("tenantId") Long tenantId,
                                  @Param("orgId") Long orgId);

    /**
     * 企微离职禁用流程补充更新ERP在职状态和离职日期。
     */
    @InterceptorIgnore(tenantLine = "true")
    int markDepartedFromWecom(@Param("userId") Long userId,
                              @Param("tenantId") Long tenantId,
                              @Param("orgId") Long orgId,
                              @Param("dimissionDate") Date dimissionDate,
                              @Param("updateBy") Long updateBy);

    List<SysUserElectronicSignVo> getElectronicSignByUserIds(@Param("userIds") List<Long> userIds);

    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectUserByDeptIdsNoTenantId(@Param("deptIds") List<Long> deptIds);

    /**
     * 获取已启用的用户信息
     *
     * @param userIds 用户id集合
     * @return 启用的用户信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> getEnableUserByUserIds(@Param("userIds") List<Long> userIds);

    /**
     * 根据组织id获取当前组织的全部用户信息
     *
     * @param orgId  组织id
     * @param userId 用户id
     * @return 当前用户其他组织信息
     */
    @InterceptorIgnore(tenantLine = "true")
    SysUser selectOrgUserByOrgId(@Param("orgId") Long orgId, @Param("userId") Long userId);

    /**
     * 根据组织id获取当前组织的用户精简信息
     *
     * @param orgId  组织id
     * @param userId 用户id
     * @return 当前用户其他组织精简信息
     */
    @InterceptorIgnore(tenantLine = "true")
    SysUser selectOrgUserSimpleByOrgId(@Param("orgId") Long orgId, @Param("userId") Long userId);

    @InterceptorIgnore(tenantLine = "true")
    SysUserVo getByKeyword(@Param("keyword") String keyword, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> getEnableWithinTheCurrentTime(@Param("userIds") List<Long> userIds,
                                                @Param("startTime") Date startTime,
                                                @Param("endTime") Date endTime);


    int resetUserPwd(@Param("userIds") Set<Long> userIds, @Param("password") String password);

    List<PostFunnelVo> selectPostFunnel(@Param("user") SysUserReqVo sysUser);

    List<RoleFunnelVo> selectRoleFunnel(@Param("user") SysUserReqVo sysUser);

    List<DeptIdName> deptFunnel(@Param("user") SysUserReqVo userReqVo);

    /**
     * 根据用户ids用户列表
     *
     * @param orgId 组织id
     * @return #{@link SysUserVo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<DownListVo> selectUserDownByOrgId(@Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    Long selectCountByCondition(@Param("userNo") String userNo, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    @InterceptorIgnore(tenantLine = "true")
    int batchInsert(@Param("users") List<SysUser> users);

    @InterceptorIgnore(tenantLine = "true")
    List<SysTenantOrgVo> getTenantByAccountId(@Param("accountId") Long accountId);

    @InterceptorIgnore(tenantLine = "true")
    void disableUser(@Param("userIds") List<Long> userIds);

    List<SysPost> deptPost(@Param("deptId") Long deptId,
                           @Param("userId") Long userId);

    List<Long> queryNoDeptUserIds(@Param("orgId") Long userId);

    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> selectAllUser();

    String getUserName(@Param("userId") Long userId);

    /**
     * 查询租户下启用用户数量
     *
     * @param tenantId 租户ID
     * @return 启用用户数量
     */
    @InterceptorIgnore(tenantLine = "true")
    Long selectEnabledUserCount(@Param("tenantId") Long tenantId);

    List<Long> filterEnabledUserIds(@Param("userIds") List<Long> userIds);

    /** 查询当前组织本次待禁用的启用用户，已禁用用户不进入状态变更名单。 */
    List<Long> selectEnabledUsersForDisable(@Param("orgId") Long orgId, @Param("userIds") Set<Long> userIds);

    /** 仅将仍启用的用户改为禁用，状态和离职日期一次写入，返回数量供并发校验。 */
    int disableEnabledUsers(@Param("orgId") Long orgId, @Param("userIds") Set<Long> userIds,
                            @Param("actionTime") Date actionTime);

}




