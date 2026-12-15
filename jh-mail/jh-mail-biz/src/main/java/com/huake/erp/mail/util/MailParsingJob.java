package com.huake.erp.mail.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.IdUtil;
import com.google.common.collect.Lists;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.huake.erp.mail.vo.send.MailSendSimpleVo;
import com.sun.mail.util.FolderClosedIOException;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import javax.mail.Folder;
import javax.mail.FolderClosedException;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 邮件解析作业工具类（无 Spring 依赖），通过入参传入线程池以实现异步解析
 *
 * @author 杨海生
 * @since 2025-9-8
 */

@Slf4j
public class MailParsingJob {

    /**
     * 开始同步邮件消息
     *
     * @param authInfo 邮箱账号
     * @param folder   收件箱文件夹
     * @param messages 邮件
     * @return #{@link MailAllFieldVo}
     */
    @SneakyThrows
    public static List<MailAllFieldVo> beginParseMsg(MailAuthInfo authInfo,
                                                     Folder folder,
                                                     Set<String> existSet, Message... messages) {

        List<MimeMessage> mimeMessages = new ArrayList<>();

        if (ArrayUtil.isEmpty(messages)) {
            return Lists.newArrayList();
        } else {
            for (Message message : messages) {
                mimeMessages.add(MailParsingUtil.rebuildMessage(message));
            }
        }
        return syncParseMsg(authInfo, folder, existSet, mimeMessages);

    }

    /**
     * 开始同步邮件消息
     *
     * @param authInfo 邮箱账号
     * @param folder   收件箱文件夹
     * @param messages 邮件
     * @return #{@link MailAllFieldVo}
     */
    @SneakyThrows
    public static List<MailAllFieldVo> beginParseMsg(MailAuthInfo authInfo,
                                                     Folder folder,
                                                     Set<String> existSet, MimeMessage... messages) {

        if (ArrayUtil.isEmpty(messages)) {
            return Lists.newArrayList();
        }
        return syncParseMsg(authInfo, folder, existSet, List.of(messages));

    }


    /**
     * 同步解析邮件
     *
     * @param authInfo 邮箱账号
     * @param folder   收件箱文件夹
     * @param existSet 已同步了的邮件
     * @param messages 邮件
     */
    public static List<MailAllFieldVo> syncParseMsg(MailAuthInfo authInfo, Folder folder,
                                                    Set<String> existSet,
                                                    List<MimeMessage> messages) {
        List<MailAllFieldVo> mailReceiveInfos = Lists.newArrayList();
        Long accountId = authInfo.getAccountId();
        String folderFullName = authInfo.getFolderFullName();
        AtomicInteger messageSize = new AtomicInteger(messages.size());
        // 邮件索引
        AtomicInteger loopIndex = new AtomicInteger(0);
        do {
            String uid = null;
            String subject = null;
            MimeMessage msg = messages.get(loopIndex.get());
            int retryCount = 0;
            boolean needRetry;
            do {
                needRetry = false;
                try {
                    uid = MailParsingUtil.getMsgUid(msg);
                    if (existSet.contains(uid)) {
                        loopIndex.getAndIncrement();
                        break;
                    }
                    subject = MailParsingUtil.getSubject(msg);
                    String fromAddress = MailParsingUtil.getFromAddress(msg);
                    MailAllFieldVo mailReceiveInfo = MailParsingUtil.convertMailInfo(authInfo, uid, subject, fromAddress, msg);
                    mailReceiveInfos.add(mailReceiveInfo);
                    loopIndex.getAndIncrement();
                    log.debug("sync {} - {} accountId = {} uid = {} subject = {}", CollUtil.size(messages), loopIndex.get(), accountId, uid, subject);
                } catch (MessagingException | IOException e) {
                    if ((e instanceof FolderClosedException || e instanceof FolderClosedIOException) && retryCount < 3) {
                        log.error("syncParseMsg folder closed, retry open loopIndex = {} retryCount = {}", loopIndex.get(), retryCount);
                        retryCount++;
                        needRetry = true;
                        if (!folder.isOpen()) {
                            log.debug("syncParseMsg folder open loopIndex = {} retryCount = {}", loopIndex.get(), retryCount);
                            synchronized (folder) {
                                if (!folder.isOpen()) {
                                    try {
                                        folder.open(Folder.READ_ONLY);
                                        log.debug("syncParseMsg folder opened loopIndex = {} retryCount = {}", loopIndex.get(), retryCount);
                                    } catch (MessagingException me) {
                                        log.warn("syncParseMsg folder open error loopIndex = {} retryCount = {}", loopIndex.get(), retryCount);
                                    } catch (IllegalStateException ee) {
                                        log.warn("This operation is not allowed on an open folder loopIndex = {} retryCount = {}", loopIndex.get(), retryCount);
                                    }
                                }
                            }
                        }
                        if (retryCount >= 3) {
                            // 超过3次重试，跳过该邮件，防止死循环
                            loopIndex.getAndIncrement();
                            needRetry = false;
                        }
                    } else if (e instanceof FolderClosedException || e instanceof FolderClosedIOException) {
                        // 已经重试3次，依然失败，跳过该邮件
                        loopIndex.getAndIncrement();
                    } else {
                        log.error("【asyncParseMsg mail exception! ignore the message】accountId = {} folderFullName = {} uid = {} subject = {}", accountId, folderFullName, uid, subject, e);
                        // 异常时继续下一条邮件 防止死循环
                        loopIndex.getAndIncrement();
                    }
                } catch (Exception other) {
                    log.error("【asyncParseMsg mail other exception! ignore the message】accountId = {} folderFullName = {} uid = {} subject = {}", accountId, folderFullName, uid, subject, other);
                    // 异常时继续下一条邮件 防止死循环
                    loopIndex.getAndIncrement();
                }
            } while (needRetry);
        } while (loopIndex.get() <= messageSize.get() - 1);
        return mailReceiveInfos;
    }


