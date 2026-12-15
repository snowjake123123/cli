package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.transaction.message.OutboxMessageResult;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.api.message.MailMessage;
import com.huake.erp.mail.dao.MailContactsMapper;
import com.huake.erp.mail.entity.MailContacts;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailRecipientsSuggest;
import com.huake.erp.mail.enums.MailAddressEnum;
import com.huake.erp.mail.util.PinyinUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.ResultCode;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 收件邮箱信息-联系人邮箱 服务实现类
 *
 * @author heyangyang
 * @since 2024-03-03
 */
@Slf4j
@Service
public class MailContactsService extends ServiceImpl<MailContactsMapper, MailContacts> {

    private final OutboxService outboxService;

    @Resource
    private MailInfoService mailInfoService;

    public MailContactsService(OutboxService outboxService) {
        this.outboxService = outboxService;
    }

    /**
     * 批量插入
     *
     * @param mailContacts 收件邮箱信息
     */
    public void insertBatch(List<MailContacts> mailContacts) {
        if (CollUtil.isEmpty(mailContacts)) {
            return;
        }
        List<List<MailContacts>> mailContactsList = Lists.partition(mailContacts, NumberConstants.ONE_HUNDRED);
        for (List<MailContacts> contacts : mailContactsList) {
            baseMapper.insertBatch(contacts);
        }
    }

    /**
     * 先删除再保存联系人信息。
     *
     * @param mailInfos 包含邮件信息的列表。每个 MailInfo 对象包含收件人和抄送人邮箱地址。
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteAndSaveContacts(List<MailInfo> mailInfos) {
        if (CollUtil.isEmpty(mailInfos)) {
            log.info("mailInfos is empty, skip deleteAndSaveContacts");
            return;
        }

        Set<Long> mailIds = mailInfos.stream().map(MailInfo::getMailId).collect(Collectors.toSet());
        List<MailContacts> oldContacts = baseMapper.getContactAddressByMailIds(mailIds);
        List<MailContacts> newContacts = buildContacts(mailInfos);

        if (CollUtil.isEmpty(oldContacts) && CollUtil.isEmpty(newContacts)) {
            log.debug("No old or new contacts for mailIds: {}, skip", mailIds);
            return;
        }

        // 以 (mailId, contactType, contactAddress, contactAlias) 为 key 进行比对
        Set<String> oldKeys = oldContacts.stream()
                .map(this::buildContactKey)
                .collect(Collectors.toSet());
        Set<String> newKeys = newContacts.stream()
                .map(this::buildContactKey)
                .collect(Collectors.toSet());

        // 需要删除的：旧记录中存在、新记录中不存在
        List<Long> toDeleteIds = oldContacts.stream()
                .filter(oc -> !newKeys.contains(buildContactKey(oc)))
                .map(MailContacts::getId)
                .toList();

        // 需要新增的：新记录中存在、旧记录中不存在
        List<MailContacts> toInsert = newContacts.stream()
                .filter(nc -> !oldKeys.contains(buildContactKey(nc)))
                .toList();

        boolean hasChange = false;

        if (CollUtil.isNotEmpty(toDeleteIds)) {
            log.debug("Deleting {} contacts for mailIds: {}", toDeleteIds.size(), mailIds);
            baseMapper.deleteByIds(toDeleteIds);
            hasChange = true;
        }

        if (CollUtil.isNotEmpty(toInsert)) {
            log.debug("Inserting {} contacts for mailIds: {}", toInsert.size(), mailIds);
            insertBatch(toInsert);
            hasChange = true;
        }

        if (hasChange) {
            if (CollUtil.isNotEmpty(toInsert)) {
                syncToRecipientSuggest(mailInfos, toInsert);
            }
        } else {
            log.debug("No changes detected for mailIds: {}, skip all db operations", mailIds);
        }
    }

    /**
     * 保存邮件的联系人信息。
     * 该方法将收件人和抄送人信息分别保存到数据库中。
     *
     * @param mailInfos 包含邮件信息的列表。每个 MailInfo 对象包含收件人和抄送人邮箱地址。
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveContacts(List<MailInfo> mailInfos) {
        if (CollUtil.isEmpty(mailInfos)) {
            return;
        }
        List<MailContacts> contacts = buildContacts(mailInfos);
        if (CollUtil.isNotEmpty(contacts)) {
            insertBatch(contacts);
            syncToRecipientSuggest(mailInfos, contacts);
        }
    }

    private List<MailContacts> buildContacts(List<MailInfo> mailInfos) {
        List<MailContacts> contacts = Lists.newArrayList();
        for (MailInfo mailInfo : mailInfos) {
            // 回复地址处理
            if (CharSequenceUtil.isNotBlank(mailInfo.getReplayTo())) {
                for (String replyAddress : mailInfo.getReplayTo().split(StringPool.COMMA)) {
                    if (StringUtils.isBlank(replyAddress)) {
                        continue;
                    }
                    contacts.add(getMailContacts(replyAddress, mailInfo.getMailId(), MailAddressEnum.REPLY.getKey()));
                }
            }
            // 收件人处理
            if (CharSequenceUtil.isNotBlank(mailInfo.getReceiveAddress())) {
                for (String receiveMailId : mailInfo.getReceiveAddress().split(StringPool.COMMA)) {
                    if (StringUtils.isBlank(receiveMailId)) {
                        continue;
                    }
                    contacts.add(getMailContacts(receiveMailId, mailInfo.getMailId(), MailAddressEnum.TO.getKey()));
                }
            }

            // 抄送人处理
            if (CharSequenceUtil.isNotBlank(mailInfo.getCcAddress())) {
                for (String ccAddress : mailInfo.getCcAddress().split(StringPool.COMMA)) {
                    if (StringUtils.isBlank(ccAddress)) {
                        continue;
                    }
                    contacts.add(getMailContacts(ccAddress, mailInfo.getMailId(), MailAddressEnum.CC.getKey()));
                }
            }

            // 密送人处理
            if (CharSequenceUtil.isNotBlank(mailInfo.getBccAddress())) {
                for (String ccAddress : mailInfo.getBccAddress().split(StringPool.COMMA)) {
                    if (StringUtils.isBlank(ccAddress)) {
                        continue;
                    }
                    contacts.add(getMailContacts(ccAddress, mailInfo.getMailId(), MailAddressEnum.BCC.getKey()));
                }
            }

            // 发件人处理
            if (CharSequenceUtil.isNotBlank(mailInfo.getFromAddress())) {
                for (String fromAddress : mailInfo.getFromAddress().split(StringPool.COMMA)) {
                    if (StringUtils.isBlank(fromAddress)) {
                        continue;
                    }
                    contacts.add(getMailContacts(fromAddress, mailInfo.getMailId(), MailAddressEnum.FROM.getKey()));
                }
            }
        }
        return contacts;
    }

    private String buildContactKey(MailContacts contact) {
        String address = contact.getContactAddress();
        String alias = contact.getContactAlias();
        return contact.getMailId() + ":" + contact.getContactType() + ":"
               + (address != null ? address.toLowerCase() : "") + ":"
               + (alias != null ? alias : "");
    }

    /**
     * 同步数据到收件人联想表
     *
     * @param mailInfos   邮件信息列表
     * @param insertBatch 联系人列表
     */
    private void syncToRecipientSuggest(List<MailInfo> mailInfos, List<MailContacts> insertBatch) {
        if (CollUtil.isEmpty(mailInfos) || CollUtil.isEmpty(insertBatch)) {
            return;
        }

        // 建立 mailId -> accountId 的映射
        Map<Long, Long> mailAccountMap = mailInfos.stream()
                .filter(info -> info.getMailId() != null && info.getAccountId() != null)
                .collect(Collectors.toMap(MailInfo::getMailId, MailInfo::getAccountId, (v1, v2) -> v1));

        // 待插入/更新的联想列表
        List<MailRecipientsSuggest> suggestList = new ArrayList<>();
        // 去重Key: accountId + "_" + email
        Set<String> processedKeys = new HashSet<>();

        for (MailContacts contact : insertBatch) {
            Long accountId = mailAccountMap.get(contact.getMailId());
            String email = contact.getContactAddress();

            if (accountId == null || StrUtil.isBlank(email)) {
                continue;
            }

            String key = accountId + "_" + email;
            if (!processedKeys.contains(key)) {
                MailRecipientsSuggest suggest = new MailRecipientsSuggest();
                suggest.setId(IdWorker.getId());
                suggest.setAccountId(accountId);
                suggest.setContactAddress(email);
                suggest.setContactAlias(contact.getContactAlias());

                String alias = contact.getContactAlias();
                if (StrUtil.isNotBlank(alias)) {
                    suggest.setContactAliasPinyin(PinyinUtil.toPinyin(alias));
                    suggest.setContactAliasPinyinFirst(PinyinUtil.toPinyinFirstLetter(alias));
                }
                suggest.setSendDate(LocalDateTime.now());

                suggestList.add(suggest);
                processedKeys.add(key);
            }
        }

        if (CollUtil.isNotEmpty(suggestList)) {
            OutboxMessageResult result = outboxService.sendMessage(suggestList, MailMessage.upsertRecipientSuggestBatch());
            if (!result.isSuccess()) {
                log.error("保存收件人联想Outbox消息失败, errorCode={}, errorMessage={}",
                        result.getErrorCode(), result.getErrorMessage());
                throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
            }
        }
    }

