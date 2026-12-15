package com.huake.erp.mail.consumer;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.constants.MailConsumerGroupConstants;
import com.huake.erp.mail.constants.MailTopicConstants;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.enums.MessageProcessStatusEnum;
import com.huake.erp.mail.message.FolderRangeMessage;
import com.huake.erp.mail.message.MailBatchUidTaskMessage;
import com.huake.erp.mail.pool.MailConnectionPoolManager;
import com.huake.erp.mail.service.MailAccountAuthStateService;
import com.huake.erp.mail.service.MailAccountAuthStateStagingService;
import com.huake.erp.mail.service.MailAccountInfoService;
import com.huake.erp.mail.service.MailFolderInfoService;
import com.huake.erp.mail.service.MailSyncTaskService;
import com.huake.erp.mail.service.MainServiceAvailabilityService;
import com.huake.erp.mail.util.MailParsingJob;
import com.huake.erp.mail.util.MessageViewUtil;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.huake.erp.model.base.constants.MailCachePrefix;
import com.huake.erp.security.model.SecurityUserInfo;
import com.sun.mail.imap.IMAPFolder;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.mail.FetchProfile;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import static com.huake.erp.mail.constants.MailCommonConstant.TIME_EXPIRE;

/**
 * 邮件批量uid同步消费者
 */

@Slf4j
@Service
@RocketMQMessageListener(topic = MailTopicConstants.MAIL_BATCH_UID_TASK_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}",
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + MailConsumerGroupConstants.MAIL_BATCH_UID_TASK_CONSUMER_GROUP,
        consumptionThreadCount = 50, maxCachedMessageCount = 50)
public class MailBatchUidTaskConsumer implements RocketMQListener {

    @Resource
    private MailConnectionPoolManager mailConnectionPoolManager;

    @Resource
    private MailSyncTaskService mailSyncTaskService;

    @Resource
    private MailFolderInfoService mailFolderInfoService;

    @Resource
    private MainServiceAvailabilityService mainServiceAvailabilityService;
    @Resource
    private MailAccountInfoService mailAccountInfoService;
    @Resource
    private MailAccountAuthStateService mailAccountAuthStateService;
    @Resource
    private MailAccountAuthStateStagingService mailAccountAuthStateStagingService;

    @Override
    public ConsumeResult consume(MessageView messageView) {
        if (messageView == null) {
            log.error("接收到空的消息视图，消息系统问题，不需要重试");
            return ConsumeResult.SUCCESS;
        }

        MailBatchUidTaskMessage mailBatchUidTaskMessage;
        Long accountId = null;
        int deliveryAttempt = messageView.getDeliveryAttempt();
        String messageId = messageView.getMessageId().toString();

        try {
            // 解析消息
            mailBatchUidTaskMessage = MessageViewUtil.getBodyObject(messageView, MailBatchUidTaskMessage.class);
            if (mailBatchUidTaskMessage == null) {
                log.error("邮件批量uid同步消息解析失败，消息格式错误，不需要重试，messageId={}", messageId);
                return ConsumeResult.SUCCESS; // 消息格式问题，重试无意义
            }

            accountId = mailBatchUidTaskMessage.getAccountId();
            if (accountId <= 0) {
                log.error("邮件批量uid同步消息中账户ID无效，不需要重试: accountId={}, messageId={}", accountId, messageId);
                return ConsumeResult.SUCCESS; // 数据问题，重试无意义
            }
            if (mailAccountInfoService.getSyncAccountById(accountId) == null) {
                log.info("邮箱账号已禁用或已关闭服务器同步，跳过批量UID任务: accountId={}, messageId={}",
                        accountId, messageId);
                return ConsumeResult.SUCCESS;
            }

            // 验证文件夹范围列表
            List<FolderRangeMessage> folderRanges = mailBatchUidTaskMessage.getFolderRanges();
            if (CollUtil.isEmpty(folderRanges)) {
                log.warn("邮件批量uid同步消息中文件夹范围为空: accountId={}, messageId={}", accountId, messageId);
                return ConsumeResult.SUCCESS; // 空任务视为成功
            }

            log.debug("收到邮件批量uid同步消息: accountId={}, folderCount={}, messageId={}, deliveryAttempt={}", accountId, folderRanges.size(), messageId, deliveryAttempt);

            // 必须在修改消息状态、连接邮箱和保存历史邮件前检查，失败时保留原状态等待MQ重试。
            if (!mainServiceAvailabilityService.isAvailable()) {
                log.warn("主服务不可用，历史邮件同步等待重试，accountId={}, messageId={}", accountId, messageId);
                return ConsumeResult.FAILURE;
            }

            return processMailBatchUidTask(mailBatchUidTaskMessage, messageId, deliveryAttempt);

        } catch (Exception e) {
            // 检查是否是数据相关的异常，如果是则不需要重试
            if (e instanceof IllegalArgumentException || e instanceof NullPointerException) {
                log.error("处理邮件批量uid同步消息失败，数据问题不需要重试: accountId={}, messageId={}, deliveryAttempt = {} error={}",
                        accountId, messageId, e.getMessage(), deliveryAttempt, e);
                return ConsumeResult.SUCCESS;
            }

            log.error("处理邮件批量uid同步消息失败: accountId={}, messageId={}, deliveryAttempt = {}, error={}", accountId, messageId, deliveryAttempt, e.getMessage(), e);
            return ConsumeResult.FAILURE;
        } finally {
            if (accountId != null && accountId > 0) {
                mailAccountAuthStateStagingService.flush(accountId);
            }
        }
    }

