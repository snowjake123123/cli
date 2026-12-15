package com.huake.erp.mail.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Tuple;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.mail.MailAccount;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.api.enums.MailSmtpSslEnum;
import com.huake.erp.mail.error.AdminErrorCode;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.folder.MailFolder;
import com.huake.erp.mail.service.IMailClientService;
import com.huake.erp.mail.util.MailParsingUtil;
import com.huake.erp.mail.util.MailSessionUtil;
import com.huake.erp.mail.util.SmtpConnectionUtil;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.mail.vo.MailAuthTestVo;
import com.huake.erp.mail.api.vo.account.MailAccountTestVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.box.MailFolderCountVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.huake.erp.mail.vo.send.MailSendSimpleVo;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.mail.Folder;
import javax.mail.FolderNotFoundException;
import javax.mail.MessagingException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 邮件接收服务
 *
 * @author xiaokang
 * @since 2023-02-03
 */
@Slf4j
@Service
public class MailClientImpl implements IMailClientService {

    /**
     * 邮件测试时，收件最大重试次数
     */
    private static final int RECEIVE_MAX_RETRY_COUNT = 0;

    /**
     * 邮件测试时，发件最大重试次数
     */
    private static final int SEND_MAX_RETRY_COUNT = 0;

    @Resource
    private HuakePasswordEncoder passwordEncoder;

    /**
     * 查询并校验邮箱账号id是否有效
     *
     * @param account 收件人账号信息
     * @return #{@link MailAuthInfo}
     */
    @Override
    public MailAuthInfo convertAndCheckMail(MailAccountVo account) {
        MailAuthInfo authInfo = MailSessionUtil.convert(account, passwordEncoder);
        if (ObjectUtil.hasEmpty(
                authInfo.getProtocol(),
                authInfo.getHost(),
                authInfo.getPort(),
                authInfo.getUser(),
                authInfo.getAuthCode())) {
            log.error("mail account invalid! {}", authInfo);
            throw new ServiceException(MailErrorCode.E60522);
        }
        return authInfo;
    }

    @Override
    public MailAuthInfo convertAndCheckMail(MailAccountVo account, MailFolderInfo mailFolderInfo) {
        // 校验邮箱账号是否有效
        MailAuthInfo mailAuthInfo = convertAndCheckMail(account);
        fillFolderInfo(mailAuthInfo, mailFolderInfo);
        return mailAuthInfo;
    }

    /**
     * 填充文件夹信息
     *
     * @param mailAuthInfo   收件人账号信息
     * @param mailFolderInfo 邮箱文件夹
     */
    @Override
    public void fillFolderInfo(MailAuthInfo mailAuthInfo, MailFolderInfo mailFolderInfo) {
        if (ObjectUtil.isNull(mailFolderInfo)) {
            throw new ServiceException(MailErrorCode.E60523);
        }
        if (ObjectUtil.isNull(mailAuthInfo)) {
            throw new ServiceException(MailErrorCode.E60524);
        }
        mailAuthInfo.setFolderId(mailFolderInfo.getFolderId());
        mailAuthInfo.setFolderFullName(mailFolderInfo.getFolderFullName());
        mailAuthInfo.setFolderType(mailFolderInfo.getFolderType());
    }

    /**
     * 获取上次同步时间之后的邮件
     *
     * @param mailAuthInfo   收件人账号信息
     * @param mailFolderInfo 邮箱文件夹
     * @param existUidSet    已存在的uid
     * @return #{@link MailAllFieldVo}
     */
    @Override
    public List<MailAllFieldVo> receiveMailSinceLastSyncTime(MailAuthInfo mailAuthInfo, MailFolderInfo mailFolderInfo, Set<String> existUidSet) {
        // 填充文件夹信息
        fillFolderInfo(mailAuthInfo, mailFolderInfo);
        try {
            MailFolder mf = new MailFolder();
            return mf.getMailsSinceLastSyncTime(mailAuthInfo, mailFolderInfo, existUidSet);
        } catch (MessagingException e) {
            if (e instanceof FolderNotFoundException notFoundException) {
                log.warn("receiveMailSinceLastSyncTime folder not found! accountInfo = {} folderName = {}", mailAuthInfo.getAccountId(), mailFolderInfo.getFolderFullName());
                return new ArrayList<>();
            } else {
                log.error("receiveMailSinceLastSyncTime exception! accountInfo = {} folderName = {}", mailAuthInfo.getAccountId(), mailFolderInfo.getFolderFullName(), e);
                throw new ServiceException(MailErrorCode.E60526, e.getMessage());
            }
        }
    }

