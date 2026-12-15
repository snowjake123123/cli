package com.huake.erp.edm.service.impl;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.mail.MailAccount;
import com.huake.erp.edm.entity.EdmEmail;
import com.huake.erp.edm.queue.MailQueue;
import com.huake.erp.edm.redis.RedisListener;
import com.huake.erp.edm.service.EdmEmailCampaignService;
import com.huake.erp.edm.service.EdmEmailSendingService;
import com.huake.erp.edm.service.EdmMailAccountService;
import com.huake.erp.edm.service.EdmMailService;
import com.huake.erp.mail.api.dto.MailSendDto;
import com.huake.erp.mail.api.feign.RemoteMailSendService;
import com.huake.erp.mail.api.feign.RemoteMailSendTraceService;
import com.huake.erp.mail.api.vo.send.MailSendResultDto;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmEmailSending;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.mail.MessagingException;
import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.util.Base64;
import java.util.Date;
import java.util.Objects;

@Slf4j
@Service
public class EdmMailServiceImpl implements EdmMailService {
    public static final String REPLY_TIPS = "<br>邮件已发送|";
    public static final String REPLY_TIPS_ERROR = "<br>邮件发送失败|";
    @Resource
    private EdmEmailSendingService edmEmailSendingService;

    @Resource
    private EdmMailAccountService edmMailAccountService;

    @Resource
    private EdmEmailCampaignService edmEmailCampaignService;

    @Resource
    private RemoteMailSendTraceService remoteMailSendTraceService;

    @Resource
    private RedisTemplate<String, String> redisTemplate;

    @Resource
    private RemoteMailSendService remoteMailSendService;

    @Override
    public void send(EdmEmail mail) {
        // 校验发信体
        if (Objects.isNull(mail)) {
            return;
        }

        // 发信
        int deliveryStatus = 1;
        try {
            sendMsg(mail);
        } catch (MessagingException e) {
            log.error("edm邮件发送失败", e);
            deliveryStatus = 0;
        }

        //发送记录更新为已发送
        Long sendId = mail.getSendId();
        BaseResult<EdmEmailSending> result = edmEmailSendingService.getEdmEmailSendingById(sendId);
        if (!result.isSuccess()) {
            log.warn("EdmEmailSending不存在，id:{}", sendId);
            return;
        }
        EdmEmailSending emailSending = result.getData();
        emailSending.setId(sendId);
        emailSending.setSendTime(new Date());
        emailSending.setSendStatus(1);
        emailSending.setDeliveryStatus(deliveryStatus);
        edmEmailSendingService.updateSendStatus(emailSending);
        //更新任务的最新反馈
        if (deliveryStatus == 1) {
            edmEmailCampaignService.updateLastReply(mail.getCampaignId(), mail.getEmail() + REPLY_TIPS + System.currentTimeMillis(), 1);
        } else {
            edmEmailCampaignService.updateLastReply(mail.getCampaignId(), mail.getEmail() + REPLY_TIPS_ERROR + System.currentTimeMillis(), 1);
        }
        // todo 更新打开状态 点击状态 探针状态
    }


    /**
     * 追加追踪标识
     */
    private String appendTraceFlag(String content, Long sendId) {
        String traceAddress = remoteMailSendTraceService.getTraceAddress().getData();
        if (CharSequenceUtil.isBlank(traceAddress)) {
            return StrUtil.EMPTY;
        }
        String traceFlag = "<br/><img style=\"display: none;\" src=\"" + traceAddress + "edm/mail/trace?mailId=" + sendId + "\"" + " />";
        return content + traceFlag;
    }


    private void sendMsg(EdmEmail mail) throws MessagingException {
        MailAccount mailAccount = edmMailAccountService.getAuth(mail.getSenderId());
        //构建消息发送dto
        String content = "<html><head><meta charset='UTF-8'></head><body>" + appendTraceFlag(mail.getContent(), mail.getSendId()) + "</body></html>";
        MailSendDto edmMailSendDto = MailSendDto.builder()
                .from(mail.getSenderAddress())
                .to(new String[] {mail.getEmail()})
                .replyAddress(mail.getReplyAddress())
                .subject(mail.getSubject())
                .content(content)
                .mailAccount(mailAccount)
                .build();
        BaseResult<MailSendResultDto> result = remoteMailSendService.sendMail(edmMailSendDto);
        if (!result.isSuccess()) {
            log.error("邮件发送失败，发送人：{}，接受人：{}，详细信息：{}", mail.getSenderAddress(), mail.getEmail(), result.getMsg());
        }
    }

    @Override
    public void sendQueue(EdmEmail mail) throws Exception {
        MailQueue.getMailQueue().produce(mail);
    }

    @Override
    public void sendRedisQueue(EdmEmail mail) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(bos);
        oos.writeObject(mail);
        byte[] serializedEmail = bos.toByteArray();
        String base64Email = Base64.getEncoder().encodeToString(serializedEmail);
//        redisTemplate.convertAndSend(RedisListener.REDIS_KEY, base64Email);
        redisTemplate.opsForList().rightPush(RedisListener.REDIS_QUEUE_KEY, base64Email);
    }
}