    private ConsumeResult processMailBatchUidTask(MailBatchUidTaskMessage mailBatchUidTaskMessage, String messageId, int deliveryAttempt) {
        long accountId = mailBatchUidTaskMessage.getAccountId();
        List<FolderRangeMessage> folderRanges = mailBatchUidTaskMessage.getFolderRanges();

        log.debug("开始处理邮件批量uid同步任务: accountId={}, folderRangeCount={}, messageId={}", accountId, folderRanges.size(), messageId);

        // 消息状态键由第一个范围确定
        FolderRangeMessage firstFolderRange = mailBatchUidTaskMessage.getFolderRanges().get(0);
        String messageStatusKey = buildMessageStatusKey(mailBatchUidTaskMessage, firstFolderRange);
        Integer currentStatus = RedisUtil.strGet(messageStatusKey);

        // 如果Redis中的key不存在，跳过该消息（说明已处理或过期）
        if (currentStatus == null) {
            log.info("消息状态key不存在，跳过处理: accountId={}, folder={}, startUid={}, endUid={},messageId={}",
                    accountId, firstFolderRange.getFolderFullName(), firstFolderRange.getStartUid(), firstFolderRange.getEndUid(), messageId);
            return ConsumeResult.SUCCESS;
        }

        // 消息正在处理中时，让其他投递稍后重试
        if (MessageProcessStatusEnum.isProcessing(currentStatus)) {
            log.debug("检测到消息正在处理中，消费者直接返回: accountId={}, folder={}, startUid={}, endUid={}, status={},messageId={}",
                    accountId, firstFolderRange.getFolderFullName(), firstFolderRange.getStartUid(), firstFolderRange.getEndUid(), currentStatus, messageId);
            return ConsumeResult.FAILURE;
        }

        // 设置状态为处理中
        RedisUtil.strSet(messageStatusKey, MessageProcessStatusEnum.PROCESSING.getCode(), TIME_EXPIRE);
        log.debug("开始处理消息: accountId={}, folder={}, startUid={}, endUid={}, isSplitSync={},messageId={}",
                accountId, firstFolderRange.getFolderFullName(), firstFolderRange.getStartUid(), firstFolderRange.getEndUid(),
                firstFolderRange.isSplitSync(), messageId);


        FolderRangeMessage currentFolderRange = firstFolderRange;
        try {
            for (FolderRangeMessage folderRange : folderRanges) {
                currentFolderRange = folderRange;
                ConsumeResult result = processSingleFolderRange(mailBatchUidTaskMessage, folderRange, messageId);
                if (result == ConsumeResult.SUCCESS) {
                    continue;
                }

                RedisUtil.strSet(messageStatusKey, MessageProcessStatusEnum.PENDING.getCode(), TIME_EXPIRE);
                log.warn("邮件批量UID任务等待重试: accountId={}, folder={}, startUid={}, endUid={}, messageId={}, deliveryAttempt={}",
                        accountId, folderRange.getFolderFullName(), folderRange.getStartUid(), folderRange.getEndUid(), messageId, deliveryAttempt);
                return ConsumeResult.FAILURE;
            }

            // 同一条MQ消息共用一个状态键，所有范围结束后再清理。
            RedisUtil.delete(messageStatusKey);
        } catch (ServiceException e) {
            if (mailAccountAuthStateService.isAuthenticationFailure(e)) {
                mailAccountAuthStateStagingService.stageFailure(accountId, e.getMessage());
                log.warn("邮箱账号认证失败，停止批量UID任务: accountId={}, messageId={}", accountId, messageId);
            }
            // 账号异常，比如被删除了，此时删除状态key
            RedisUtil.delete(messageStatusKey);
            return ConsumeResult.SUCCESS;
        } catch (Exception e) {
            RedisUtil.strSet(messageStatusKey, MessageProcessStatusEnum.PENDING.getCode(), TIME_EXPIRE);
            log.error("邮件批量UID任务异常，等待重试: accountId={}, folder={}, startUid={}, endUid={}, error={}, messageId={}",
                    accountId, currentFolderRange.getFolderFullName(),
                    currentFolderRange.getStartUid(), currentFolderRange.getEndUid(), e.getMessage(), messageId, e);
            return ConsumeResult.FAILURE;
        }

        // 只有拆分消息才需要递减计数器
        if (firstFolderRange.isSplitSync()) {
            decrementSplitSyncCounter(mailBatchUidTaskMessage, firstFolderRange, messageId);
        }
        log.debug("邮件批量uid同步批次处理完成: accountId={}, 批次包含文件夹数={},messageId={}", accountId, folderRanges.size(), messageId);
        return ConsumeResult.SUCCESS;
    }

