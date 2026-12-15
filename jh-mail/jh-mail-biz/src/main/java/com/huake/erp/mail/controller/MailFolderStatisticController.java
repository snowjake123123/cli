package com.huake.erp.mail.controller;


import com.huake.erp.mail.service.MailFolderStatisticService;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.box.MailBoxCountVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 邮箱收件箱|发件箱统计
 *
 * @author xiaokang
 * @since 2024-04-10
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "box/statistic")
@Api(tags = "邮箱收件箱|发件箱统计")
public class MailFolderStatisticController {


    @Resource
    private MailFolderStatisticService mailFolderStatisticService;


    /**
     * 统计邮箱账号服务器各文件夹邮件数量
     *
     * @param orgId 组织id
     */
    @GetMapping("from/server")
    @ApiOperation(value = "统计邮箱账号服务器各文件夹邮件数量")
    public BaseResult<List<MailBoxCountVo>> folderCountFromServer(@RequestParam(name = "orgId", required = false) Long orgId) {
        return BaseResult.ofSuccess(mailFolderStatisticService.folderCountFromServer(orgId));
    }

    /**
     * 统计指定邮箱账号服务器各文件夹邮件数量
     *
     * @param accountId 账号id
     */
    @GetMapping("from/server/single/{accountId}")
    @ApiOperation(value = "统计指定邮箱账号服务器各文件夹邮件数量")
    public BaseResult<MailBoxCountVo> folderCountFromServerSingle(@PathVariable(name = "accountId") Long accountId) {
        return BaseResult.ofSuccess(mailFolderStatisticService.folderCountFromServerSingle(accountId));
    }

    /**
     * 统计邮箱账号数据库各文件夹邮件数量
     *
     * @param orgId 组织id
     */
    @GetMapping("from/db")
    @ApiOperation(value = "统计邮箱账号数据库各文件夹邮件数量")
    public BaseResult<List<MailBoxCountVo>> folderCountFromDb(@RequestParam(name = "orgId", required = false) Long orgId) {
        return BaseResult.ofSuccess(mailFolderStatisticService.folderCountFromDb(orgId));
    }

    /**
     * 统计指定邮箱账号数据库各文件夹邮件数量
     *
     * @param accountId 账号id
     */
    @GetMapping("from/db/single/{accountId}")
    @ApiOperation(value = "统计指定邮箱账号数据库各文件夹邮件数量")
    public BaseResult<MailBoxCountVo> folderCountFromDbSingle(@PathVariable(name = "accountId") Long accountId) {
        return BaseResult.ofSuccess(mailFolderStatisticService.folderCountFromDbSingle(accountId));
    }

    /**
     * 获取问题账户
     *
     * @return 问题账户列表
     */
    @GetMapping("getTroubleAccount")
    @ApiOperation(value = "获取问题账户")
    public BaseResult<List<MailAccountVo>> getTroubleAccount() {
        return BaseResult.ofSuccess(mailFolderStatisticService.getTroubleAccount());
    }

    /**
     * 判断指定账号是否需要巡检
     *
     * @return 问题账户列表
     */
    @GetMapping("getTroubleAccount/{accountId}")
    @ApiOperation(value = "判断指定账号是否需要巡检")
    public BaseResult<List<MailAccountVo>> getTroubleAccountByAccountId(@PathVariable(name = "accountId") Long accountId) {
        return BaseResult.ofSuccess(mailFolderStatisticService.getTroubleAccountByAccountId(accountId));
    }


}
