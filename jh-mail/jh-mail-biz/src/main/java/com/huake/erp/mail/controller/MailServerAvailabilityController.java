package com.huake.erp.mail.controller;

import com.huake.erp.mail.service.MailServerAvailabilityService;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 邮箱服务器可用性控制器
 *
 * @author 杨海生
 * @since 2025-7-28
 */
@Api(tags = "邮箱服务器可用性管理")
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "serverAvailability")
@RequiredArgsConstructor
public class MailServerAvailabilityController {

    private final MailServerAvailabilityService mailServerAvailabilityService;

    @ApiOperation("维护邮箱服务器可用性")
    @PostMapping("mailServerOverseas")
    public BaseResult<Void> mailServerOverseas(@RequestParam("testId") Long testId) {
        mailServerAvailabilityService.mailServer(testId);
        return BaseResult.ofSuccess();
    }

    @ApiOperation("维护邮箱服务器可用性")
    @PostMapping("mailServer")
    @IgnoreAuth
    public BaseResult<Void> mailServer(@RequestParam("enableOverseasTest") Boolean enableOverseasTest) {
        mailServerAvailabilityService.mailServer(enableOverseasTest);
        return BaseResult.ofSuccess();
    }
}