    /**
     * 构建消息状态键
     *
     * @param mailBatchUidTaskMessage 邮件批量uid同步消息
     * @param folderRange             文件夹范围消息
     * @return 消息状态键
     * @author 杨海生
     * @since 2025-8-25
     */
    private String buildMessageStatusKey(MailBatchUidTaskMessage mailBatchUidTaskMessage, FolderRangeMessage folderRange) {
        return MailCachePrefix.buildMailSyncMessageStatusKey(
                mailBatchUidTaskMessage.getAccountId(),
                folderRange.getFolderId(),
                folderRange.isSplitSync() ? folderRange.getBatchId() : 0L, // 拆分消息使用实际batchId，非拆分消息使用0L
                folderRange.getStartUid(),
                folderRange.getEndUid());
    }

    /**
     * 处理单个文件夹范围
     *
     * @param mailBatchUidTaskMessage 邮件批量uid同步消息
     * @param folderRange             文件夹范围消息
     * @param messageId               消息ID
     * @return 处理结果
     * @author 杨海生
     * @since 2025-8-25
     */
    private ConsumeResult processSingleFolderRange(MailBatchUidTaskMessage mailBatchUidTaskMessage, FolderRangeMessage folderRange, String messageId) throws MessagingException {
        long accountId = mailBatchUidTaskMessage.getAccountId();
        String folderFullName = folderRange.getFolderFullName();
        int startUid = (int) folderRange.getStartUid();
        int endUid = (int) folderRange.getEndUid();
        long initialUidValidity = folderRange.getUidValidity();

        try {
            ConsumeResult result = mailConnectionPoolManager.executeWithMailFolder(accountId, folderFullName, mailFolder -> {
                try {
                    // 验证UID有效性
                    long uidValidity = mailFolder.getUIDValidity();
                    if (uidValidity <= 0L || initialUidValidity <= 0L) {
                        log.warn("UID有效性无效: accountId={}, folder={}, 期望={}, 实际={}, messageId={}",
                                accountId, folderFullName, initialUidValidity, uidValidity, messageId);
                        return ConsumeResult.FAILURE;
                    }
                    if (initialUidValidity != uidValidity) {
                        // 以当前已打开文件夹返回的有效值为准，旧UID范围不能在新一代文件夹上读取。
                        log.warn("UID有效性已变更，跳过过期范围: accountId={}, folder={}, 原UID有效性={}, 当前UID有效性={}, messageId={}",
                                accountId, folderFullName, initialUidValidity, uidValidity, messageId);
                        return ConsumeResult.SUCCESS;
                    }

                    // 获取并处理消息
                    Message[] messages = mailFolder.getMessagesByUID(startUid, endUid);
                    if (ArrayUtil.isEmpty(messages)) {
                        log.debug("指定UID范围内无消息: accountId={}, folder={}, startUid={}, endUid={}, messageId={}",
                                accountId, folderFullName, startUid, endUid, messageId);
                        return ConsumeResult.SUCCESS;
                    }

                    processMessages(mailBatchUidTaskMessage, folderRange, messages, mailFolder.getFolder(), messageId);
                    log.debug("成功处理消息: accountId={}, folder={}, messageCount={}, messageId={}",
                            accountId, folderFullName, messages.length, messageId);

                    // 如果是最后一个UID，更新同步状态
                    if (folderRange.isLastUid() && !folderRange.isSplitSync()) {
                        updateLastSyncUid(folderRange.getFolderId(), endUid, messageId);
                    }

                    return ConsumeResult.SUCCESS;
                } catch (MessagingException e) {
                    log.error("邮件操作异常: accountId={}, folder={}, startUid={}, endUid={}, messageId={}, error={}",
                            accountId, folderFullName, startUid, endUid, messageId, e.getMessage(), e);
                    return ConsumeResult.FAILURE;
                }
            });
            if (result != null) {
                mailAccountAuthStateStagingService.stageSuccess(accountId);
            } else {
                log.warn("未获取到邮件连接: accountId={}, folder={}, messageId={}", accountId, folderFullName, messageId);
            }
            return result;
        } catch (MessagingException e) {
            log.error("邮件连接失败，结束消息消费: accountId={}, folder={}, error={}, startUid={}, endUid={}, messageId={}",
                    accountId, folderFullName, e.getMessage(), startUid, endUid, messageId, e);
            throw e;
        }
    }

