package com.huake.erp.mail.controller;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.mail.enums.MailSyncStatusEnum;
import com.huake.erp.mail.service.MainServiceAvailabilityService;
import com.huake.erp.mail.service.MailReceiveRecordService;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 邮件收件记录表(MailReceiveRecord)表控制层
 *
 * @author sunxk
 * @since 2023-02-13
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "receive")
@Slf4j
@Api(tags = "邮件收件服务")
public class MailReceiveController {

    @Resource
    private MailReceiveRecordService mailReceiveRecordService;

    @Resource
    private MainServiceAvailabilityService mainServiceAvailabilityService;


    /**
     * 查询邮件详情
     *
     * @param accountId 账号id
     * @param folderId  文件夹id
     * @param uid       邮件uid
     * @param mailId    邮件id
     * @return #{@link MailAllFieldVo}
     */
    @GetMapping("{accountId}/uid/{folderId}/{uid}")
    @ApiOperation(value = "查询邮件uid详情")
    public BaseResult<MailAllFieldVo> queryByUId(@PathVariable("accountId") Long accountId,
                                                 @PathVariable("folderId") Long folderId,
                                                 @PathVariable("uid") String uid,
                                                 @RequestParam(value = "mailId", required = false) Long mailId) {
        return mailReceiveRecordService.queryByUId(accountId, folderId, uid, mailId);
    }


    /**
     * 查询邮件详情
     *
     * @param accountId 账号id
     * @param folderId  邮箱文件夹
     * @param messageId 邮件uid
     * @return #{@link MailAllFieldVo}
     */
    @GetMapping("{accountId}/messageId/{mailFolderBox}/{messageId}")
    @ApiOperation(value = "查询邮件messageId详情")
    public BaseResult<MailAllFieldVo> queryByMessageId(@PathVariable("accountId") Long accountId,
                                                       @PathVariable("mailFolderBox") Long folderId,
                                                       @PathVariable("messageId") String messageId) {
        return mailReceiveRecordService.queryByMessageId(accountId, folderId, messageId);
    }


    /**
     * 清空回收箱
     *
     * @return 删除是否成功
     */
    @PostMapping(value = "recycle/empty")
    @ApiOperation(value = "清空回收箱-组织")
    @SysLog(value = "清空回收箱-组织", logType = LogEnumType.DEL)
    public BaseResult<Integer> emptyRecycle() {
        return mailReceiveRecordService.emptyRecycle();
    }


    /**
     * 收件箱全部已读
     *
     * @return 全部已读是否成功
     */
    @PostMapping(value = "read/all")
    @ApiOperation(value = "收件箱全部已读")
    @SysLog(value = "收件箱全部已读", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> readAllMails(@RequestParam(required = false) Long accountId,
                                            @RequestParam Integer inboxType,
                                            @RequestParam(required = false) Long folderId) {
        return BaseResult.ofSuccess(mailReceiveRecordService.readAllMails(accountId, inboxType, folderId));
    }


    /**
     * 清空已删除的邮件 (清空到回收站)
     *
     * @param accountId 账号id
     * @return 删除是否成功
     */
    @PostMapping(value = "empty/deprecated/{accountId}")
    @ApiOperation(value = "清空已删除的邮件 (清空到回收站)")
    @SysLog(value = "清空已删除的邮件 (清空到回收站)", logType = LogEnumType.DEL)
    public BaseResult<Boolean> emptyDeprecated(@PathVariable("accountId") Long accountId) {
        return mailReceiveRecordService.emptyDeprecated(accountId);
    }


    /**
     * 清空垃圾箱邮件 (逻辑删除)
     *
     * @param accountId 账号id
     * @return 删除是否成功
     */
    @PostMapping(value = "empty/junk/{accountId}")
    @ApiOperation(value = "清空垃圾箱邮件 (逻辑删除)")
    @SysLog(value = "清空垃圾箱邮件 (逻辑删除)", logType = LogEnumType.DEL)
    public BaseResult<Boolean> emptyJunk(@PathVariable("accountId") Long accountId) {
        return mailReceiveRecordService.emptyJunk(accountId);
    }


    /**
     * 发起接收邮件请求
     *
     * @return obj
     */
    @GetMapping(value = "request")
    @ApiOperation(value = "发起接收邮件请求", notes = "发起接收邮件请求")
    public BaseResult<Integer> doReceiveRequest() {
        // 手动收件不具备MQ重试能力，主服务不可用时沿用稍后处理状态。
        if (!mainServiceAvailabilityService.isAvailable()) {
            log.warn("主服务不可用，手动收件请求稍后处理");
            return BaseResult.ofSuccess(MailSyncStatusEnum.LAZY_REQUEST.getKey());
        }
        return mailReceiveRecordService.doReceiveFutureMails(SecurityUtil.getUser(), null);
    }


}

