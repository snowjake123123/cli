package com.huake.erp.user.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.ClientTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.user.entity.SysAccount;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.vo.req.SysAccountChangePwdVo;
import com.huake.erp.user.vo.req.SysAccountReqVo;
import com.huake.erp.user.vo.req.SysAccountUpsertVo;
import com.huake.erp.user.vo.req.SysUserAccountUpsertVo;
import com.huake.erp.user.vo.req.SysUserForgetPwdVo;
import com.huake.erp.user.vo.resp.SysAccountRespVo;
import com.huake.erp.user.vo.resp.SysAccountUserRespVo;
import com.huake.erp.user.vo.resp.SysTenantOrgVo;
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
 * 账号管理
 *
 * @author xiaokang
 * @since 2024-08-23
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.ACCOUNT)
@Api(tags = "账号管理")
public class SysAccountController {
    @Resource
    private SysAccountService accountService;

    /**
     * 账号信息列表
     *
     * @param reqVo 查询条件
     * @return #{@link SysAccountRespVo}
     */
    @PostMapping("page")
    @ApiOperation("账号信息列表")
    public BaseResult<Page<SysAccountRespVo>> getPage(@RequestBody SysAccountReqVo reqVo) {
        return BaseResult.ofSuccess(accountService.getPage(reqVo));
    }

    /**
     * 账号信息详情
     *
     * @param accountId 账号id
     * @return #{@link SysAccountRespVo}
     */
    @PostMapping("detail/{accountId}")
    @ApiOperation("账号信息详情")
    public BaseResult<SysAccountRespVo> detail(@PathVariable("accountId") Long accountId) {
        return BaseResult.ofSuccess(accountService.detail(accountId));
    }

    /**
     * 修改数据
     *
     * @param upsertVo 实体对象
     * @return 修改结果
     */
    @PostMapping("update")
    @ApiOperation(value = "修改账号")
    @SysLog(value = "修改账号", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> update(@Validated({UpdateGroup.class}) @RequestBody SysUserAccountUpsertVo upsertVo) {
        SysAccountUpsertVo account = upsertVo.getAccount();
        account.setFileReq(upsertVo.getFileReq());
        return accountService.updateAccount(account);
    }

    /**
     * 修改密码
     *
     * @param pwdVo 修改密码
     * @return int
     */
    @PostMapping("changePwd")
    @ApiOperation(value = "修改密码", notes = "SysAccountChangePwdVo")
    @SysLog(value = "修改密码", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> changePwd(@Validated @RequestBody SysAccountChangePwdVo pwdVo) {
        return accountService.changePwd(pwdVo, ClientTypeEnum.web);
    }

    /**
     * 切换获取用户组织列表
     *
     * @return int
     */
    @GetMapping("switch/org")
    @ApiOperation(value = "切换获取用户组织列表")
    public BaseResult<List<SysTenantOrgVo>> switchOrg() {
        return BaseResult.ofSuccess(accountService.getSwitchOrg());
    }

    @ApiOperation("忘记密码")
    @PostMapping("forget/resetPwd")
    public BaseResult<Integer> forgetPwd(@Valid @RequestBody SysUserForgetPwdVo pwdVo) {
        return accountService.forgetPwd(pwdVo);
    }

    @ApiOperation("获取验证码")
    @GetMapping("forget/getCode")
    public BaseResult<Object> getCode(@RequestParam("userName") String userName, @RequestParam(value = "type", required = false) Integer codeType) {
        return accountService.getCode(userName, codeType);
    }

    @ApiOperation("获取账号的所有租户组织版本")
    @PostMapping("getAllOrg")
    public BaseResult<List<SysTenantOrgVo>> getAllOrg(@RequestParam("accountId") Long accountId) {
        return BaseResult.ofSuccess(accountService.getAllOrg(accountId));
    }

    @ApiOperation("获取用户组织")
    @PostMapping("forget/getOrg")
    public BaseResult<List<SysTenantOrgVo>> getOrg(@RequestParam("userName") String userName) {
        return BaseResult.ofSuccess(accountService.getOrg(userName));
    }

    @ApiOperation("管理员辅助验证")
    @PostMapping("forget/admin/getCode")
    public BaseResult<String> getAdminCode(@RequestParam("tenantName") String tenantName, @RequestParam("userName") String userName,
                                           @RequestParam("orgId") Long orgId, @RequestParam("tenantId") Long tenantId) {
        return accountService.getAdminCode(tenantName, userName, orgId, tenantId);
    }

    @ApiOperation("根据关键字获取用户信息")
    @GetMapping("getByKeyword")
    @SysLog(value = "根据关键字获取用户信息", logType = LogEnumType.QUERY)
    public BaseResult<SysAccount> getByKeyword(@RequestParam("keyword") String keyword,
                                               @RequestParam(value = "orgId") Long orgId) {
        return BaseResult.ofSuccess(accountService.getByKeyword(keyword, orgId));
    }

    @ApiOperation("根据电话邮箱获取账号信息")
    @GetMapping("account/info")
    @SysLog(value = "根据电话邮箱获取账号信息", logType = LogEnumType.QUERY)
    public BaseResult<SysAccountUserRespVo> getAccountUserByKeyword(@RequestParam("keyword") String keyword,
                                                                    @RequestParam(value = "orgId") Long orgId) {
        return BaseResult.ofSuccess(accountService.getAccountUserByKeyword(keyword, orgId, true));
    }

    @ApiOperation("唯一校验")
    @GetMapping("account/check")
    public BaseResult<Object> checkKeyword(@RequestParam(value = "keyword") String keyword,
                                           @RequestParam(value = "type") Integer type) {
        return BaseResult.ofSuccess(accountService.checkKeyword(keyword, type));
    }

    /**
     * 修改用户的推送语言信息
     */
    @PostMapping("update/lang")
    @ApiOperation(value = "PC端修改账户的推送语言信息")
    public BaseResult<Object> updateAccountLang(@RequestParam(value = "lang") String lang) {
        return accountService.updateAccountLang(lang);
    }
}

