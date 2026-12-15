package com.huake.erp.user.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysUserBankAccount;
import com.huake.erp.user.service.SysUserBankAccountService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 用户银行账号
 *
 * @author xiaokang
 * @since 2024-10-26
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.USER + "bank/account/")
@Api(tags = "用户银行账号")
public class SysUserBankAccountController {

    @Resource
    private SysUserBankAccountService userBankAccountService;


    @ApiOperation("查询用户银行账户信息")
    @GetMapping("get/{userId}")
    public BaseResult<List<SysUserBankAccount>> getByUserId(@PathVariable("userId") Long userId) {
        return BaseResult.ofSuccess(userBankAccountService.getByUserIdLimit3(userId));
    }


    @ApiOperation("新增用户银行账户信息")
    @PostMapping("upsert")
    public BaseResult<SysUserBankAccount> getByUserId(@Validated @RequestBody SysUserBankAccount userBankAccount) {
        return BaseResult.ofSuccess(userBankAccountService.saveUserBankAccount(userBankAccount));
    }


}

