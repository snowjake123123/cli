package com.huake.erp.user.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.vo.resp.SysAuthRoleMenuPermissionVo;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.service.SysSecurityPolicyService;
import com.huake.erp.user.service.SysUserExpansionService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.service.UserImportFromTenantAsyncService;
import com.huake.erp.user.vo.req.SysTenantResetPwdVo;
import com.huake.erp.user.vo.req.SysUserAccountUpsertVo;
import com.huake.erp.user.vo.req.SysUserAddReqVo;
import com.huake.erp.user.vo.req.SysUserBatchUpdateVo;
import com.huake.erp.user.vo.req.SysUserByRoleReq;
import com.huake.erp.user.vo.req.SysUserEnableOrDisableReqVo;
import com.huake.erp.user.vo.req.SysUserReqVo;
import com.huake.erp.user.vo.req.UserImportFromTenantPageReqVo;
import com.huake.erp.user.vo.req.UserImportFromTenantReqVo;
import com.huake.erp.user.vo.req.UserSetDefaultOrgVo;
import com.huake.erp.user.vo.resp.CurrUserInfoRespVo;
import com.huake.erp.user.vo.resp.PostFunnelVo;
import com.huake.erp.user.vo.resp.RoleFunnelVo;
import com.huake.erp.user.vo.resp.SysUserDetailVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.user.vo.resp.SysUserSimple;
import com.huake.erp.user.vo.resp.SysUserVo;
import com.huake.erp.user.vo.resp.UserImportFromTenantPageVo;
import com.huake.erp.user.vo.resp.UserImportTaskVo;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

import java.util.List;

