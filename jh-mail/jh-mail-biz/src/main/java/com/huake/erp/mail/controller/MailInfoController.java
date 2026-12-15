package com.huake.erp.mail.controller;

import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.api.dto.CountByReceivedNumDto;
import com.huake.erp.mail.api.dto.CountByReplyNumDto;
import com.huake.erp.mail.api.dto.MailResponseRateDto;
import com.huake.erp.mail.api.vo.CountByReceivedNumVo;
import com.huake.erp.mail.api.vo.MailResponseRateVo;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.service.MailAccountInfoService;
import com.huake.erp.mail.service.MailInfoService;
import com.huake.erp.mail.service.MailReceiveRecordService;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.security.model.SecurityUserInfo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * 邮件接收信息控制器
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "receive/info")
@Slf4j
@Api(tags = "邮件接收信息服务")
public class MailInfoController {

    @Resource
    private MailInfoService mailInfoService;

    @Resource
    private MailReceiveRecordService receiveRecordService;

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    /**
     * 根据邮件ID检查邮件接收信息
     *
     * @param mailId 邮件ID
     * @return 邮件接收信息
     */
    @GetMapping("checkMailReceiveInfoById/{mailId}")
    @ApiOperation(value = "根据邮件ID检查邮件接收信息")
    public BaseResult<MailDetailVo> checkMailReceiveInfoById(@PathVariable("mailId") Long mailId) {
        return receiveRecordService.checkMailReceiveInfoById(mailId);
    }

    /**
     * 根据发件地址获取接收邮件
     *
     * @param fromAddresses 发件地址集合
     * @return 邮件列表
     */
    @PostMapping("getReceiveMailByFromAddress")
    @ApiOperation(value = "根据发件地址获取接收邮件")
    public BaseResult<List<MailInfo>> getReceiveMailByFromAddress(@RequestBody Set<String> fromAddresses) {
        List<MailInfo> mailList = mailInfoService.getReceiveMailByFromAddress(fromAddresses);
        return BaseResult.ofSuccess(mailList);
    }

    /**
     * 根据邮件ID删除邮件
     *
     * @param mailIds 邮件ID集合
     * @param force   是否强制删除
     */
    @PostMapping("deleteByMailIds")
    @ApiOperation(value = "根据邮件ID删除邮件")
    public BaseResult<Void> deleteByMailIds(@RequestBody Set<Long> mailIds, @RequestParam("force") Boolean force) {
        mailInfoService.deleteByMailIds(mailIds, force);
        return BaseResult.ofSuccess();
    }

    /**
     * 清理垃圾邮件
     */
    @IgnoreAuth
    @PostMapping("cleanJunkMails")
    @ApiOperation(value = "清理垃圾邮件")
    public BaseResult<Void> cleanJunkMails() {
        mailInfoService.cleanJunkMails();
        return BaseResult.ofSuccess();
    }

    /**
     * 收件数量统计
     *
     * @param reqDto 统计请求参数
     * @return 收件数量统计结果
     */
    @PostMapping("countByReceivedNum")
    @ApiOperation(value = "收件数量统计")
    public BaseResult<List<CountByReceivedNumVo>> countByReceivedNum(@RequestBody CountByReceivedNumDto reqDto) {
        List<CountByReceivedNumVo> result = mailAccountInfoService.countByReceivedNum(reqDto);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 邮件回复率统计
     *
     * @param reqDto 统计请求参数
     * @return 邮件回复率统计结果
     */
    @PostMapping("mailResponseRate")
    @ApiOperation(value = "邮件回复率统计 (供应链报表)")
    public BaseResult<List<MailResponseRateVo>> mailResponseRate(@RequestBody MailResponseRateDto reqDto) {
        List<MailResponseRateVo> result = mailAccountInfoService.mailResponseRate(reqDto);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 回复数量统计
     *
     * @param reqDto 统计请求参数
     * @return 回复数量统计结果
     */
    @PostMapping("countByReplyNum")
    @ApiOperation(value = "回复数量统计 (供应链报表)")
    public BaseResult<List<DownListVo>> countByReplyNum(@RequestBody CountByReplyNumDto reqDto) {
        List<DownListVo> result = mailAccountInfoService.countByReplyNum(reqDto);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 处理历史邮件，上传邮件正文到OSS（异步执行）
     * <p>
     * 调用后立即返回，实际处理在后台异步进行，可通过日志查看进度
     *
     * @param batchSize 每批处理数量（可选，默认100）
     * @return 处理已启动的响应
     */
    @PostMapping("migrateHistoryMailsToOss")
    @ApiOperation(value = "处理历史邮件，上传邮件正文到OSS（异步）")
    public BaseResult<String> migrateHistoryMailsToOss(
            @RequestParam(value = "batchSize", required = false) Integer batchSize) {
        SecurityUserInfo user = SecurityUtil.getUser();
        CompletableFuture.runAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                mailInfoService.migrateHistoryMailsToOssAsync(batchSize);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        });
        return BaseResult.ofSuccess("邮件迁移任务已启动，请查看日志了解处理进度");
    }
}
