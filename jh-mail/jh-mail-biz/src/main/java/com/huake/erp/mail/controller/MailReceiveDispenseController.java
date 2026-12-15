package com.huake.erp.mail.controller;

import com.huake.erp.mail.service.MailReceiveDispenseService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Set;

/**
 * 邮件收件分发信息 controller
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "receive/dispense")
@Slf4j
@Api(tags = "邮件收件分发信息")
public class MailReceiveDispenseController {

    @Resource
    private MailReceiveDispenseService mailReceiveDispenseService;

    /**
     * 根据邮件地址和分管人删除线索邮件
     *
     * @param emails  邮件地址
     * @param userIds 用户IDs
     * @return 删除结果
     */
    @PostMapping("deleteClueMailsByEmailsAndUserIds")
    @ApiOperation(value = "根据邮件地址和分管人删除线索邮件")
    public BaseResult<Void> deleteClueMailsByEmailsAndUserIds(@RequestParam Set<String> emails, @RequestParam Set<Long> userIds) {
        mailReceiveDispenseService.deleteClueMailsByEmailsAndUserIds(emails, userIds);
        return BaseResult.ofSuccess();
    }

}