package com.huake.erp.mail.controller;


import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.mail.api.dto.MailSendDto;
import com.huake.erp.mail.service.IMailSendService;
import com.huake.erp.mail.service.MailSingleShowTaskService;
import com.huake.erp.mail.service.MailTimedRecordService;
import com.huake.erp.mail.vo.send.MailSendContentVo;
import com.huake.erp.mail.vo.send.MailSendResult;
import com.huake.erp.mail.vo.send.MailTimedVo;
import com.huake.erp.mail.vo.send.MailSingleShowQuotaVo;
import com.huake.erp.mail.vo.send.MassSingleShowStatusVo;
import com.huake.erp.mail.vo.send.MassSingleShowTaskCancelVo;
import com.huake.erp.mail.vo.send.MassSingleShowTaskMutationResultVo;
import com.huake.erp.mail.vo.send.MassSingleShowTaskUpdateVo;
import com.huake.erp.mail.vo.send.MassSingleShowTaskVo;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import javax.annotation.Resource;

/**
 * @author xiaokang
 * @since 2023-01-31
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "send")
@Api(tags = "邮件发送服务")
@Slf4j
public class MailSendController {

    @Resource
    private IMailSendService mailSendService;

    @Resource
    private MailTimedRecordService timedRecordService;

    @Resource
    private MailSingleShowTaskService mailSingleShowTaskService;

    /**
     * 保存草稿邮件
     *
     * @param mailContent 邮件草稿信息
     * @return obj
     */
    @PostMapping("{accountId}/draft")
    @ApiOperation(value = "保存草稿邮件", notes = "保存邮件草稿")
    @SysLog(value = "保存草稿邮件", logType = LogEnumType.INSERT)
    public BaseResult<MailSendResult> draft(@PathVariable("accountId") Long accountId,
                                            @Validated @RequestBody MailSendContentVo mailContent) {
        return mailSendService.draft(accountId, mailContent.getMailId(), mailContent);
    }

    /**
     * 发送草稿邮件
     *
     * @param accountId   邮箱账号id
     * @param draftMailId 邮件草稿id
     * @param mailContent 邮件内容
     * @return obj
     */
    @PostMapping("{accountId}/draft/send/{draftMailId}")
    @ApiOperation(value = "发送草稿邮件", notes = "发送草稿邮件")
    @SysLog(value = "发送草稿邮件", logType = LogEnumType.INSERT)
    public BaseResult<MailSendResult> draftDoSend(@PathVariable("accountId") Long accountId,
                                                  @PathVariable("draftMailId") Long draftMailId,
                                                  @Validated @RequestBody MailSendContentVo mailContent) {
        return mailSendService.draftDoSend(accountId, draftMailId, mailContent);
    }

    /**
     * 发送邮件
     *
     * @param accountId   邮箱账号id
     * @param mailContent 邮件发送信息。可通过 massSendSingleShow 参数启用群发单显模式：
     *                    true 时每个收件人单独发送，仅能在收件人列表中看到自己的地址；
     *                    false 或 null 时保持现有批量发送逻辑
     * @return obj
     */
    @PostMapping(value = "{accountId}/doSend")
    @ApiOperation(value = "发送邮件", notes = "发送邮件，支持群发单显模式。 massSendSingleShow=true 时，每个收件人单独发送，仅能看到自己地址")
    @SysLog(value = "发送邮件", logType = LogEnumType.INSERT)
    public BaseResult<MailSendResult> doSend(@PathVariable("accountId") Long accountId,
                                             @Validated @RequestBody MailSendContentVo mailContent) {
        return mailSendService.prepareSend(accountId, null, mailContent);
    }

    /**
     * 发送邮件已读回执
     *
     * @param accountId 邮箱账号id
     * @param mailId    收件邮件id
     * @param lang      语言
     * @return obj
     */
    @PostMapping(value = "{accountId}/receipt/{mailId}")
    @ApiOperation(value = "发送邮件已读回执", notes = "发送邮件已读回执")
    @SysLog(value = "发送邮件已读回执", logType = LogEnumType.INSERT)
    public BaseResult<MailSendResult> receipt(@PathVariable("accountId") Long accountId,
                                              @PathVariable("mailId") Long mailId,
                                              @RequestParam(value = "lang", defaultValue = "en") String lang) {
        return mailSendService.receipt(accountId, mailId, lang);
    }


    /**
     * 发送失败的邮件重新发送
     *
     * @param mailContent 邮件发送信息
     * @return obj
     */
    @PostMapping(value = "{accountId}/resend/{mailId}")
    @ApiOperation(value = "发送失败的邮件重新发送", notes = "发送失败的邮件重新发送")
    @SysLog(value = "发送失败的邮件重新发送", logType = LogEnumType.INSERT)
    public BaseResult<MailSendResult> resend(@PathVariable("accountId") Long accountId,
                                             @PathVariable("mailId") Long mailId,
                                             @Validated @RequestBody MailSendContentVo mailContent) {
        return mailSendService.resend(accountId, mailId, mailContent);
    }


    /**
     * 定时发送邮件
     *
     * @param mailContent 邮件发送信息
     * @return obj
     */
    @PostMapping("{accountId}/scheduled")
    @ApiOperation(value = "定时发送邮件", notes = "send/scheduled")
    @SysLog(value = "定时发送邮件", logType = LogEnumType.INSERT)
    public BaseResult<MailSendResult> mailTimedSend(@PathVariable("accountId") Long accountId,
                                                    @Validated @RequestBody MailSendContentVo mailContent) {
        return mailSendService.mailTimedSend(accountId, mailContent);
    }


    /**
     * 修改定时邮件发送时间
     *
     * @param timedVo 执行时间
     * @return 新增结果
     */
    @PostMapping(value = "updateExpectSendTime")
    @ApiOperation(value = "修改定时邮件发送时间")
    @SysLog(value = "修改定时邮件发送时间", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateExpectSendTime(@Validated @RequestBody MailTimedVo timedVo) {
        return timedRecordService.updateExpectSendTime(timedVo);
    }


    /**
     * 邮件转发
     *
     * @param accountId   邮箱账号id
     * @param mailBoxType 文件夹类型 1-收件箱 2-发件箱
     * @param mailId      转发邮件id
     * @param mailContent 转发邮件内容
     */
    @PostMapping("{accountId}/forward/{mailBoxType}")
    @ApiOperation(value = "邮件转发", notes = "邮件转发 支持群发")
    @SysLog(value = "邮件转发", logType = LogEnumType.INSERT)
    public BaseResult<MailSendResult> forwardMail(@PathVariable("accountId") Long accountId,
                                                  @PathVariable("mailBoxType") Integer mailBoxType,
                                                  @RequestParam("mailId") Long mailId,
                                                  @Validated @RequestBody MailSendContentVo mailContent) {
        return mailSendService.forwardMail(accountId, mailBoxType, mailId, mailContent);
    }


    /**
     * 直接发送邮件接口
     *
     * @param edmMailSendDto 直接邮件发送请求DTO
     * @return 发送结果
     */
    @IgnoreAuth
    @PostMapping("sendMail")
    @ApiOperation(value = "内部直接发送邮件（不支持群发单显）")
    public BaseResult<MailSendResult> directSend(
            @RequestBody MailSendDto edmMailSendDto) {
        log.info("发送邮件请求: from={}", edmMailSendDto.getMailAccount().getFrom());
        return BaseResult.ofSuccess(mailSendService.sendMail(edmMailSendDto));
    }

    /**
     * 查询群发单显发送状态
     * <p>
     * 群发单显邮件异步发送后，通过本接口查询主发送状态及各收件人发送明细
     * (收件人、发送时间、发送状态、重试次数)。
     *
     * @param mailId 主邮件id
     * @return 发送状态
     */
    @GetMapping("massSingleShow/status/{mailId}")
    @ApiOperation(value = "查询群发单显发送状态", notes = "返回主发送状态与各收件人发送明细")
    public BaseResult<MassSingleShowStatusVo> massSingleShowStatus(@PathVariable("mailId") Long mailId) {
        return BaseResult.ofSuccess(mailSendService.getMassSingleShowStatus(mailId));
    }

    @GetMapping("{accountId}/massSingleShow/quota")
    @ApiOperation(value = "查询邮箱账号群发单显额度")
    public BaseResult<MailSingleShowQuotaVo> massSingleShowQuota(
            @PathVariable("accountId") Long accountId,
            @RequestParam(value = "quotaDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate quotaDate) {
        return BaseResult.ofSuccess(mailSingleShowTaskService.queryQuota(accountId, quotaDate));
    }

    @GetMapping("massSingleShow/tasks/{taskId}")
    @ApiOperation(value = "查询群发单显任务")
    public BaseResult<MassSingleShowTaskVo> massSingleShowTask(@PathVariable("taskId") Long taskId) {
        return BaseResult.ofSuccess(mailSingleShowTaskService.getTask(taskId));
    }

    @PatchMapping("massSingleShow/tasks/{taskId}")
    @ApiOperation(value = "修改未开始的群发单显定时任务")
    @SysLog(value = "修改群发单显定时任务", logType = LogEnumType.UPDATE)
    public BaseResult<MassSingleShowTaskMutationResultVo> updateMassSingleShowTask(
            @PathVariable("taskId") Long taskId,
            @Validated @RequestBody MassSingleShowTaskUpdateVo request) {
        return BaseResult.ofSuccess(mailSingleShowTaskService.updateTask(taskId, request));
    }

    @PostMapping("massSingleShow/tasks/{taskId}/cancel")
    @ApiOperation(value = "取消未开始的群发单显定时任务")
    @SysLog(value = "取消群发单显定时任务", logType = LogEnumType.UPDATE)
    public BaseResult<MassSingleShowTaskMutationResultVo> cancelMassSingleShowTask(
            @PathVariable("taskId") Long taskId,
            @Validated @RequestBody MassSingleShowTaskCancelVo request) {
        return BaseResult.ofSuccess(mailSingleShowTaskService.cancelTask(taskId, request));
    }
}