    /**
     * 处理邮件消息数组
     *
     * @param mailBatchUidTaskMessage 邮件批量uid同步消息
     * @param folderRange             文件夹范围消息
     * @param messages                邮件消息数组
     * @param folder                  邮件文件夹
     */
    private void processMessages(MailBatchUidTaskMessage mailBatchUidTaskMessage, FolderRangeMessage folderRange,
                                 Message[] messages, Folder folder, String messageId) throws MessagingException {
        long accountId = mailBatchUidTaskMessage.getAccountId();
        String folderFullName = folderRange.getFolderFullName();
        MailAuthInfo authInfo = buildAuthInfo(mailBatchUidTaskMessage, folderRange);
        if (ArrayUtil.isEmpty(messages)) {
            log.debug("没有消息需要处理: accountId={}, folder={},messageId={}", accountId, folderFullName, messageId);
            return;
        }

        log.debug("开始处理邮件消息: accountId={}, folder={}, messageCount={},messageId={}", accountId, folderFullName, messages.length, messageId);

        // 批量读取原文长度和收件时间，避免重建时逐封拉取元数据。
        FetchProfile profile = new FetchProfile();
        profile.add(IMAPFolder.FetchProfileItem.SIZE);
        profile.add(IMAPFolder.FetchProfileItem.INTERNALDATE);
        folder.fetch(messages, profile);
        List<MailAllFieldVo> mailAllFieldVos = MailParsingJob.syncParseMsg(authInfo, folder, Arrays.asList(messages));
        if (CollUtil.isNotEmpty(mailAllFieldVos)) {
            log.debug("邮件消息处理完成: accountId={}, folder={}, 成功={}, 失败={}, 总数={},messageId={}", accountId, folderFullName, mailAllFieldVos.size(), messages.length - mailAllFieldVos.size(),
                    messages.length, messageId);
        }
        MailFolderInfo mailFolderInfo = buildMaiFolderInfo(folderRange);
        MailAccountVo mailAccountVo = buildMailAccountVo(mailBatchUidTaskMessage);
        SecurityUserInfo securityUserInfo = buildSecurityUserInfo(mailBatchUidTaskMessage);
        mailSyncTaskService.saveHistorySyncMails(mailFolderInfo, mailAccountVo, new HashSet<>(mailAllFieldVos), securityUserInfo);
    }

