package com.huake.erp.mail.controller.app;

import com.huake.erp.mail.service.MailReceiveRecordService;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 邮件收件记录控制层
 *
 * @author sunxk
 * @since 2023-02-13
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL_APP + "receive")
@Api(tags = "邮件收件app服务")
public class MailReceiveAppController {

    @Resource
    private MailReceiveRecordService mailReceiveRecordService;


    @GetMapping("detail/{dispenseType}/{mailId}")
    @ApiOperation(value = "查询邮件详情")
    public BaseResult<MailDetailVo> queryByMailId(@PathVariable("dispenseType") Integer dispenseType,
                                                  @PathVariable("mailId") Long mailId) {
        MailVo mailVo = MailVo.builder().dispenseType(dispenseType).mailId(mailId).build();
        return BaseResult.ofSuccess(mailReceiveRecordService.queryDetailByMailId(mailVo));
    }

}