    /**
     * 同步解析历史邮件。读取远端原文失败时交由批次重试。
     *
     * @param authInfo 邮箱账号
     * @param folder   收件箱文件夹
     * @param messages 邮件
     */
    @SneakyThrows
    public static List<MailAllFieldVo> syncParseMsg(MailAuthInfo authInfo, Folder folder,
                                                    List<Message> messages) {
        List<MailAllFieldVo> mailReceiveInfos = Lists.newArrayList();

        if (CollUtil.isEmpty(messages)) {
            return mailReceiveInfos;
        }

        List<MimeMessage> mimeMessages = new ArrayList<>();
        for (Message message : messages) {
            mimeMessages.add(MailParsingUtil.rebuildHistoryMessage(message));
        }

        Long accountId = authInfo.getAccountId();
        String folderFullName = authInfo.getFolderFullName();
        AtomicInteger messageSize = new AtomicInteger(messages.size());
        // 邮件索引
        AtomicInteger loopIndex = new AtomicInteger(0);
        do {
            String uid = null;
            String subject = null;
            MimeMessage msg = mimeMessages.get(loopIndex.get());

            int retryCount = 0;
            boolean needRetry;
            do {
                needRetry = false;
                try {
                    uid = MailParsingUtil.getMsgUid(msg);
                    subject = MailParsingUtil.getSubject(msg);
                    String fromAddress = MailParsingUtil.getFromAddress(msg);
                    MailAllFieldVo mailReceiveInfo = MailParsingUtil.convertMailInfo(authInfo, uid, subject, fromAddress, msg);
                    mailReceiveInfos.add(mailReceiveInfo);
                    loopIndex.getAndIncrement();
                    log.debug("sync {} - {} accountId = {} uid = {} subject = {}", CollUtil.size(messages), loopIndex.get(), accountId, uid, subject);
                } catch (MessagingException | IOException e) {
                    if ((e instanceof FolderClosedException || e instanceof FolderClosedIOException) && retryCount < 3) {
                        log.error("syncParseMsg folder closed, retry open loopIndex = {} retryCount = {}", loopIndex.get(), retryCount);
                        retryCount++;
                        needRetry = true;
                        if (!folder.isOpen()) {
                            log.debug("syncParseMsg folder open loopIndex = {} retryCount = {}", loopIndex.get(), retryCount);
                            synchronized (folder) {
                                if (!folder.isOpen()) {
                                    try {
                                        folder.open(Folder.READ_ONLY);
                                        log.debug("syncParseMsg folder opened loopIndex = {} retryCount = {}", loopIndex.get(), retryCount);
                                    } catch (MessagingException me) {
                                        log.warn("syncParseMsg folder open error loopIndex = {} retryCount = {}", loopIndex.get(), retryCount);
                                    } catch (IllegalStateException ee) {
                                        log.warn("This operation is not allowed on an open folder loopIndex = {} retryCount = {}", loopIndex.get(), retryCount);
                                    }
                                }
                            }
                        }
                        if (retryCount >= 3) {
                            // 超过3次重试，跳过该邮件，防止死循环
                            loopIndex.getAndIncrement();
                            needRetry = false;
                        }
                    } else if (e instanceof FolderClosedException || e instanceof FolderClosedIOException) {
                        // 已经重试3次，依然失败，跳过该邮件
                        loopIndex.getAndIncrement();
                    } else {
                        log.error("【asyncParseMsg mail exception! ignore the message】accountId = {} folderFullName = {} uid = {} subject = {}", accountId, folderFullName, uid, subject, e);
                        // 异常时继续下一条邮件 防止死循环
                        loopIndex.getAndIncrement();
                    }
                } catch (Exception other) {
                    log.error("【asyncParseMsg mail other exception! ignore the message】accountId = {} folderFullName = {} uid = {} subject = {}", accountId, folderFullName, uid, subject, other);
                    // 异常时继续下一条邮件 防止死循环
                    loopIndex.getAndIncrement();
                }
            } while (needRetry);
        } while (loopIndex.get() <= messageSize.get() - 1);
        return mailReceiveInfos;
    }