    @Override
    public List<MailAllFieldVo> receiveMailByUidList(MailAuthInfo mailAuthInfo, MailFolderInfo mailFolderInfo, Set<Long> uidList) {
        if (CollUtil.isEmpty(uidList)) {
            return new ArrayList<>();
        }
        // 填充文件夹信息
        fillFolderInfo(mailAuthInfo, mailFolderInfo);
        try {
            MailFolder mf = new MailFolder();
            return mf.getMailsByUidList(mailAuthInfo, mailFolderInfo, uidList);
        } catch (MessagingException e) {
            if (e instanceof FolderNotFoundException notFoundException) {
                log.warn("receiveMailByUid folder not found! accountInfo = {} folderName = {}", mailAuthInfo.getAccountId(), mailFolderInfo.getFolderFullName());
                return new ArrayList<>();
            } else {
                log.error("receiveMailByUid exception! accountInfo = {} folderName = {}", mailAuthInfo.getAccountId(), mailFolderInfo.getFolderFullName(), e);
                throw new ServiceException(MailErrorCode.E60526, e.getMessage());
            }
        }
    }

    @Override
    public Tuple scanMailByUid(MailAuthInfo mailAuthInfo, MailFolderInfo mailFolderInfo, Long uid) {
        // 填充文件夹信息
        fillFolderInfo(mailAuthInfo, mailFolderInfo);
        try {
            MailFolder mf = new MailFolder();
            return mf.scanMailByUid(mailAuthInfo, uid);
        } catch (MessagingException e) {
            if (e instanceof FolderNotFoundException notFoundException) {
                log.warn("scanMailByUid folder not found! accountInfo = {} folderName = {}", mailAuthInfo.getAccountId(), mailFolderInfo.getFolderFullName());
                return null;
            } else {
                log.error("scanMailByUid exception! accountInfo ={}", mailAuthInfo, e);
                throw new ServiceException(MailErrorCode.E60526, e.getMessage());
            }
        }
    }


    /**
     * 通过uid查询邮件信息
     *
     * @param mailAuthInfo   收件人账号信息
     * @param mailFolderInfo 邮箱文件夹类型
     * @param uid            邮件id
     * @return #{@link MailAllFieldVo}
     */
    @Override
    public MailAllFieldVo searchMailByUid(MailAuthInfo mailAuthInfo, MailFolderInfo mailFolderInfo, String uid) {
        // 填充文件夹信息
        fillFolderInfo(mailAuthInfo, mailFolderInfo);
        try {
            MailFolder mf = new MailFolder();
            return mf.searchMailByUid(mailAuthInfo, uid);
        } catch (MessagingException e) {
            log.error("searchMailByUid mail exception! accountInfo = {}", mailAuthInfo, e);
            throw new ServiceException(MailErrorCode.E60527);
        }
    }

    /**
     * 通过messageId查询邮件信息
     *
     * @param mailAuthInfo   收件人账号信息
     * @param mailFolderInfo 邮箱文件夹
     * @param messageId      邮件messageId
     * @return #{@link MailAllFieldVo}
     */
    @Override
    public MailAllFieldVo searchMailAllFieldByMessageId(MailAuthInfo mailAuthInfo, MailFolderInfo mailFolderInfo, String messageId) {
        // 填充文件夹信息
        fillFolderInfo(mailAuthInfo, mailFolderInfo);
        try {
            MailFolder mf = new MailFolder();
            return mf.searchMailByMessageId(mailAuthInfo, messageId);
        } catch (MessagingException e) {
            log.error("searchMailAllFieldByMessageId mail exception! accountInfo ={}", mailAuthInfo, e);
            throw new ServiceException(MailErrorCode.E60528);
        }
    }


    /**
     * 通过messageId查询邮件基础信息
     *
     * @param mailAuthInfo 收件人账号信息
     * @param messageId    邮件messageId
     * @return #{@link MailAllFieldVo}
     */
    @Override
    public MailSendSimpleVo searchMailSimpleByMessageIdSinceToday(MailAuthInfo mailAuthInfo, String messageId) {
        try {
            MailFolder mf = new MailFolder();
            return mf.searchMailSimpleByMessageId(mailAuthInfo, messageId);
        } catch (MessagingException e) {
            log.error("searchMailSimpleByMessageId mail exception! accountInfo ={}", mailAuthInfo, e);
            throw new ServiceException(MailErrorCode.E60529, e.getMessage());
        }
    }

    @Override
    public MailSendSimpleVo searchSendMailByMsgId(MailAuthInfo mailAuthInfo, String messageId) {
        try {
            MailFolder mf = new MailFolder();
            return mf.searchSendMailByMsgId(mailAuthInfo, messageId);
        } catch (MessagingException e) {
            log.error("searchSendMailByMsgId mail exception! accountInfo ={}", mailAuthInfo, e);
            throw new ServiceException(MailErrorCode.E60529, e.getMessage());
        }
    }


