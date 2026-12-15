package com.huake.erp.mail.controller;

import com.huake.erp.mail.api.dto.CountBySendNumDto;
import com.huake.erp.mail.api.dto.SelectMailInfoDto;
import com.huake.erp.mail.api.dto.SendMailCountDto;
import com.huake.erp.mail.api.dto.TotalBySendDto;
import com.huake.erp.mail.api.vo.CountBySendNumVo;
import com.huake.erp.mail.api.vo.SelectMailInfoVo;
import com.huake.erp.mail.api.vo.SendMailCountVo;
import com.huake.erp.mail.service.MailInfoService;
import com.huake.erp.mail.service.MailSendInfoService;
import com.huake.erp.mail.api.vo.MailUserMailFromVo;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 邮件发送信息控制器
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "send/info")
@Api(tags = "邮件发送信息服务")
public class MailSendInfoController {

    @Resource
    private MailSendInfoService mailSendInfoService;

    @Resource
    private MailInfoService mailInfoService;

    /**
     * 根据用户ID列表获取邮件发件人信息（指定时间段）
     *
     * @param reqDto 查询条件
     * @return 邮件发件人信息列表
     */
    @PostMapping("getMailFromByUserIds")
    @ApiOperation(value = "根据用户ID列表获取邮件发件人信息（指定时间段）")
    public BaseResult<List<MailUserMailFromVo>> getMailFromByUserIds(@RequestBody CountBySendNumDto reqDto) {
        return BaseResult.ofSuccess(mailInfoService.getSendMailFromByUserIds(reqDto.getUserIds(), reqDto.getOrgId(), reqDto.getStartDate(), reqDto.getEndDate()));
    }


    /**
     * 发件数量统计
     *
     * @param reqDto 查询条件
     * @return 发件数量统计结果
     */
    @PostMapping("sendMailCount")
    @ApiOperation(value = "发件数量统计")
    public BaseResult<List<SendMailCountVo>> sendMailCount(@RequestBody SendMailCountDto reqDto) {
        return BaseResult.ofSuccess(mailSendInfoService.sendMailCount(reqDto));
    }

    /**
     * 查询邮件信息
     *
     * @param reqDto 查询条件
     * @return 邮件信息列表
     */
    @PostMapping("selectMailInfo")
    @ApiOperation(value = "查询邮件信息")
    public BaseResult<List<SelectMailInfoVo>> selectMailInfo(@RequestBody SelectMailInfoDto reqDto) {
        return BaseResult.ofSuccess(mailSendInfoService.selectMailInfo(reqDto));
    }

    /**
     * 发件数量统计 (供应链报表)
     *
     * @param reqDto 查询条件
     * @return 发件数量统计结果
     */
    @PostMapping("countBySendNum")
    @ApiOperation(value = "发件数量统计 (供应链报表)")
    public BaseResult<List<CountBySendNumVo>> countBySendNum(@RequestBody CountBySendNumDto reqDto) {
        return BaseResult.ofSuccess(mailSendInfoService.countBySendNum(reqDto));
    }

    /**
     * 发件总数统计 (供应链报表)
     *
     * @param reqDto 查询条件
     * @return 发件总数
     */
    @PostMapping("totalBySend")
    @ApiOperation(value = "发件总数统计 (供应链报表)")
    public BaseResult<Long> totalBySend(@RequestBody TotalBySendDto reqDto) {
        return BaseResult.ofSuccess(mailSendInfoService.totalBySend(reqDto));
    }

    /**
     * 发送定时邮件
     *
     * @return 发件总数
     */
    @IgnoreAuth
    @PostMapping("sendTimeMails")
    @ApiOperation(value = "发送定时邮件")
    public BaseResult<Void> sendTimeMails() {
        mailSendInfoService.sendTimeMails();
        return BaseResult.ofSuccess();
    }


}
