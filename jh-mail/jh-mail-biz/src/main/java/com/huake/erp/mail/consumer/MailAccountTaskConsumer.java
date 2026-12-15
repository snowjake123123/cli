package com.huake.erp.mail.consumer;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.mq.processor.MessagePublisher;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.constants.MailConsumerGroupConstants;
import com.huake.erp.mail.constants.MailTopicConstants;
import com.huake.erp.mail.enums.MessageProcessStatusEnum;
import com.huake.erp.mail.folder.MailFolder;
import com.huake.erp.mail.message.FolderRangeMessage;
import com.huake.erp.mail.message.MailAccountTaskMessage;
import com.huake.erp.mail.message.MailBatchUidTaskMessage;
import com.huake.erp.mail.message.MailFolderMessage;
import com.huake.erp.mail.pool.MailConnectionPoolManager;
import com.huake.erp.mail.service.MailAccountAuthStateService;
import com.huake.erp.mail.service.MailAccountAuthStateStagingService;
import com.huake.erp.mail.service.MailAccountInfoService;
import com.huake.erp.mail.util.MessageViewUtil;
import com.huake.erp.model.base.constants.MailCachePrefix;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.mail.MessagingException;
import java.util.ArrayList;
import java.util.List;

import static com.huake.erp.mail.constants.MailCommonConstant.TIME_EXPIRE;

/**
 * 邮件账户任务消费者
 */

@Slf4j
@Service
@RocketMQMessageListener(topic = MailTopicConstants.MAIL_ACCOUNT_TASK_TOPIC, tag = "${rocketmq.push-consumer.namespace}",
        consumerGroup = "${rocketmq.push-consumer.namespace}-" +
                MailConsumerGroupConstants.MAIL_ACCOUNT_TASK_CONSUMER_GROUP,
        maxCachedMessageCount = 20
)
public class MailAccountTaskConsumer implements RocketMQListener {
    @Resource
    private MailConnectionPoolManager mailConnectionPoolManager;

    @Resource
    private MessagePublisher messagePublisher;
    @Resource
    private MailAccountInfoService mailAccountInfoService;
    @Resource
    private MailAccountAuthStateService mailAccountAuthStateService;
    @Resource
    private MailAccountAuthStateStagingService mailAccountAuthStateStagingService;

    @Value("${mail.sync.uid.batch.size:30}")
    private int uidBatchSize;

    @Override
    public ConsumeResult consume(MessageView messageView) {
        MailAccountTaskMessage mailAccountTaskMessage;
        Long accountId = null;

        try {
            // 解析消息
            mailAccountTaskMessage = MessageViewUtil.getBodyObject(messageView, MailAccountTaskMessage.class);
            if (mailAccountTaskMessage == null) {
                log.error("邮件账户任务消息解析失败，消息为空");
                return ConsumeResult.FAILURE;
            }

            accountId = mailAccountTaskMessage.getAccountId();
            if (accountId == 0) {
                log.error("邮件账户任务消息中账户ID为空");
                return ConsumeResult.FAILURE;
            }

            log.info("收到邮件账户任务消息: accountId={}, folderCount={}", accountId, mailAccountTaskMessage.getMailFolderMessages().size());

            return processMailAccountTask(mailAccountTaskMessage);

        } catch (Exception e) {
            log.error("处理邮件账户任务消息失败: accountId={}, error={}", accountId, e.getMessage(), e);
            return ConsumeResult.FAILURE;
        } finally {
            if (accountId != null && accountId > 0) {
                mailAccountAuthStateStagingService.flush(accountId);
            }
        }
    }

