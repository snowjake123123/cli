package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.google.common.collect.Lists;
import com.huake.erp.business.api.dto.CrmMailRelationDto;
import com.huake.erp.business.api.message.BusinessMessage;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.procucer.MailSyncProducer;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.model.system.vo.mail.MailFollowedVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 邮件同步任务
 *
 * @author xiaokang
 * @since 2024-01-12
 */
@Slf4j
@Service
public class MailSyncTaskService {

    @Resource
    private IMailClientService mailClientService;

    @Resource
    private MailInfoService mailInfoService;

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    @Resource
    private MailSyncProducer mailSyncProducer;

    @Resource
    private MailCommonCacheService mailCommonCacheService;

    @Resource
    private OutboxService outboxService;

    /**
     * 同步指定文件夹邮件
     *
     * @param accountVo   邮箱账号
     * @param mailFolders 同步文件夹
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncSpecFolderMails(MailAccountVo accountVo, List<MailFolderInfo> mailFolders) {
        Long accountId = accountVo.getAccountId();
        MailAuthInfo authInfo = mailClientService.convertAndCheckMail(accountVo);
        Set<MailFolderInfo> syncFolders = authInfo.convertAndIntersectionFolder(mailFolders);
        if (CollUtil.isEmpty(syncFolders)) {
            log.error("initSyncMailUidTask syncFolders is empty accountId = {}", accountId);
            return;
        }
        //将syncFolders中的lastSyncUid设置为0
        syncFolders.forEach(mailFolderInfo -> mailFolderInfo.setLastSyncUid(-1L));
        // 立即同步邮箱历史邮件
        immediatelySync(accountVo, syncFolders);
    }


    /**
     * 同步所有文件夹邮件
     *
     * @param accountVo 邮箱账号
     */
    public void syncAllFolderMails(MailAccountVo accountVo) {
        Long accountId = accountVo.getAccountId();
        MailAuthInfo authInfo = mailClientService.convertAndCheckMail(accountVo);
        Set<MailFolderInfo> syncFolders = authInfo.convertAndIntersectionFolder(authInfo.getMailFolders());
        if (CollUtil.isEmpty(syncFolders)) {
            log.error("syncAllFolderMails mailFolders is empty accountId = {}", accountId);
            return;
        }
        // 立即同步邮箱历史邮件
        immediatelySync(accountVo, syncFolders);
    }


    /**
     * 立即同步邮箱历史邮件
     *
     * @param accountVo   邮箱账号
     * @param mailFolders 同步文件夹
     */
    private void immediatelySync(MailAccountVo accountVo, Set<MailFolderInfo> mailFolders) {
        Long accountId = accountVo.getAccountId();
        List<SecurityUserInfo> securityUserInfos = mailAccountInfoService.dealMailAccountUser(Lists.newArrayList(accountVo));
        if (CollUtil.isNotEmpty(securityUserInfos)) {
            Set<String> folderNames = mailFolders.stream().map(MailFolderInfo::getFolderName).collect(Collectors.toSet());
            Set<Long> folderIds = mailFolders.stream().map(MailFolderInfo::getFolderId).collect(Collectors.toSet());
            log.info("immediatelySync begin accountId = {} folderNames = {} folderIds = {}", accountId, folderNames, folderIds);
            syncMailAccount(accountVo, mailFolders, securityUserInfos.get(0));
        }
    }


    public void syncMailAccount(MailAccountVo accountVo, Set<MailFolderInfo> mailFolders, SecurityUserInfo user) {
        mailSyncProducer.syncMailAccountInternal(
                accountVo.getAccountId(),
                accountVo.getAccountNo(),
                accountVo.getCreateTime(),
                mailFolders,
                user
        );
    }


    /**
     * 调用邮件同步定时任务
     */
    public void executeMailSyncTask() {
        log.info("邮件同步定时任务 start");
        try {
            // 1、查询所有租户的状态正常的邮箱账号
            List<MailAccountVo> mailAccountVos = mailAccountInfoService.getAllEnableAndSyncAccount();

            // 2、过滤掉支持文件夹监听的邮箱
            // mailAccountVos = mailAccountVos.stream().filter(mailAccountVo -> !mailAccountVo.getSupportWatch()).toList();
            if (CollUtil.isEmpty(mailAccountVos)) {
                return;
            }
            // 3、发送同步邮箱账号消息
            mailAccountVos.forEach(mailAccountVo -> {
                SecurityUserInfo userInfo = new SecurityUserInfo();
                userInfo.setTenantId(mailAccountVo.getTenantId());
                userInfo.setOrgId(mailAccountVo.getOrgId());
                userInfo.setUserId(mailAccountVo.getUserId());
                mailSyncProducer.syncFolderNewMessage(userInfo, mailAccountVo, mailAccountVo.getAllMailFolders());
            });
        } finally {
            log.info("邮件同步定时任务 end");
        }
    }


