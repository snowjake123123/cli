package com.huake.erp.mail.controller;


import com.huake.erp.mail.service.MailSendTraceService;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

/**
 * @author xiaokang
 * @since 2023-01-31
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "trace")
@Api(tags = "邮件trace")
public class MailSendTraceController {

    @Resource
    private MailSendTraceService mailSendTraceService;


    /**
     * 保存邮件追踪记录
     *
     * @param mailId 邮件的唯一标识符
     */
    @IgnoreAuth
    @GetMapping("")
    @ApiOperation(value = "保存邮件追踪记录")
    public void traceRecord(@RequestParam("mailId") Long mailId, HttpServletRequest request) {
        mailSendTraceService.traceRecord(mailId, request);
    }

    /**
     * 获取邮件追踪地址
     */
    @IgnoreAuth
    @GetMapping("getTraceAddress")
    @ApiOperation(value = "获取邮件追踪地址")
    public BaseResult<String> getTraceAddress() {
        return BaseResult.ofSuccess(mailSendTraceService.getTraceAddress());
    }


}