    /**
     * 处理邮件账户任务
     */
    private ConsumeResult processMailAccountTask(MailAccountTaskMessage mailAccountTaskMessage) {
        Long accountId = mailAccountTaskMessage.getAccountId();
        if (mailAccountInfoService.getSyncAccountById(accountId) == null) {
            log.info("邮箱账号已禁用或已关闭服务器同步，跳过账户任务: accountId={}", accountId);
            return ConsumeResult.SUCCESS;
        }
        List<MailFolderMessage> mailFolderMessages = mailAccountTaskMessage.getMailFolderMessages();

        if (mailFolderMessages == null || mailFolderMessages.isEmpty()) {
            log.warn("邮件账户任务消息中文件夹列表为空: accountId={}", accountId);
            return ConsumeResult.SUCCESS;
        }

        long totalMailCount = 0;
        List<FolderRangeMessage> sourceFolderRangeMessages = new ArrayList<>();

        // 遍历文件夹,查询服务器上目前最新的uid
        for (MailFolderMessage mailFolderMessage : mailFolderMessages) {
            String folderFullName = mailFolderMessage.getFolderFullName();
            if (folderFullName == null || folderFullName.trim().isEmpty()) {
                log.warn("跳过空文件夹名: accountId={}", accountId);
                continue;
            }

            MailFolder mailFolder = null;
            long lastUid = mailFolderMessage.getLastSyncUid();

            try {
                mailFolder = mailConnectionPoolManager.getMailFolder(accountId, folderFullName);
                if (mailFolder == null) {
                    log.warn("获取到空的邮件文件夹: accountId={}, folder={}", accountId, folderFullName);
                    return ConsumeResult.FAILURE;
                }
                mailAccountAuthStateStagingService.stageSuccess(accountId);
                lastUid = Math.max(mailFolder.getMinUid(), lastUid);

                if (lastUid == -1) {
                    continue;
                }

                long uidValidity = mailFolder.getUIDValidity();

                long uidNext = mailFolder.getUIDNext();

                log.debug("获取文件夹UID信息: accountId={}, folder={}, uidValidity={}, uidNext={}", accountId, folderFullName, uidValidity, uidNext);

                // 验证UID有效性
                if (uidValidity <= 0 || uidNext <= 0) {
                    log.warn("文件夹UID信息无效: accountId={}, folder={}, uidValidity={}, uidNext={}", accountId, folderFullName, uidValidity, uidNext);
                    continue;
                }

                // 存在需要同步的邮件
                if (lastUid < uidNext - 1) {
                    long newUidCount = uidNext - 1 - lastUid;
                    totalMailCount += newUidCount;
                    FolderRangeMessage folderRangeMessage =
                            FolderRangeMessage.builder().folderId(mailFolderMessage.getFolderId()).folderType(mailFolderMessage.getFolderType()).uidValidity(uidValidity).folderFullName(folderFullName)
                                    .startUid(lastUid).endUid(uidNext - 1).isLastUid(true)  // uidNext-1已经是该文件夹的最后一条记录
                                    .build();
                    sourceFolderRangeMessages.add(folderRangeMessage);

                    log.debug("文件夹需要同步邮件: accountId={}, folder={}, count={}", accountId, folderFullName, newUidCount);
                }

            } catch (MessagingException e) {
                log.error("处理文件夹失败: accountId={}, folder={}, error={}", accountId, folderFullName, e.getMessage(), e);
                return ConsumeResult.FAILURE;
            } catch (ServiceException e) {
                if (mailAccountAuthStateService.isAuthenticationFailure(e)) {
                    mailAccountAuthStateStagingService.stageFailure(accountId, e.getMessage());
                    log.warn("邮箱账号认证失败，停止账户任务: accountId={}", accountId);
                }
                //业务异常，不重试
                log.error("获取邮件文件夹发生错误,账号ID:{}，详细信息：{}", accountId, e.getMessage(), e);
                return ConsumeResult.SUCCESS;
            } finally {
                mailConnectionPoolManager.returnConnection(mailFolder, accountId);
            }
        }

        // 生成批量任务消息
        List<MailBatchUidTaskMessage> mailBatchUidTaskMessages = calcUidGroup(mailAccountTaskMessage, sourceFolderRangeMessages);

        // 为所有消息设置初始状态
        setMessageStatusForAllBatches(mailBatchUidTaskMessages);

        log.info("新增了sourceFolderRangeMessages：{}，MailBatchUidTaskMessage：{}", sourceFolderRangeMessages.size(), mailBatchUidTaskMessages.size());

        // 发送批量uid任务消息
        if (!mailBatchUidTaskMessages.isEmpty()) {
            log.info("发送批量UID任务消息: accountId={}, batchCount={}, totalMailCount={}", accountId, mailBatchUidTaskMessages.size(), totalMailCount);
            for (MailBatchUidTaskMessage taskMessage : mailBatchUidTaskMessages) {
                boolean result = messagePublisher.publish(taskMessage, MailTopicConstants.MAIL_BATCH_UID_TASK_TOPIC);
                if (!result) {
                    log.error("发送批量UID任务消息失败: accountId={}, error={消息发送失败}", accountId);
                    return ConsumeResult.FAILURE;
                }
            }
        } else {
            log.info("无需要同步的邮件: accountId={}", accountId);
        }
        return ConsumeResult.SUCCESS;
    }

