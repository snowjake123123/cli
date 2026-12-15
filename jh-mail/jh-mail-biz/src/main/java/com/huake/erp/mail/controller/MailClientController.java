package com.huake.erp.mail.controller;


import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.mail.entity.MailAddressVerifyRecord;
import com.huake.erp.mail.service.IMailClientService;
import com.huake.erp.mail.service.MailAddressVerifyRecordService;
import com.huake.erp.mail.util.PingUtil;
import com.huake.erp.mail.vo.MailAuthTestVo;
import com.huake.erp.mail.api.vo.account.MailAccountTestVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;

/**
 * @author xiaokang
 * @since 2023-01-31
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "client")
@Api(tags = "邮件客户端服务")
public class MailClientController {

    @Resource
    private IMailClientService mailClientService;

    @Resource
    private MailAddressVerifyRecordService mailAddressVerifyRecordService;

    @Resource
    private DiscoveryClient discoveryClient;

    /**
     * 邮箱账号测试
     *
     * @param authTestVo 邮箱账号信息
     * @return 收件箱概览信息
     */
    @PostMapping(value = "ping")
    @ApiOperation(value = "测试邮箱账号")
    @SysLog(value = "邮箱账号测试", logType = LogEnumType.QUERY)
    public BaseResult<MailAccountTestVo> test(@Validated @RequestBody MailAuthTestVo authTestVo) {
        return mailClientService.mailAccountTest(authTestVo);
    }

    /**
     * 邮箱账号测试
     *
     * @param authTestVo 邮箱账号信息
     * @return 收件箱概览信息
     */
    @PostMapping(value = "ping/edm")
    @ApiOperation(value = "测试邮箱账号")
    public BaseResult<MailAccountTestVo> pingEdm(@Validated @RequestBody MailAuthTestVo authTestVo) {
        return mailClientService.mailAccountTest4Edm(authTestVo);
    }

    /**
     * 国外邮箱测试邮箱服务器的连通性
     *
     * @param receiveHost 接收邮箱服务器主机名
     * @param smtpHost    发送邮箱服务器主机名
     * @return 邮箱服务器连通性测试结果
     */
    @PostMapping("testPing")
    public BaseResult<Boolean> testPingOverseas(String receiveHost, String smtpHost) {
        return BaseResult.ofSuccess(PingUtil.ping(receiveHost) && PingUtil.ping(smtpHost));
    }

    /**
     * 检测邮箱地址是否可用
     *
     * @param mails 邮箱账号信息
     * @return 邮箱账号可用信息
     */
    @PostMapping(value = "verify")
    @ApiOperation(value = "检测邮箱地址是否可用")
    public BaseResult<List<MailAddressVerifyRecord>> verify(@Validated @RequestBody Set<String> mails) {
        return BaseResult.ofSuccess(mailAddressVerifyRecordService.verify(mails));
    }

    /**
     * 检测邮箱地址是否可用
     *
     * @return 邮箱账号可用信息
     */
    @PostMapping(value = "verify/test")
    @ApiOperation(value = "【测试专用】检测邮箱地址是否可用")
    public BaseResult<List<MailAddressVerifyRecord>> verifyTest() {
        return BaseResult.ofSuccess(mailAddressVerifyRecordService.verifyTest());
    }

}