    /**
     * 邮箱账号测试
     *
     * @param authTestVo 邮箱账号信息
     * @return true or false
     */
    @Override
    public BaseResult<MailAccountTestVo> mailAccountTest(MailAuthTestVo authTestVo) {
        MailAccountTestVo testVo = new MailAccountTestVo();
        MailAuthInfo authInfo = new MailAuthInfo();
        try {
            authInfo.setUser(authTestVo.getMailAccount());
            authInfo.setAuthCode(authTestVo.getMailPass());
            authInfo.setPort(authTestVo.getReceivePort());
            authInfo.setHost(authTestVo.getReceiveHost());
            authInfo.setProtocol(authTestVo.getProtocol());
            authInfo.setImapEnableSsl(authTestVo.getImapEnableSsl());
            authInfo.setPopEnableSsl(authTestVo.getPopEnableSsl());
            if (Boolean.TRUE.equals(authTestVo.getSmtpEnableSsl())) {
                if (MailSmtpSslEnum.SSL.getValue().equals(authTestVo.getSmtpSslType())) {
                    authInfo.setSmtpEnableSsl(true);
                }
                if (MailSmtpSslEnum.STARTTLS.getValue().equals(authTestVo.getSmtpSslType())) {
                    authInfo.setStarttlsEnable(true);
                }
            }
            // 接收邮件测试
            getInboxFolder(authInfo, RECEIVE_MAX_RETRY_COUNT);
            testVo.setConnectionReceiveServerStatus(true);
            testVo.setReceiveStatus(true);
        } catch (ServiceException se) {
            log.error("get mail folder error ServiceException mailAccount = {}", authTestVo, se);
            throw se;
        } catch (Exception se) {
            log.error("get mail folder error Exception mailAccount = {}", authTestVo, se);
            throw new ServiceException(AdminErrorCode.E16706, se.getMessage());
        }
        // 发送邮件测试
        MailAccount mailAccount = new MailAccount();
        mailAccount.setFrom(authTestVo.getMailAccount());
        mailAccount.setUser(authTestVo.getMailAccount());
        mailAccount.setPass(authTestVo.getMailPass());
        mailAccount.setPort(authTestVo.getSmtpPort());
        mailAccount.setHost(authTestVo.getSmtpHost());
        if (Boolean.TRUE.equals(authTestVo.getSmtpEnableSsl())) {
            if (MailSmtpSslEnum.SSL.getValue().equals(authTestVo.getSmtpSslType())) {
                mailAccount.setSslEnable(true);
            }
            if (MailSmtpSslEnum.STARTTLS.getValue().equals(authTestVo.getSmtpSslType())) {
                mailAccount.setStarttlsEnable(true);
            }
        }
        mailAccount.setDebug(false);
        mailAccount.setConnectionTimeout(10000L);
        // test connection smtp server
        SmtpConnectionUtil.testConnection(mailAccount, SEND_MAX_RETRY_COUNT);

        testVo.setConnectionSendServerStatus(true);
        testVo.setSendStatus(true);
        return BaseResult.ofSuccess(testVo);
    }


    @Override
    public BaseResult<MailAccountTestVo> mailAccountTest4Edm(MailAuthTestVo authTestVo) {
        MailAccountTestVo testVo = new MailAccountTestVo();
        // 发送邮件测试
        MailAccount mailAccount = new MailAccount();
        mailAccount.setFrom(authTestVo.getMailAccount());
        mailAccount.setUser(authTestVo.getMailAccount());
        mailAccount.setPass(authTestVo.getMailPass());
        mailAccount.setPort(authTestVo.getSmtpPort());
        mailAccount.setHost(authTestVo.getSmtpHost());
        if (Boolean.TRUE.equals(authTestVo.getSmtpEnableSsl())) {
            if (MailSmtpSslEnum.SSL.getValue().equals(authTestVo.getSmtpSslType())) {
                mailAccount.setSslEnable(true);
            }
            if (MailSmtpSslEnum.STARTTLS.getValue().equals(authTestVo.getSmtpSslType())) {
                mailAccount.setStarttlsEnable(true);
            }
        }
        mailAccount.setDebug(false);
        mailAccount.setConnectionTimeout(10000L);
        // test connection smtp server
        SmtpConnectionUtil.testConnection(mailAccount, SEND_MAX_RETRY_COUNT);

        testVo.setConnectionSendServerStatus(true);
        testVo.setSendStatus(true);
        return BaseResult.ofSuccess(testVo);
    }


    /**
     * 查询收件箱概览信息
     */
    public void getInboxFolder(MailAuthInfo authInfo, int maxReceiveRetryCount) throws MessagingException {
        MailFolder mailFolder = new MailFolder();
        authInfo.setFolderFullName(MailFolderBoxEnum.INBOX.name());
        try (Folder folder = mailFolder.getFolder(authInfo, maxReceiveRetryCount)) {
            MailParsingUtil.folderInfo(folder);
        } catch (MessagingException e) {
            log.error("【getInboxFolder 】 exception", e);
            throw e;
        } finally {
            mailFolder.closeStore();
        }
    }


    /**
     * 获取邮箱账户的邮件数量。
     *
     * @param mailAuthInfo 包含邮箱认证信息的对象，用于连接和验证邮箱账户。
     * @return 返回邮箱邮件数量的统计信息，如果发生异常则返回null。
     */
    @Override
    public List<MailFolderCountVo> getMailBoxCount(MailAuthInfo mailAuthInfo) {
        try {
            MailFolder mf = new MailFolder();
            return mf.getMailBoxCount(mailAuthInfo);
        } catch (MessagingException e) {
            log.error("mailBoxCount exception! accountInfo = {}", mailAuthInfo, e);
        }
        return null;
    }
}