    /**
     * 计算账户下每个文件夹的分组
     */
    private List<MailBatchUidTaskMessage> calcUidGroup(MailAccountTaskMessage mailAccountTaskMessage, List<FolderRangeMessage> sourceFolderRangeMessages) {
        List<MailBatchUidTaskMessage> mailBatchUidTaskMessages = new ArrayList<>();
        List<FolderRangeMessage> currentBatch = new ArrayList<>();
        long currentBatchSize = 0;
        long accountId = mailAccountTaskMessage.getAccountId();

        for (FolderRangeMessage folderRangeMessage : sourceFolderRangeMessages) {
            String folderFullName = folderRangeMessage.getFolderFullName();
            long startUid = folderRangeMessage.getStartUid();
            long endUid = folderRangeMessage.getEndUid();
            long folderMailCount = endUid - startUid + 1;
            long uidValidity = folderRangeMessage.getUidValidity();
            int folderType = folderRangeMessage.getFolderType();
            long folderId = folderRangeMessage.getFolderId();

            // 如果当前文件夹的邮件数量大于uidBatchSize，需要拆分
            if (folderMailCount > uidBatchSize) {

                //计算拆批次
                int splitBatch = (int) ((folderMailCount + uidBatchSize - 1) / uidBatchSize);
                long batchId = IdWorker.getId();

                //将批次数存入redis方便后续更新同步结果，初始化计数器为最大批数
                String countKey = MailCachePrefix.buildMailSyncBatchCountKey(accountId, folderId, batchId);
                RedisUtil.strSet(countKey, splitBatch, TIME_EXPIRE); // 设置过期时间为24小时

                //将最大UID存入redis，用于后续更新lastSyncUid
                String maxUidKey = MailCachePrefix.buildMailSyncBatchMaxUidKey(accountId, folderId, batchId);
                // 直接存储最大UID，不再使用Hash
                RedisUtil.strSet(maxUidKey, endUid, TIME_EXPIRE);

                // 先处理当前批次
                if (!currentBatch.isEmpty()) {
                    mailBatchUidTaskMessages.add(createBatchMessage(mailAccountTaskMessage, new ArrayList<>(currentBatch)));
                    currentBatch.clear();
                    currentBatchSize = 0;
                }

                // 拆分大文件夹
                long currentStart = startUid;
                while (currentStart <= endUid) {
                    long currentEnd = Math.min(currentStart + uidBatchSize - 1, endUid);

                    FolderRangeMessage splitRange =
                            FolderRangeMessage.builder().folderFullName(folderFullName).startUid(currentStart).endUid(currentEnd).uidValidity(uidValidity).isSplitSync(true).splitBatch(splitBatch)
                                    .batchId(batchId).folderType(folderType).folderId(folderId).isLastUid(currentEnd == endUid && folderRangeMessage.isLastUid()).build();

                    mailBatchUidTaskMessages.add(createBatchMessage(mailAccountTaskMessage, List.of(splitRange)));

                    currentStart = currentEnd + 1;
                }
            } else {
                // 检查是否可以加入当前批次
                if (currentBatchSize + folderMailCount <= uidBatchSize) {
                    currentBatch.add(folderRangeMessage);
                    currentBatchSize += folderMailCount;
                } else {
                    // 当前批次已满，创建新的批次消息
                    if (!currentBatch.isEmpty()) {
                        mailBatchUidTaskMessages.add(createBatchMessage(mailAccountTaskMessage, new ArrayList<>(currentBatch)));
                        currentBatch.clear();
                    }
                    // 开始新的批次
                    currentBatch.add(folderRangeMessage);
                    currentBatchSize = (int) folderMailCount;
                }
            }
        }

        // 处理最后一个批次
        if (!currentBatch.isEmpty()) {
            mailBatchUidTaskMessages.add(createBatchMessage(mailAccountTaskMessage, new ArrayList<>(currentBatch)));
        }

        return mailBatchUidTaskMessages;
    }

    /**
     * 为所有批量任务消息设置初始状态
     *
     * @param mailBatchUidTaskMessages 批量任务消息列表
     * @author 杨海生
     * @since 2025-8-25
     */
    private void setMessageStatusForAllBatches(List<MailBatchUidTaskMessage> mailBatchUidTaskMessages) {
        for (MailBatchUidTaskMessage taskMessage : mailBatchUidTaskMessages) {
            FolderRangeMessage folderRange = taskMessage.getFolderRanges().get(0);
            // 为每个消息设置初始状态为未处理
            String messageStatusKey = MailCachePrefix.buildMailSyncMessageStatusKey(taskMessage.getAccountId(), folderRange.getFolderId(), folderRange.isSplitSync() ? folderRange.getBatchId() : 0L,
                    // 拆分消息使用实际batchId，非拆分消息使用0L
                    folderRange.getStartUid(), folderRange.getEndUid());
            RedisUtil.strSet(messageStatusKey, MessageProcessStatusEnum.PENDING.getCode(), TIME_EXPIRE);

            log.debug("设置消息状态: accountId={}, folderId={}, batchId={}, startUid={}, endUid={}, isSplitSync={}", taskMessage.getAccountId(), folderRange.getFolderId(),
                    folderRange.isSplitSync() ? folderRange.getBatchId() : 0L, folderRange.getStartUid(), folderRange.getEndUid(), folderRange.isSplitSync());
        }
    }

    /**
     * 创建批量UID任务消息
     */
    private MailBatchUidTaskMessage createBatchMessage(MailAccountTaskMessage mailAccountTaskMessage, List<FolderRangeMessage> folderRanges) {
        return MailBatchUidTaskMessage.builder().accountId(mailAccountTaskMessage.getAccountId()).receiveAccount(mailAccountTaskMessage.getReceiveAccount())
                .createTime(mailAccountTaskMessage.getCreateTime()).userId(mailAccountTaskMessage.getUserId()).orgId(mailAccountTaskMessage.getOrgId()).tenantId(mailAccountTaskMessage.getTenantId())
                .folderRanges(folderRanges).build();
    }
}
