package com.huake.erp.mail.service;

import com.huake.erp.mail.api.dto.MailSendDto;
import com.huake.erp.mail.api.dto.MassSingleShowSendDto;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailSingleShowDetail;
import com.huake.erp.mail.entity.MailSingleShowTask;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.send.MailSendContentVo;
import com.huake.erp.mail.vo.send.MailSendResult;
import com.huake.erp.mail.vo.send.MassSingleShowStatusVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;

/**
 * 邮件发送
 *
 * @author xiaokang
 * @since 2023-02-02
 */
public interface IMailSendService {

    /**
     * 邮件发送
     *
     * @param accountId  邮箱账号id
     * @param mailId     邮件id
     * @param sendMailVo 邮箱信息
     * @return obj
     */
    BaseResult<MailSendResult> prepareSend(Long accountId, Long mailId, MailSendContentVo sendMailVo);


    MailSendResult asyncDoSend(MailInfo mailSendInfo, MailSendContentVo mailContent, MailAccountVo account, SecurityUserInfo userInfo, Boolean recordLog);


    /**
     * 邮件草稿
     *
     * @param accountId  邮箱账号id
     * @param mailId     邮件id
     * @param sendMailVo 邮件内容
     * @return obj
     */
    BaseResult<MailSendResult> draft(Long accountId, Long mailId, MailSendContentVo sendMailVo);


    /**
     * 邮件转发
     *
     * @param accountId   邮箱账号id
     * @param mailBoxType 文件夹类型 1-收件箱 2-发件箱
     * @param mailId      转发邮件id
     * @param mailContent 转发邮件内容
     * @return obj
     */
    BaseResult<MailSendResult> forwardMail(Long accountId, Integer mailBoxType, Long mailId, MailSendContentVo mailContent);


    /**
     * 定时发送邮件
     *
     * @param accountId   邮箱账号id
     * @param mailContent 邮件信息
     * @return obj
     */
    BaseResult<MailSendResult> mailTimedSend(Long accountId, MailSendContentVo mailContent);

    /**
     * 发送草稿邮件
     *
     * @param accountId   邮箱账号id
     * @param draftMailId 邮件草稿id
     * @param mailContent 邮件内容
     * @return obj
     */
    BaseResult<MailSendResult> draftDoSend(Long accountId, Long draftMailId, MailSendContentVo mailContent);

    /**
     * 发送失败的邮件重新发送(用户主动点击重新发送)
     *
     * @param accountId   邮箱账号id
     * @param mailId      邮件id
     * @param mailContent 邮件内容
     * @return obj
     */
    BaseResult<MailSendResult> resend(Long accountId, Long mailId, MailSendContentVo mailContent);

    /**
     * 发送失败的邮件重新发送（后台定时扫描）
     *
     * @param mailSendInfo 发件信息
     * @param account      账号信息
     * @param userInfo     用户信息
     * @return obj
     */
    MailSendResult inspectionRetrySend(MailInfo mailSendInfo, MailSendContentVo mailContent, MailAccountVo account, SecurityUserInfo userInfo);

    /**
     * 发送邮件回执
     *
     * @param accountId 邮箱账号id
     * @param mailId    邮件id
     * @param lang      语言
     * @return #{@link MailSendResult}
     */
    BaseResult<MailSendResult> receipt(Long accountId, Long mailId, String lang);

    /**
     * 发送邮件
     *
     * @param edmMailSendDto 邮件发送dto
     * @return #{@link MailSendResult}
     */
    MailSendResult sendMail(MailSendDto edmMailSendDto);

    /**
     * 群发单显异步发送(由 MQ 消费者触发)
     * <p>
     * 逐收件人单独发送(互不可见)，每个收件人发送完成立即落库明细，记录收件人、发送时间、发送状态、重试次数；
     * 全部完成后更新主记录发送状态。具备失败重试机制。
     *
     * @param dto 异步发送消息体
     */
    void sendMassSingleShowAsync(MassSingleShowSendDto dto);

    /**
     * 查询群发单显发送状态(主状态 + 各收件人明细)
     *
     * @param mailId 主邮件id
     * @return 发送状态
     */
    MassSingleShowStatusVo getMassSingleShowStatus(Long mailId);

    /** 执行一个已由数据库租约领取的群发单显地址。 */
    MailSendResult sendMassSingleShowRecipient(MailSingleShowTask task, MailSingleShowDetail detail);

    /** 根据任务聚合状态刷新群发单显主邮件投影。 */
    void refreshMassSingleShowMain(Long taskId);
}
