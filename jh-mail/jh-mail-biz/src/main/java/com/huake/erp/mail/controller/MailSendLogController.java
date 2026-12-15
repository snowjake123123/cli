package com.huake.erp.mail.controller;

import com.huake.erp.mail.service.MailSendLogService;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 邮件发送日志控制器
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "sendLog")
@Api(tags = "邮件发送日志")
public class MailSendLogController {

    @Resource
    private MailSendLogService mailSendLogService;

    /**
     * 巡检并重试发送失败邮件
     *
     * @return 操作结果
     */
    @IgnoreAuth
    @PostMapping("sendFailedInspection")
    @ApiOperation(value = "巡检并重试发送失败邮件")
    public BaseResult<Void> sendFailedInspection() {
        mailSendLogService.sendFailedInspection();
        return BaseResult.ofSuccess();
    }
}
