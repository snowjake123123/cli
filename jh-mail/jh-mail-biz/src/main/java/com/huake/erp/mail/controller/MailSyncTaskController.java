package com.huake.erp.mail.controller;

import com.huake.erp.mail.service.MailSyncTaskService;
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
 * 邮件同步任务控制器
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "syncTask")
@Api(tags = "邮件同步任务")
public class MailSyncTaskController {

    @Resource
    private MailSyncTaskService mailSyncTaskService;

    /**
     * 调用邮件同步定时任务
     *
     * @return 操作结果
     */
    @IgnoreAuth
    @PostMapping("executeMailSyncTask")
    @ApiOperation(value = "调用邮件同步定时任务")
    public BaseResult<Void> executeMailSyncTask() {
        mailSyncTaskService.executeMailSyncTask();
        return BaseResult.ofSuccess();
    }
}
