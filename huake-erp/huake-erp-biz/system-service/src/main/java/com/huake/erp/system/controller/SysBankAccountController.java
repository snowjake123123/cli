package com.huake.erp.system.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.vo.req.SysBankAccountReqVo;
import com.huake.erp.model.system.vo.req.SysBankAccountVo;
import com.huake.erp.model.system.vo.resp.SysBankAccountPageVo;
import com.huake.erp.system.service.SysBankAccountService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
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
 * 银行账户信息表(SysBankAccount)表控制层
 *
 * @author kimi
 * @since 2022-11-15
 */
@RestController
@RequestMapping(value = {ApiUrlConstant.SYSTEM + "bankAccount", "/common/bankAccount"})
@Api(tags = {"银行账户管理"})
public class SysBankAccountController {
    /**
     * 服务对象
     */
    @Resource
    private SysBankAccountService sysBankAccountService;

    /**
     * 业务伙伴银行账户列表查询
     *
     * @param bankAccountReqVo 筛选条件
     * @return 查询结果
     */
    @ApiOperation(value = "业务伙伴银行账户列表查询", notes = "bankAccountList")
    @PostMapping("/bp/list")
    public BaseResult<List<SysBankAccountPageVo>> getBpBankAccountList(
            @Valid @RequestBody SysBankAccountReqVo bankAccountReqVo) {
        return sysBankAccountService.getBpBankAccountList(bankAccountReqVo);
    }

    /**
     * 根据模块id批量删除数据
     *
     * @param moduleIdList 模块id集合
     * @return 是否成功
     */
    @PostMapping("deleteByModuleIdList")
    @SysLog(value = "根据模块id批量删除数据", logType = LogEnumType.DEL)
    @ApiOperation(value = "根据模块id批量删除数据", notes = "moduleIdList")
    public BaseResult<List<Integer>> deleteByModuleIdList(@RequestBody List<Long> moduleIdList) {
        return sysBankAccountService.deleteByModuleIdList(moduleIdList);
    }

    /**
     * 分页查询
     *
     * @param bankAccountReqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "page")
    @ApiOperation(value = "银行账号分页查询", notes = "pageNum|pageSize")
    public BaseResult<Page<SysBankAccountPageVo>> queryByPage(@Valid
                                                              @RequestBody SysBankAccountReqVo bankAccountReqVo) {
        return sysBankAccountService.queryPage(bankAccountReqVo);
    }

    /**
     * 列表查询
     *
     * @param bankAccountReqVo 筛选条件
     * @return 查询结果
     */
    @ApiOperation(value = "银行账户列表查询", notes = "bankAccountList")
    @PostMapping("list")
    public BaseResult<List<SysBankAccountPageVo>> getBankAccountList(
            @Valid @RequestBody SysBankAccountReqVo bankAccountReqVo) {
        return sysBankAccountService.queryList(bankAccountReqVo);
    }

    /**
     * 查询单条银行账户
     *
     * @param bankAccountId 银行账户id
     * @return 查询结果
     */
    @ApiOperation(value = "查询单条银行账户", notes = "bankAccountId")
    @GetMapping("detail/{bankAccountId}")
    public BaseResult<SysBankAccountPageVo> getBankAccountById(
            @PathVariable("bankAccountId") Long bankAccountId) {
        return sysBankAccountService.getBankAccountById(bankAccountId);
    }


    /**
     * 新增数据
     *
     * @param bankAccountVo 实体
     * @return 是否成功
     */
    @PostMapping(value = "insert")
    @ApiOperation(value = "新增银行账号", notes = "bankAccountVo")
    @SysLog(value = "新增银行账号", logType = LogEnumType.INSERT)
    public BaseResult<Integer> add(@Validated({InsertGroup.class}) @RequestBody SysBankAccountVo bankAccountVo) {
        return sysBankAccountService.insert(bankAccountVo);
    }

    /**
     * 编辑数据
     *
     * @param bankAccountVo 实体
     * @return 编辑结果
     */
    @PostMapping(value = "update")
    @ApiOperation(value = "修改银行账号", notes = "bankAccountVo")
    @SysLog(value = "修改银行账号", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> edit(
            @Validated({UpdateGroup.class})
            @RequestBody SysBankAccountVo bankAccountVo) {
        return sysBankAccountService.update(bankAccountVo);
    }

    /**
     * 批量删除数据
     *
     * @param idList 主键集合
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "批量删除银行账号", notes = "idList")
    @SysLog(value = "批量删除银行账号", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteById(@RequestBody List<Long> idList) {
        return sysBankAccountService.deleteBankAccount(idList);
    }


    /**
     * 启用和禁用
     *
     * @param reqVo 启用禁用视图
     * @return 操作是否成功
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "启用或禁用", notes = "idList")
    @SysLog(value = "启用或禁用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(
            @Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return sysBankAccountService.enableOrDisable(reqVo);
    }

    /**
     * 根据银行卡号校验该组织下是否有相同卡号的账户信息
     *
     * @param bankAccount 银行卡号
     * @return 操作是否成功
     */
    @PostMapping("/check/bankAccount")
    @ApiOperation("根据银行卡号校验该组织下是否有相同卡号的账户信息")
    public BaseResult<Boolean> checkBankAccount(@RequestParam("bankAccount") String bankAccount,
                                                @RequestParam("type") String type) {
        return sysBankAccountService.checkBankAccount(bankAccount, type);
    }

}