    /**
     * 递减拆分同步计数器
     *
     * @param mailBatchUidTaskMessage 邮件批量uid同步消息
     * @param folderRange             文件夹范围消息
     * @author 杨海生
     * @since 2025-8-25
     */
    private void decrementSplitSyncCounter(MailBatchUidTaskMessage mailBatchUidTaskMessage, FolderRangeMessage folderRange, String messageId) {
        if (!folderRange.isSplitSync()) {
            return;
        }

        String key = MailCachePrefix.buildMailSyncBatchCountKey(mailBatchUidTaskMessage.getAccountId(),
                folderRange.getFolderId(), folderRange.getBatchId());

        if (StrUtil.isNotEmpty(key)) {
            try {
                // 先检查key是否存在，如果不存在则直接结束
                Integer currentCount = RedisUtil.strGet(key);
                if (currentCount == null) {
                    log.debug("拆分同步计数器key不存在，可能已处理完成或过期: accountId={}, folderId={}, batchId={}, key={},messageId={}",
                            mailBatchUidTaskMessage.getAccountId(), folderRange.getFolderId(), folderRange.getBatchId(), key, messageId);
                    return;
                }

                // 使用原子递减操作
                Long newCount = RedisUtil.strDecrement(key);
                int splitBatch = folderRange.getSplitBatch();

                if (newCount > 0) {
                    // 本次任务完成，但还有未完成的批次
                    log.debug("拆分同步批次完成: accountId={}, folderId={}, batchId={}, 剩余批次={}/{},messageId={}",
                            mailBatchUidTaskMessage.getAccountId(), folderRange.getFolderId(), folderRange.getBatchId(),
                            newCount, splitBatch, messageId);
                } else if (newCount == 0) {
                    // 所有批次都已完成，删除key并更新lastSyncUid
                    log.debug("文件夹邮件同步完成: accountId={}, folderId={}, folderName={}, batchId={}, 总批次={},messageId={}",
                            mailBatchUidTaskMessage.getAccountId(), folderRange.getFolderId(), folderRange.getFolderFullName(),
                            folderRange.getBatchId(), splitBatch, messageId);

                    // 删除计数器key，说明所有批次都处理完了
                    RedisUtil.delete(key);
                    log.debug("已删除拆分同步计数器key: {}", key);

                    // 从Redis获取最大UID并更新lastSyncUid
                    updateLastSyncUidFromRedis(mailBatchUidTaskMessage, folderRange, messageId);
                } else {
                    // 计数器小于0，说明出现重复消费或其他异常，删除异常的key
                    log.warn("拆分同步计数异常，删除异常key: accountId={}, folderId={}, batchId={}, 当前计数={}, 预期批次={},messageId={}",
                            mailBatchUidTaskMessage.getAccountId(), folderRange.getFolderId(), folderRange.getBatchId(),
                            newCount, splitBatch, messageId);
                    RedisUtil.delete(key);
                }
            } catch (Exception e) {
                log.error("处理拆分同步计数失败: accountId={}, folderId={}, batchId={}, error={},messageId={}",
                        mailBatchUidTaskMessage.getAccountId(), folderRange.getFolderId(), folderRange.getBatchId(),
                        e.getMessage(), messageId, e);
            }
        }
    }

    private SecurityUserInfo buildSecurityUserInfo(MailBatchUidTaskMessage mailBatchUidTaskMessage) {
        SecurityUserInfo securityUserInfo = new SecurityUserInfo();
        securityUserInfo.setUserId(mailBatchUidTaskMessage.getUserId());
        securityUserInfo.setOrgId(mailBatchUidTaskMessage.getOrgId());
        securityUserInfo.setTenantId(mailBatchUidTaskMessage.getTenantId());
        return securityUserInfo;
    }

    private MailAccountVo buildMailAccountVo(MailBatchUidTaskMessage mailBatchUidTaskMessage) {
        MailAccountVo mailAccountVo = new MailAccountVo();
        mailAccountVo.setAccountId(mailBatchUidTaskMessage.getAccountId());
        mailAccountVo.setTenantId(mailBatchUidTaskMessage.getTenantId());
        mailAccountVo.setOrgId(mailBatchUidTaskMessage.getOrgId());
        mailAccountVo.setAccountNo(mailBatchUidTaskMessage.getReceiveAccount());
        mailAccountVo.setCreateTime(mailBatchUidTaskMessage.getCreateTime());
        return mailAccountVo;
    }

    private MailFolderInfo buildMaiFolderInfo(FolderRangeMessage folderRange) {
        MailFolderInfo mailFolderInfo = new MailFolderInfo();
        mailFolderInfo.setFolderId(folderRange.getFolderId());
        mailFolderInfo.setFolderType(folderRange.getFolderType());
        mailFolderInfo.setFolderFullName(folderRange.getFolderFullName());
        return mailFolderInfo;
    }

    /**
     * 构建邮件授权信息
     *
     * @param mailBatchUidTaskMessage 邮件批量uid同步消息
     * @param folderRange             文件夹范围消息
     * @return 邮件授权信息
     */
    private MailAuthInfo buildAuthInfo(MailBatchUidTaskMessage mailBatchUidTaskMessage, FolderRangeMessage folderRange) {
        MailAuthInfo authInfo = new MailAuthInfo();
        authInfo.setAccountId(mailBatchUidTaskMessage.getAccountId());
        authInfo.setTenantId(mailBatchUidTaskMessage.getTenantId());
        authInfo.setOrgId(mailBatchUidTaskMessage.getOrgId());
        authInfo.setFolderFullName(folderRange.getFolderFullName());
        authInfo.setUser(mailBatchUidTaskMessage.getReceiveAccount());
        authInfo.setFolderId(folderRange.getFolderId());
        authInfo.setFolderType(folderRange.getFolderType());
        return authInfo;
    }