    /**
     * 保存邮箱地址 1-收件人 2-抄送人 3-密送人
     *
     * @param receiveMailId 邮件id
     * @param contactType   1-收件人 2-抄送人 3-密送人
     * @param mailId        邮件id
     * @return 邮箱地址
     */
    private MailContacts getMailContacts(String receiveMailId, Long mailId, int contactType) {
        MailContacts mailContacts = new MailContacts();
        mailContacts.setMailId(mailId);
        mailContacts.setId(IdWorker.getId());
        mailContacts.setContactType(contactType);
        mailContacts.setContactAddress(MailIdUtil.handleContactAddress(receiveMailId));

        String alias = MailIdUtil.handleContactAlias(receiveMailId);
        mailContacts.setContactAlias(alias);

        return mailContacts;
    }

    private Long getAccountIdByMailId(Long mailId) {
        if (mailId == null) {
            return null;
        }
        MailInfo mailInfo = mailInfoService.getById(mailId);
        return mailInfo != null ? mailInfo.getAccountId() : null;
    }


    public void physicsDelMailsByMailIds(Collection<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        baseMapper.physicsDelMailsByMailIds(mailIds);
    }


    /**
     * 根据邮件ID集合获取对应的联系人地址。
     *
     * @param mailIds 邮件ID的集合，用于查询联系人地址。
     * @return 返回一个包含联系人地址的列表。如果输入的邮件ID集合为空，返回一个空列表。
     */
    public List<MailContacts> getContactAddressByMailIds(Set<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getContactAddressByMailIds(mailIds);
    }
}
