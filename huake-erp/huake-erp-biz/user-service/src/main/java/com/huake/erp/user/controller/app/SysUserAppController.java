package com.huake.erp.user.controller.app;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.ClientTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.service.app.SysUserAppService;
import com.huake.erp.user.vo.req.SysAccountChangePwdVo;
import com.huake.erp.user.vo.req.SysMobileUserUpsertVo;
import com.huake.erp.user.vo.req.SysUserReqVo;
import com.huake.erp.user.vo.resp.CurrUserInfoRespVo;
import com.huake.erp.user.vo.resp.SysMobilePersonalDataRespVo;
import com.huake.erp.user.vo.resp.app.SysUserAppListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 移动端系统用户信息控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-29
 */
@Api(tags = "移动端系统用户信息控制层")
@RestController
@RequestMapping(ApiUrlConstant.APP_USER)
public class SysUserAppController {

    @Resource
    private SysUserService userService;

    @Resource
    private SysAccountService accountService;

    @Resource
    private SysUserAppService sysUserAppService;

    /**
     * app端登录后获取用户用户接口，仅限于登录后前端后去当前登录用户信息，其他时候勿用
     *
     * @return CurrUserInfoRespVo 对象信息
     */
    @PostMapping("current/get")
    public BaseResult<CurrUserInfoRespVo> getUser() {
        return userService.getUser();
    }

    /**
     * app获取个人资料
     *
     * @return 个人资料
     */
    @PostMapping("get")
    @ApiOperation(value = "获取个人资料")
    public BaseResult<SysMobilePersonalDataRespVo> getMobilePersonalData() {
        return userService.getMobilePersonalData();
    }

    /**
     * 修改数据
     *
     * @param sysUser 实体对象
     * @return 修改结果
     */
    @PostMapping("update")
    @ApiOperation(value = "保存")
    public BaseResult<Object> updateMobileTerminal(@Validated({UpdateGroup.class})
                                                   @RequestBody SysMobileUserUpsertVo sysUser) {
        return userService.updateMobileTerminal(sysUser);
    }

    /**
     * 修改头像
     *
     * @param userId   用户id
     * @param avatarId 头像id
     * @return 保存结果
     */
    @GetMapping("update/avatar")
    @ApiOperation(value = "修改头像")
    public BaseResult<Object> updateUserAvatar(@RequestParam(value = "userId") Long userId,
                                               @RequestParam(value = "avatarId", required = false) Long avatarId) {
        return accountService.updateUserAvatar(userId, avatarId);
    }

    /**
     * 修改密码
     *
     * @param pwdVo 修改密码
     * @return int
     */
    @PutMapping("changePwd")
    @ApiOperation(value = "修改密码", notes = "SysAccountChangePwdVo")
    @SysLog(value = "修改密码", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> changePwd(@Validated @RequestBody SysAccountChangePwdVo pwdVo) {
        return accountService.changePwd(pwdVo, ClientTypeEnum.mobile);
    }

    /**
     * 校验密码是否正确
     *
     * @param password 密码
     * @return int
     */
    @GetMapping("validPwd")
    @ApiOperation(value = "validPwd")
    public BaseResult<Boolean> validPwd(@RequestParam(name = "password") String password) {
        Long userId = SecurityUtil.getUser().getUserId();
        return userService.validPwd(userId, password);
    }

    /**
     * 用户列表
     *
     * @param userReqVo 查询条件
     * @return #{@link SysUserAppListVo}
     */
    @PostMapping("list")
    @ApiOperation(value = "用户列表", notes = "用户列表,不带分页,不带权限")
    public BaseResult<List<SysUserAppListVo>> list(@RequestBody SysUserReqVo userReqVo) {
        return sysUserAppService.getUserList(userReqVo);
    }

    /**
     * 修改用户的推送语言信息
     */
    @PostMapping("update/lang")
    @ApiOperation(value = "App端修改账户的推送语言信息")
    public BaseResult<Object> updateAccountLang(@RequestParam(value = "lang") String lang) {
        return accountService.updateAccountLang(lang);
    }
}