    /**
     * 基于本地EML的同步解析（无Folder依赖），用于与服务器解析结果对比复用入口
     *
     * @author 杨海生
     * @since 2025-9-8
     */
    public static List<MailAllFieldVo> syncParseMsg(MailAuthInfo authInfo, MimeMessage... messages) {
        return syncParseMsg(authInfo, Arrays.asList(messages));
    }

    /**
     * 基于本地EML的同步解析（无Folder依赖），用于与服务器解析结果对比复用入口
     *
     * @author 杨海生
     * @since 2025-9-8
     */
    public static List<MailAllFieldVo> syncParseMsg(MailAuthInfo authInfo, List<MimeMessage> messages) {
        List<MailAllFieldVo> mailReceiveInfos = Lists.newArrayList();
        if (messages == null || messages.isEmpty()) {
            return mailReceiveInfos;
        }
        Long accountId = authInfo.getAccountId();
        for (int i = 0; i < messages.size(); i++) {
            MimeMessage msg = messages.get(i);
            String uid = null;
            String subject = null;
            try {
                uid = "eml-" + IdUtil.fastSimpleUUID();
                subject = MailParsingUtil.getSubject(msg);
                String fromAddress = MailParsingUtil.getFromAddress(msg);
                MailAllFieldVo mailReceiveInfo = MailParsingUtil.convertMailInfo(authInfo, uid, subject, fromAddress, msg);
                mailReceiveInfos.add(mailReceiveInfo);
                log.debug("sync(eml) {} - {} accountId = {} uid = {} subject = {}", messages.size(), i + 1, accountId, uid, subject);
            } catch (MessagingException | IOException e) {
                log.error("【syncParseMsg(eml) exception! ignore the message】accountId = {} uid = {} subject = {}", accountId, uid, subject, e);
            } catch (Exception other) {
                log.error("【syncParseMsg(eml) other exception! ignore the message】accountId = {} uid = {} subject = {}", accountId, uid, subject, other);
            }
        }
        return mailReceiveInfos;
    }


    /**
     * 单封邮件解析
     *
     * @param messageId 邮件message-id
     * @param authInfo  邮箱账号
     * @param folder    邮箱文件夹
     * @param msg       消息体
     * @param uid
     * @return #{ MailSendSimpleVo}
     */
    public static MailSendSimpleVo singleParseMsg(String messageId, MailAuthInfo authInfo, Folder folder, MimeMessage msg, String uid) {
        MailSendSimpleVo simpleVo = null;
        Long accountId = authInfo.getAccountId();
        String folderFullName = authInfo.getFolderFullName();
        try {
            simpleVo = MailParsingUtil.convertMailSimpleInfo(uid, msg);
        } catch (MessagingException e) {
            log.error("【singleParseMsg mail exception! ignore the message】accountId = {} folderFullName = {} messageId = {}", accountId, folderFullName, messageId, e);
        } catch (Exception other) {
            log.error("【singleParseMsg mail other exception! ignore the message】accountId = {} folderFullName = {} messageId = {}", accountId, folderFullName, messageId, other);
        }
        return simpleVo;
    }
}
