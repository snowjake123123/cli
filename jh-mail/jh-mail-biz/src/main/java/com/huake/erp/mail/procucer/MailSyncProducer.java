package com.huake.erp.mail.procucer;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.common.mq.processor.MessagePublisher;
import com.huake.erp.mail.constants.MailTopicConstants;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.message.MailAccountTaskMessage;
import com.huake.erp.mail.message.MailFolderMessage;
import com.huake.erp.mail.vo.MailSyncBodyVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 邮件服务消息生产者
 *
 * @author xiaokang
 * @since 2025-08-12
 */
@Slf4j
@Service
public class MailSyncProducer {

    /**
     * 纯消息发送器
     */
    @Resource
    private MessagePublisher messagePublisher;


    /**
     * 发送同步文件夹新邮件消息 （适用于新邮件监听同步消息）
     *
     * @param securityUserInfo 安全用户信息
     * @param accountVo        邮箱账号
     * @param folderInfos      邮箱文件夹信息
     */
    public void syncFolderNewMessage(SecurityUserInfo securityUserInfo, MailAccountVo accountVo, List<MailFolderInfo> folderInfos) {
        MailSyncBodyVo mailSyncBody = MailSyncBodyVo.builder()
                .securityUserInfo(securityUserInfo)
                .accountVo(accountVo)
                .folderInfos(folderInfos)
                .build();
        messagePublisher.publish(mailSyncBody, MailTopicConstants.NEW_MAIL_TOPIC);
        log.info("【MQ-投递成功】新邮件消息，accountId={},folderIds={}", accountVo.getAccountId(), folderInfos);
    }


    /**
     * 同步邮箱账号的内部实现方法
     *
     * @param accountId        邮箱账号ID
     * @param receiveAccount   接收账号
     * @param createTime       创建时间
     * @param mailFolders      邮件文件夹集合
     * @param user             用户信息
     */
    public void syncMailAccountInternal(Long accountId, String receiveAccount, Date createTime, Set<MailFolderInfo> mailFolders, SecurityUserInfo user) {
        if (ObjectUtil.isEmpty(accountId)) {
            log.warn("syncMailAccount accountId is empty");
            return;
        }

        if (CollUtil.isEmpty(mailFolders)) {
            log.warn("mailFolders is empty stop sync, accountId = {}", accountId);
            return;
        }


        List<MailFolderMessage> folderMessages = mailFolders.stream()
                .map(folder -> MailFolderMessage.builder()
                        .folderId(folder.getFolderId())
                        .folderFullName(folder.getFolderFullName())
                        .lastSyncUid(folder.getLastSyncUid())
                        .folderType(folder.getFolderType())
                        .build())
                .toList();

        //分发邮件账户
        MailAccountTaskMessage accountTaskMessage = MailAccountTaskMessage.builder()
                .accountId(accountId)
                .receiveAccount(receiveAccount)
                .mailFolderMessages(folderMessages)
                .createTime(createTime)
                .tenantId(user.getTenantId())
                .orgId(user.getOrgId())
                .userId(user.getUserId())
                .build();

        messagePublisher.publish(accountTaskMessage, MailTopicConstants.MAIL_ACCOUNT_TASK_TOPIC);
        log.info("syncMailAccountTask accountId = {}, mailFolderMessages = {}", accountId, folderMessages);
    }


}