    /**
     * 从Redis获取最大UID并更新lastSyncUid
     * <p>
     * 使用场景：拆分同步的所有批次都完成时调用
     * <p>
     * 核心问题：在拆分同步中，触发更新的消息不一定是携带最大UID的消息
     * 解决方案：在MailAccountTaskConsumer初始化时，将真正的最大UID(uidNext-1)存入Redis Hash
     * <p>
     * 实现逻辑：
     * 1. 构建Redis Hash的key（基于tenantId、orgId、accountId、folderId、batchId）
     * 2. 从Redis Hash中获取最大UID（key=folderFullName, value=maxUid）
     * 3. 调用updateLastSyncUid方法更新数据库
     * 4. 清理Redis缓存，避免内存泄漏
     *
     * @param mailBatchUidTaskMessage 邮件批量uid同步消息
     * @param folderRange             文件夹范围消息
     */
    private void updateLastSyncUidFromRedis(MailBatchUidTaskMessage mailBatchUidTaskMessage, FolderRangeMessage folderRange, String messageId) {
        try {
            String maxUidKey = MailCachePrefix.buildMailSyncBatchMaxUidKey(mailBatchUidTaskMessage.getAccountId(),
                    folderRange.getFolderId(), folderRange.getBatchId());

            // 从Redis获取最大UID（现在直接存储为String）
            Integer maxUid = RedisUtil.strGet(maxUidKey);
            if (maxUid != null) {
                log.debug("从Redis获取到最大UID: accountId={}, folderId={}, batchId={}, maxUid={}, messageId={}",
                        mailBatchUidTaskMessage.getAccountId(), folderRange.getFolderId(), folderRange.getBatchId(),
                        maxUid, messageId);

                updateLastSyncUid(folderRange.getFolderId(), maxUid, messageId);

                // 清理Redis中的最大UID缓存
                RedisUtil.delete(maxUidKey);
                log.debug("已清理Redis最大UID缓存: key={}", maxUidKey);
            } else {
                log.warn("未找到最大UID缓存: accountId={}, folderId={}, batchId={}, key={}, messageId={}", mailBatchUidTaskMessage.getAccountId(), folderRange.getFolderId(), folderRange.getBatchId(),
                        maxUidKey, messageId);
            }
        } catch (Exception e) {
            log.error("从Redis获取最大UID并更新失败: accountId={}, folderId={}, batchId={},messageId={}, error={}", mailBatchUidTaskMessage.getAccountId(), folderRange.getFolderId(),
                    folderRange.getBatchId(),
                    messageId, e.getMessage(), e);
        }
    }

    /**
     * 更新最后同步的UID
     * <p>
     * 使用场景：
     * 1. 单次同步完成时：直接使用当前消息的endUid
     * 2. 拆分同步完成时：使用从Redis获取的真正最大UID
     * <p>
     * 实现逻辑：
     * 1. 直接根据folderId主键更新last_sync_uid字段
     * 2. 根据更新结果判断是否成功
     * <p>
     * 注意：这是两种同步场景的统一更新入口
     *
     * @param folderId 文件夹ID（主键）
     * @param lastUid  最后同步的UID
     */
    private void updateLastSyncUid(Long folderId, int lastUid, String messageId) {
        try {
            log.debug("更新最后同步UID: folderId={}, lastUid={}, messageId={}", folderId, lastUid, messageId);

            // 直接根据folderId主键更新
            int result = mailFolderInfoService.updateSyncInfo(folderId, String.valueOf(lastUid));

            if (result > 0) {
                log.debug("成功更新最后同步UID: folderId={}, lastUid={}, 影响行数={},messageId={}", folderId, lastUid, result, messageId);
            } else {
                log.warn("更新最后同步UID失败，未找到文件夹: folderId={}, lastUid={},messageId={}", folderId, lastUid, messageId);
            }

        } catch (Exception e) {
            log.error("更新最后同步UID失败: folderId={}, lastUid={}, messageId={}, error={}", folderId, lastUid, messageId, e.getMessage(), e);
        }
    }
}
