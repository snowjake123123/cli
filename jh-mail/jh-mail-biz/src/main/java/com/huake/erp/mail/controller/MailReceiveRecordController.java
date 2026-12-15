package com.huake.erp.mail.controller;

import com.huake.erp.mail.service.MailFlagService;
import com.huake.erp.mail.service.MailInfoService;
import com.huake.erp.mail.service.MailReceiveRecordService;
import com.huake.erp.mail.api.vo.MailMarkVo;
import com.huake.erp.mail.api.vo.MailUserMailFromVo;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 邮件接收记录远程服务控制器
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "receive/record")
@Api(tags = "邮件接收记录远程服务")
public class MailReceiveRecordController {

    @Resource
    private MailReceiveRecordService mailReceiveRecordService;

    @Resource
    private MailFlagService mailFlagService;

    @Resource
    private MailInfoService mailInfoService;

    /**
     * 根据邮件ID查询详情
     *
     * @param mailId 邮件ID
     * @return 邮件详情
     */
    @PostMapping("queryDetailByMailId")
    @ApiOperation(value = "根据邮件ID查询详情")
    public BaseResult<MailDetailVo> queryDetailByMailId(@RequestParam("mailId") Long mailId,
                                                        @RequestParam("dispenseType") Integer dispenseType) {
        MailVo mailVo = MailVo.builder().mailId(mailId).dispenseType(dispenseType).build();
        return BaseResult.ofSuccess(mailReceiveRecordService.queryDetailByMailId(mailVo));
    }

    /**
     * 回收邮件
     *
     * @param receiveMailVos 收件邮件ID列表
     */
    @PostMapping("recycle")
    @ApiOperation(value = "回收邮件")
    public BaseResult<Void> recycle(@RequestBody List<MailVo> receiveMailVos) {
        mailFlagService.recycle(receiveMailVos);
        return BaseResult.ofSuccess();
    }

    /**
     * 批量标记邮件
     *
     * @param markVo 标记信息
     */
    @PostMapping("batchFlagMail")
    @ApiOperation(value = "批量标记邮件")
    public BaseResult<Void> batchFlagMail(@RequestBody MailMarkVo markVo) {
        mailFlagService.batchFlagMail(markVo);
        return BaseResult.ofSuccess();
    }

    /**
     * 根据用户ID列表获取邮件发件人信息
     *
     * @param userIds 用户ID列表
     * @param orgId   组织ID
     * @return 邮件发件人信息列表
     */
    @PostMapping("getMailFromByUserIds")
    @ApiOperation(value = "根据用户ID列表获取邮件发件人信息")
    public BaseResult<List<MailUserMailFromVo>> getMailFromByUserIds(@RequestBody List<Long> userIds,
                                                                     @RequestParam("orgId") Long orgId) {
        return BaseResult.ofSuccess(mailInfoService.getInboxMailFromByUserIds(userIds, orgId));
    }
}