    /**
     * 保存邮件历史同步信息。
     *
     * @param mailFolder      邮件文件夹
     * @param accountVo       邮件账户
     * @param mailAllFieldVos 邮件详细信息集合，包含邮件的各种字段。
     * @param user            当前操作用户的信息。
     */
    public void saveHistorySyncMails(MailFolderInfo mailFolder, MailAccountVo accountVo, Set<MailAllFieldVo> mailAllFieldVos, SecurityUserInfo user) {
        if (CollUtil.isEmpty(mailAllFieldVos)) {
            return;
        }
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        Long accountId = accountVo.getAccountId();
        String accountNo = accountVo.getAccountNo();
        Long folderId = mailFolder.getFolderId();
        String folderFullName = mailFolder.getFolderFullName();
        Set<String> existUniqueKeySet = mailCommonCacheService.getFolderAllUniqueKey(tenantId, orgId, accountId, mailFolder);
        mailAllFieldVos = mailAllFieldVos.stream().filter(o -> !existUniqueKeySet.contains(o.getUniqueKey())).collect(Collectors.toSet());
        if (CollUtil.isEmpty(mailAllFieldVos)) {
            return;
        }
        try {
            HuakeSecurityContextHolder.setContext(user);
            if (!mailFolder.isSendFolder()) {
                // 保存收件邮件详情
                for (MailAllFieldVo allFieldVo : mailAllFieldVos) {
                    // 邮箱账号创建时间最近30天内的邮件为已读，否则为未读
                    long between = DateUtil.between(accountVo.getCreateTime(), allFieldVo.getSendDate(), DateUnit.DAY);
                    if (between > 30) {
                        allFieldVo.setIsSeen(true);
                    }
                }
            }

            // 保存邮件信息
            List<MailInfo> mailInfos = mailInfoService.saveMailInfos(user, mailAllFieldVos, mailFolder, true);
            log.info("history receiveMail accountId = {} accountNo = {} folderId = {}, folderFullName = {} mailInfos = {}", accountId, accountNo, folderId, folderFullName, CollUtil.size(mailInfos));
            if (!mailFolder.isSendFolder()) {
                // 历史邮件与客户关联
                handleMailCrmRelation(mailAllFieldVos, MailFolderBoxEnum.INBOX.getKey(), orgId, tenantId);
            } else {
                handleMailCrmRelation(mailAllFieldVos, MailFolderBoxEnum.SEND.getKey(), orgId, tenantId);
            }
        } catch (Exception e) {
            log.error("saveHistorySyncMails error accountId = {} accountNo = {} folderId = {}, folderFullName = {}", accountId, accountNo, folderId, folderFullName, e);
            throw e;
        } finally {
            HuakeSecurityContextHolder.clearContext();
        }
    }


    /**
     * 处理邮件与客户关联
     *
     * @param mailAllFieldVos 邮件详情集合
     * @param mailFolderType  邮件文件夹类型
     * @param orgId           组织ID
     * @param tenantId        租户ID
     */
    public void handleMailCrmRelation(Set<MailAllFieldVo> mailAllFieldVos, Integer mailFolderType, Long orgId, Long tenantId) {
        if (CollUtil.isEmpty(mailAllFieldVos)) {
            return;
        }
        Set<String> emailList = new HashSet<>();
        List<MailFollowedVo> mailFollowedVos = new ArrayList<>();
        if (MailFolderBoxEnum.INBOX.getKey().equals(mailFolderType) || MailFolderBoxEnum.JUNK.getKey().equals(mailFolderType)) {
            for (MailAllFieldVo mailAllFieldVo : mailAllFieldVos) {
                String fromAddress = mailAllFieldVo.getFromAddress();
                emailList.add(fromAddress);
                MailFollowedVo mailFollowedVo = new MailFollowedVo();
                mailFollowedVo.setMailId(mailAllFieldVo.getMailId());
                mailFollowedVo.setMail(fromAddress);
                mailFollowedVo.setSubject(mailAllFieldVo.getSubject());
                mailFollowedVo.setType(MailFolderBoxEnum.INBOX.getKey());
                mailFollowedVo.setSendDate(mailAllFieldVo.getSendDate());
                mailFollowedVos.add(mailFollowedVo);
            }
        } else if (MailFolderBoxEnum.SEND.getKey().equals(mailFolderType)) {
            for (MailAllFieldVo mailAllFieldVo : mailAllFieldVos) {
                String receiveAddress = mailAllFieldVo.getReceiveAddress();
                String[] receiveAddressSplit = receiveAddress.split(StringPool.COMMA);
                for (String receiveAddres : receiveAddressSplit) {
                    String formatAddress = MailIdUtil.handleContactAddress(receiveAddres);
                    emailList.add(formatAddress);
                    MailFollowedVo mailFollowedVo = new MailFollowedVo();
                    mailFollowedVo.setMailId(mailAllFieldVo.getMailId());
                    mailFollowedVo.setMail(formatAddress);
                    mailFollowedVo.setSubject(mailAllFieldVo.getSubject());
                    mailFollowedVo.setType(MailFolderBoxEnum.SEND.getKey());
                    mailFollowedVo.setSendDate(mailAllFieldVo.getSendDate());
                    mailFollowedVos.add(mailFollowedVo);
                }
                String ccAddressStr = mailAllFieldVo.getCcAddress();
                if (StringUtils.isNotBlank(ccAddressStr)) {
                    String[] ccAddressSplit = ccAddressStr.split(StringPool.COMMA);
                    for (String ccAddress : ccAddressSplit) {
                        String formatAddress = MailIdUtil.handleContactAddress(ccAddress);
                        emailList.add(formatAddress);
                        MailFollowedVo mailFollowedVo = new MailFollowedVo();
                        mailFollowedVo.setMailId(mailAllFieldVo.getMailId());
                        mailFollowedVo.setMail(formatAddress);
                        mailFollowedVo.setSubject(mailAllFieldVo.getSubject());
                        mailFollowedVo.setType(MailFolderBoxEnum.SEND.getKey());
                        mailFollowedVos.add(mailFollowedVo);
                    }
                }
            }
        }

        CrmMailRelationDto crmMailRelationDto = CrmMailRelationDto.builder()
                .mailFollowedVos(mailFollowedVos)
                .emailList(emailList)
                .orgId(orgId)
                .tenantId(tenantId)
                .build();
        outboxService.sendMessage(crmMailRelationDto, BusinessMessage.deleteFileRelatedByObjIds());
    }

}

