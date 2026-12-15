package com.huake.erp.mail.controller;

import com.huake.erp.mail.service.MailAddressVerifyRecordService;
import com.huake.erp.mail.service.MailOpsService;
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
 * 邮件操作控制器
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "operation")
@Api(tags = "邮件操作服务")
public class MailOperationController {

    @Resource
    private MailOpsService mailOpsService;

    @Resource
    private MailAddressVerifyRecordService mailAddressVerifyRecordService;

    /**
     * 删除30天以上的邮件地址校验记录
     */
    @IgnoreAuth
    @PostMapping("deleteOver30dayAddress")
    @ApiOperation(value = "删除30天以上的邮件地址校验记录")
    public BaseResult<Void> deleteOver30dayAddress() {
        mailAddressVerifyRecordService.deleteOver30dayAddress();
        return BaseResult.ofSuccess();
    }

    /**
     * 邮件账号巡检任务
     */
    @IgnoreAuth
    @PostMapping("mailInspectionJobHandler")
    @ApiOperation(value = "邮件账号巡检任务")
    public BaseResult<Void> mailInspectionJobHandler() {
        mailOpsService.mailInspectionJobHandler();
        return BaseResult.ofSuccess();
    }

    /**
     * 邮件清理
     */
    @IgnoreAuth
    @PostMapping("cleanMails")
    @ApiOperation(value = "邮件清理")
    public BaseResult<Void> cleanMails() {
        mailOpsService.cleanMails();
        return BaseResult.ofSuccess();
    }

}