/**
 * @author xiaokang
 * @since 2022-12-06
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.USER)
@Api(tags = "用户管理")
public class SysUserController {

    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysUserQueryService userQueryService;

    @Resource
    private SysSecurityPolicyService securityPolicyService;
    @Resource
    private SysUserExpansionService userExpansionService;

    @Resource
    private UserImportFromTenantAsyncService userImportFromTenantAsyncService;

    @GetMapping("checkAdminHaveCommonLanding")
    @ApiOperation(value = "校验当前组织是否设置常用登陆地")
    public BaseResult<Object> checkHaveCommonLanding() {
        return securityPolicyService.checkHaveCommonLanding();
    }

    /**
     * 用户分页列表
     *
     * @param sysUser 查询实体
     * @return 所有数据
     */
    @PostMapping("page/noDataPermission")
    @ApiOperation(value = "用户分页列表", notes = "pageNum|pageSize")
    public BaseResult<Page<SysUserVo>> pageUserNoDataPermission(@RequestBody SysUserReqVo sysUser) {
        return sysUserService.pageUserNoDataPermission(sysUser);
    }

    /**
     * 用户分页列表
     *
     * @param sysUser 查询实体
     * @return 所有数据
     */
    @PostMapping("page")
    @ApiOperation(value = "用户分页列表", notes = "pageNum|pageSize")
    public BaseResult<Page<SysUserVo>> page(@RequestBody SysUserReqVo sysUser) {
        return sysUserService.pageUser(sysUser);
    }

    @ApiOperation("用户所属部门漏斗")
    @PostMapping("/page/dept/funnel")
    public BaseResult<List<DownListVo>> pageDeptFunnel(@RequestParam(value = "deptId", required = false) Long deptId,
                                                       @RequestParam(value = "orgId") Long orgId) {
        return sysUserService.pageDeptFunnel(deptId, orgId);
    }

    /**
     * 查询角色的关联用户
     *
     * @param req 查询参数
     * @return 用户
     */
    @PostMapping("pageByRole")
    @ApiOperation(value = "查询角色的关联用户", notes = "SysUserByRoleReq")
    public BaseResult<Page<SysUserSimple>> pageByRole(@RequestBody SysUserByRoleReq req) {
        return BaseResult.ofSuccess(sysUserService.pageByRole(req));
    }

    /**
     * 用户列表
     *
     * @param sysUser 查询条件
     * @return #{@link SysUserVo}
     */
    @PostMapping("list")
    @ApiOperation(value = "用户列表", notes = "用户列表,不带分页,不带权限")
    public BaseResult<List<SysUserListVo>> list(@RequestBody SysUserReqVo sysUser) {
        return sysUserService.getUserList(sysUser);
    }

    @PostMapping("/dept/funnel")
    @ApiOperation("部门漏斗")
    public BaseResult<List<DeptIdName>> deptFunnel(@RequestBody SysUserReqVo sysUser) {
        return sysUserService.deptFunnel(sysUser);
    }

    /**
     * 用户列表
     *
     * @param sysUser 查询条件
     * @return #{@link SysUserVo}
     */
    @PostMapping("limit/list")
    @ApiOperation(value = "用户列表", notes = "用户列表,不带分页,带权限")
    public BaseResult<List<SysUserListVo>> limitList(@RequestBody SysUserReqVo sysUser) {
        return sysUserService.getUserLimitList(sysUser);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param userId 主键
     * @return 单条数据
     */
    @GetMapping("detail/{userId}")
    @ApiOperation(value = "查询用户详情")
    public BaseResult<SysUserDetailVo> get(@PathVariable(value = "userId") Long userId) {
        return sysUserService.getUserDetailByUserId(userId);
    }

    /**
     * 新增数据
     *
     * @param userAccount 实体对象
     * @return 新增结果
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增用户", notes = "传入SysUser")
    @SysLog(value = "新增用户", logType = LogEnumType.UPDATE)
    public BaseResult<Object> insert(@Validated({InsertGroup.class}) @RequestBody SysUserAccountUpsertVo userAccount) {
        return sysUserService.insertUser(userAccount);
    }

    /**
     * 查询用户直属主管的直属主管
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 新增结果
     */
    @GetMapping("second/superior/{orgId}/{userId}")
    @ApiOperation(value = "查询用户直属主管的直属主管")
    public BaseResult<Object> selectUserSecondSuperiorByUserId(@PathVariable(value = "orgId") Long orgId, @PathVariable(value = "userId") Long userId) {
        return BaseResult.ofSuccess(userQueryService.selectUserSecondSuperiorByUserId(userId, orgId));
    }

    /**
     * 为用户独立授权菜单
     *
     * @param userId  用户ID
     * @param menuIds 菜单ID列表
     * @return 返回设置结果
     */
    @PostMapping("authMenu/{userId}")
    @ApiOperation(value = "用户独立授权", notes = "传入SysUser")
    public BaseResult<Object> authMenu(@PathVariable(value = "userId") Long userId, @RequestBody List<Long> menuIds) {
        return sysUserService.authMenu(userId, menuIds);
    }

    /**
     * 查询用户所有角色菜单+独立授权菜单
     *
     * @param userId 用户ID
     * @return 返回设置结果
     */
    @GetMapping("all/menu/{userId}")
    @ApiOperation(value = "查询用户所有角色菜单+独立授权菜单", notes = "指定用户id")
    public BaseResult<SysAuthRoleMenuPermissionVo> getAllAuthMenuByUserId(@PathVariable(value = "userId") Long userId) {
        return sysUserService.getAllAuthMenuByUserId(userId);
    }

    /**
     * 修改数据
     *
     * @param upsertVo 实体对象
     * @return 修改结果
     */
    @PostMapping("update")
    @ApiOperation(value = "修改用户", notes = "传入SysUser")
    @SysLog(value = "修改用户", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@Validated({UpdateGroup.class}) @RequestBody SysUserAccountUpsertVo upsertVo) {
        return sysUserService.updateUser(upsertVo.getUser());
    }

    /**
     * 更新用户电子签章
     *
     * @param userId 用户ID
     * @param fileId 签章文件ID
     * @return 修改结果
     */
    @PostMapping("update/electronic/signature/{userId}")
    @ApiOperation(value = "更新用户电子签章", notes = "传入SysUser")
    @SysLog(value = "更新用户电子签章", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateElectronicSignature(@PathVariable("userId") Long userId, @RequestParam("signatureFileId") Long fileId) {
        return sysUserService.updateElectronicSignature(userId, fileId);
    }

    /**
     * 查询用户电子签章
     *
     * @param userId 用户ID
     * @return 修改结果
     */
    @GetMapping("get/electronic/signature/{userId}")
    @ApiOperation(value = "查询用户电子签章", notes = "传入SysUser")
    public BaseResult<String> getElectronicSignature(@PathVariable("userId") Long userId) {
        return BaseResult.ofSuccess(sysUserService.getElectronicSignature(userId));
    }

    /**
     * 批量修改
     *
     * @param reqVo
     * @return
     */
    @PostMapping("update/batch")
    @ApiOperation(value = "批量修改", notes = "批量修改")
    @SysLog(value = "用户信息批量修改", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatch(@RequestBody SysUserBatchUpdateVo reqVo) {
        return sysUserService.updateUserBatch(reqVo);
    }

    /**
     * 用户启用|停用
     *
     * @param reqVo 启用|停用vo
     * @return int
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "批量操作用户|启用或禁用", notes = "syncEmployeeResign仅禁用时生效，默认false")
    @SysLog(value = "批量操作用户|启用或禁用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody SysUserEnableOrDisableReqVo reqVo) {
        return userExpansionService.enableOrDisableWithEmployee(reqVo);
    }

    @PostMapping(value = "checkDisable")
    @ApiOperation(value = "启用禁用校验", notes = "EnableOrDisableReqVo")
    @SysLog(value = "启用禁用校验", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> checkDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return userExpansionService.checkDisable(reqVo);
    }

    /**
     * 批量设为默认组织
     *
     * @param reqVo 入参
     * @return int
     */
    @PostMapping(value = "set/default/org")
    @ApiOperation(value = "设为默认组织", notes = "EnableOrDisableReqVo")
    @SysLog(value = "设为默认组织", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> setDefaultOrg(@Valid @RequestBody UserSetDefaultOrgVo reqVo) {
        return BaseResult.ofSuccess(userExpansionService.setDefaultOrg(reqVo));
    }

    /**
     * 直属主管漏斗：返回符合条件的所有直属主管ID和名称
     */
    @ApiOperation(value = "直属主管漏斗筛选", notes = "返回查询范围内的所有直属主管ID和名称")
    @PostMapping("list/immediate")
    public BaseResult<List<UserIdName>> listImmediateLeader(@RequestBody SysUserReqVo userReqVo) {
        return BaseResult.ofSuccess(sysUserService.listImmediateLeader(userReqVo));
    }

    /**
     * 获取列表页所有分属主管信息
     *
     * @return 列表页面直属主管信息
     */
    @ApiOperation("获取列表页所有分属主管信息")
    @PostMapping("list/branch")
    public BaseResult<List<UserIdName>> listBranchLeader(@RequestBody SysUserReqVo userReqVo) {
        return BaseResult.ofSuccess(sysUserService.listBranchLeader(userReqVo));
    }

    /**
     * 登录后获取用户用户接口，仅限于登录后前端后去当前登录用户信息，其他时候勿用
     *
     * @return SecurityUserInfo 对象信息
     */
    @PostMapping("/current/get")
    public BaseResult<CurrUserInfoRespVo> getUser() {
        return sysUserService.getUser();
    }

    /**
     * 查询当前用户的直属下级
     *
     * @param reqVo 查询参数
     * @return 用户列表
     */
    @PostMapping("list/subordinate")
    @ApiOperation("查询当前用户的直属下级")
    public BaseResult<Page<SysUserVo>> findSubordinate(@RequestBody SysUserReqVo reqVo) {
        return sysUserService.listSubordinate(reqVo);
    }


    /**
     * 销售询价单接收人下拉列表
     *
     * @param sysUser 查询参数
     * @return 用户列表
     */
    @PostMapping("/inquiry/receiver/list")
    @ApiOperation("销售询价单接收人下拉列表")
    public BaseResult<Page<SysUserListVo>> listInquiryReceiver(@RequestBody SysUserReqVo sysUser) {
        return sysUserService.listInquiryReceiver(sysUser);
    }

    @ApiOperation("根据关键字获取用户信息")
    @GetMapping("getByKeyword")
    @SysLog(value = "根据关键字获取用户信息", logType = LogEnumType.QUERY)
    public BaseResult<SysUserVo> getByKeyword(@RequestParam("keyword") String keyword,
                                              @RequestParam(value = "orgId") Long orgId) {
        return BaseResult.ofSuccess(sysUserService.getByKeyword(keyword, orgId));
    }


    /**
     * 修改租户用户密码
     *
     * @param restorePwdVo 实体
     * @return 新增结果
     */
    @PostMapping("resetUserPwd")
    @ApiOperation("修改租户用户密码")
    public BaseResult<Object> resetUserPwd(@Validated @RequestBody SysTenantResetPwdVo restorePwdVo) {
        return sysUserService.resetUserPwd(restorePwdVo);
    }

    /**
     * 岗位漏斗：返回符合条件的所有岗位ID和名称
     */
    @PostMapping("funnel/post")
    @ApiOperation(value = "岗位漏斗筛选", notes = "返回查询范围内的所有岗位ID和名称")
    public BaseResult<List<PostFunnelVo>> postFunnel(@RequestBody SysUserReqVo sysUser) {
        return BaseResult.ofSuccess(sysUserService.selectPostFunnel(sysUser));
    }

    /**
     * 角色漏斗：返回符合条件的所有角色ID和名称
     */
    @PostMapping("funnel/role")
    @ApiOperation(value = "角色漏斗筛选", notes = "返回查询范围内的所有角色ID和名称")
    public BaseResult<List<RoleFunnelVo>> roleFunnel(@RequestBody SysUserReqVo sysUser) {
        return BaseResult.ofSuccess(sysUserService.selectRoleFunnel(sysUser));
    }

    @PostMapping("add")
    @ApiOperation(value = "搜账号-新增用户")
    @SysLog(value = "新增用户-新增用户", logType = LogEnumType.INSERT)
    public BaseResult<Object> add(@RequestBody @Validated SysUserAddReqVo addReqVo) {
        return sysUserService.addUser(addReqVo);
    }

    @PostMapping("importFromTenant/page")
    @ApiOperation(value = "从租户导入用户-源组织用户分页列表")
    @SysLog(value = "从租户导入用户-源组织用户分页列表", logType = LogEnumType.QUERY)
    public BaseResult<Page<UserImportFromTenantPageVo>> importFromTenantPage(@RequestBody UserImportFromTenantPageReqVo reqVo) {
        return sysUserService.pageUserForImportFromTenant(reqVo);
    }

    @PostMapping("importFromTenant")
    @ApiOperation(value = "从租户导入用户-批量导入（异步）")
    @SysLog(value = "从租户导入用户-批量导入", logType = LogEnumType.INSERT)
    public BaseResult<String> importFromTenant(@RequestBody @Validated UserImportFromTenantReqVo reqVo) {
        return userImportFromTenantAsyncService.submitTask(reqVo, sysUserService.getImportOperatorContext());
    }

    @GetMapping("importFromTenant/progress/{taskId}")
    @ApiOperation(value = "从租户导入用户-查询任务进度")
    public BaseResult<UserImportTaskVo> importFromTenantProgress(@PathVariable("taskId") String taskId) {
        UserImportTaskVo task = userImportFromTenantAsyncService.getTask(taskId);
        if (task == null) {
            return BaseResult.ofFail(UserErrorCode.IMPORT_TASK_NOT_EXIST);
        }
        return BaseResult.ofSuccess(task);
    }

    @GetMapping("dept/post/{deptId}")
    @ApiOperation(value = "根据部门查询用户岗位")
    @SysLog(value = "根据部门查询用户岗位", logType = LogEnumType.QUERY)
    public BaseResult<List<SysPost>> deptPost(@PathVariable("deptId") Long deptId) {
        return sysUserService.deptPost(deptId);
    }
}

