package com.huake.erp.mail.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.mail.service.MailContentCidService;
import com.huake.erp.mail.service.MailOpsService;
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
import java.util.Set;

/**
 * 邮件运维服务
 *
 * @author xiaokang
 * @since 2024-04-10
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "ops/")
@Api(tags = "邮件运维服务")
public class MailOpsController {

    @Resource
    private MailOpsService mailOpsService;

    @Resource
    private MailContentCidService mailContentCidService;


    /**
     * 补充指定账户所有文件夹缺失的邮件记录
     *
     * @param accountId 账户ID，路径变量，用于指定需要补充邮件历史的账户。
     * @return 返回一个基础结果对象，如果操作成功，则结果对象标记为成功状态。
     */
    @GetMapping(value = "complement/account/{accountId}/all/folder")
    @ApiOperation(value = "补充指定账户所有文件夹缺失的邮件记录")
    @SysLog(value = "补充指定账户所有文件夹缺失的邮件记录", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> complementHisMails(@PathVariable(value = "accountId") Long accountId) {
        return mailOpsService.complementAllFolderHisMails(accountId);
    }


    /**
     * 补充指定账户指定文件夹缺失的邮件记录
     *
     * @param accountId 账户ID，路径变量，用于指定需要补充邮件历史的账户。
     * @param folderIds 文件夹ID，路径变量，用于指定需要补充邮件历史的文件夹。
     * @return 返回一个基础结果对象，如果操作成功，则结果对象标记为成功状态。
     */
    @GetMapping(value = "complement/account/{accountId}/byFolderIds")
    @ApiOperation(value = "补充指定账户指定文件夹缺失的邮件记录")
    @SysLog(value = "补充指定账户指定文件夹缺失的邮件记录", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> complementHisMailsByFolder(@PathVariable(value = "accountId") Long accountId,
                                                          @RequestParam(value = "folderIds") Set<Long> folderIds) {
        return mailOpsService.complementHisMailsByFolder(accountId, folderIds);
    }


    /**
     * 补充指定账户指定文件夹缺失的指定uid邮件记录。
     *
     * @param accountId 账户ID，路径变量，用于指定需要补充邮件历史的账户。
     * @param folderId  文件夹ID，路径变量，用于指定需要补充邮件历史的文件夹。
     * @param uid       邮件uid
     * @return 返回一个基础结果对象，如果操作成功，则结果对象标记为成功状态。
     */
    @GetMapping(value = "complement/missed/account/{accountId}/folder/{folderId}")
    @ApiOperation(value = "补充指定账户缺失的指定uid邮件记录")
    @SysLog(value = "补充指定账户缺失的指定uid邮件记录", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> complementSingleMail(@PathVariable(value = "accountId") Long accountId,
                                                    @PathVariable("folderId") Long folderId,
                                                    @RequestParam("uid") String uid) {
        return mailOpsService.complementSingleMail(accountId, folderId, uid);
    }


    /**
     * 覆盖指定账号指定文件夹指定时间范围的邮件内容
     *
     * @param accountId 邮箱账号id
     * @param folderId  邮件箱文件夹id
     * @param start     开始时间
     * @param end       结束时间
     */
    @GetMapping(value = "coverMailContent/account/{accountId}/folder/{folderId}")
    @ApiOperation(value = "覆盖指定账号指定文件夹指定时间范围的邮件内容")
    @SysLog(value = "覆盖指定账号指定文件夹指定时间范围的邮件内容", logType = LogEnumType.UPDATE)
    public BaseResult<Object> coverMailContent(@PathVariable(value = "accountId") Long accountId,
                                               @PathVariable(value = "folderId") Long folderId,
                                               @RequestParam(value = "startDate", required = false) String start,
                                               @RequestParam(value = "endDate", required = false) String end) {
        mailContentCidService.coverMailContent(accountId, folderId, start, end);
        return BaseResult.ofSuccess();
    }


    /**
     * 给指定账号指定邮件内容覆盖
     *
     * @param folderId  文件夹id
     * @param accountId 邮箱账号id
     * @param mailId    邮件id
     */
    @GetMapping(value = "coverMailContent/single/account/{accountId}/mail/{mailId}/folder/{folderId}")
    @ApiOperation(value = "给指定账号指定邮件内容覆盖")
    @SysLog(value = "给指定账号指定邮件内容覆盖", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> coverMailContentSingle(@PathVariable(value = "accountId") Long accountId,
                                                      @PathVariable(value = "folderId") Long folderId,
                                                      @PathVariable(value = "mailId") Long mailId) {
        return BaseResult.ofSuccess(mailContentCidService.coverMailContentSingle(accountId, folderId, mailId));
    }


}

