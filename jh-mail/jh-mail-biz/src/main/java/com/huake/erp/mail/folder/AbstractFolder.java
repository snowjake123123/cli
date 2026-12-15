package com.huake.erp.mail.folder;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.Tuple;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.ObjectUtil;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.mail.constants.MailBoxConstant;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.util.MailFolderUidUtil;
import com.huake.erp.mail.util.MailParsingJob;
import com.huake.erp.mail.util.MailParsingUtil;
import com.huake.erp.mail.util.MailUniqueIdGenerator;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.mail.vo.box.MailFolderCountVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.huake.erp.mail.vo.send.MailSendSimpleVo;
import com.sun.mail.imap.IMAPFolder;
import com.sun.mail.pop3.POP3Folder;
import lombok.extern.slf4j.Slf4j;

import javax.mail.FetchProfile;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Store;
import javax.mail.UIDFolder;
import javax.mail.internet.MimeMessage;
import javax.mail.search.ComparisonTerm;
import javax.mail.search.HeaderTerm;
import javax.mail.search.SentDateTerm;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author xiaokang
 * @since 2023-02-02
 */
@Slf4j
public abstract class AbstractFolder {


    /**
     * 获取邮箱文件夹
     *
     * @return 邮箱文件夹
     */
    public abstract Folder getFolder(MailAuthInfo mailAuthInfo) throws MessagingException;

    /**
     * 获取邮箱store
     */
    public abstract Store getStore(MailAuthInfo mailAuthInfo, int maxRetryCount) throws MessagingException;

    /**
     * 获取邮箱文件夹
     *
     * @return 邮箱文件夹
     */
    public abstract Folder getFolder(MailAuthInfo mailAuthInfo, int retryCount) throws MessagingException;

    /**
     * 获取所有邮箱文件夹-组装文件夹信息
     *
     * @return 邮箱文件夹
     */
    public abstract List<FolderInfo> getAllFolderInfos(MailAuthInfo mailAuthInfo, List<FolderInfo> existsFolderInfos) throws MessagingException;

    /**
     * 获取所有邮箱文件夹
     *
     * @return 邮箱文件夹
     */
    public abstract List<Folder> getFolders(MailAuthInfo mailAuthInfo) throws MessagingException;

    /**
     * 关闭文件夹连接
     */
    public abstract void closeStore();


    /**
     * 接收上次同步后的邮件
     *
     * @param authInfo       邮箱账号信息
     * @param mailFolderInfo 邮箱文件夹
     * @return {#{@link MailInfo}
     */
    public List<MailAllFieldVo> getMailsSinceLastSyncUid(MailAuthInfo authInfo, Long lastSyncUid, MailFolderInfo mailFolderInfo) throws MessagingException {
        Integer folderType = mailFolderInfo.getFolderType();
        String folderName = mailFolderInfo.getFolderName();
        String user = authInfo.getUser();
        Long accountId = authInfo.getAccountId();
        log.info("getMailsSinceLastSyncUid accountId = {} accountNo = {} folderType = {} lastSyncUid = {} folderName = {}", accountId, user, folderType, lastSyncUid, folderName);
        try (Folder folder = getFolder(authInfo)) {
            IMAPFolder imapFolder = (IMAPFolder) folder;
            // IMAP支持通过UID直接获取邮件
            Set<Long> uidSet = MailFolderUidUtil.searchUidSinceLastSyncUid(imapFolder, lastSyncUid);
            List<Message> messageList = List.of(imapFolder.getMessagesByUID(uidSet.stream().mapToLong(Long::longValue).toArray()));
            if (CollUtil.isEmpty(messageList)) {
                return Lists.newArrayList();
            }
            // 得到收件箱中的邮件,并解析
            Set<String> empty = Sets.newHashSet();
            return MailParsingJob.beginParseMsg(authInfo, folder, empty, ArrayUtil.toArray(messageList, Message.class));
        } finally {
            closeStore();
        }
    }


    /**
     * 获取上次同步时间之后的邮件
     *
     * @param authInfo    收件人账号信息
     * @param folderInfo  邮箱文件夹
     * @param existUidSet 已存在的uid
     * @return #{@link MailInfo}
     */
    public List<MailAllFieldVo> getMailsSinceLastSyncTime(MailAuthInfo authInfo, MailFolderInfo folderInfo, Set<String> existUidSet) throws MessagingException {
        Date lastSyncTime = folderInfo.getLastSyncTime();
        String accountNo = authInfo.getUser();
        Long accountId = authInfo.getAccountId();
        String folderFullName = folderInfo.getFolderFullName();
        String lastSyncTimeStr = DateUtil.format(lastSyncTime, DatePattern.NORM_DATETIME_MINUTE_PATTERN);
        List<MailAllFieldVo> mailList = new ArrayList<>();
        try (Folder folder = getFolder(authInfo)) {
            log.debug("开始扫描账号【{}~{}】-文件夹【{}】-【{}】之后的邮件", accountId, accountNo, folderFullName, lastSyncTimeStr);
            IMAPFolder imapFolder = (IMAPFolder) folder;
            Set<Long> uidSet = MailFolderUidUtil.searchUidSinceLastSyncTime(imapFolder, lastSyncTime);
            if (ArrayUtil.isEmpty(uidSet)) {
                return mailList;
            }
            Message[] messages = imapFolder.getMessagesByUID(uidSet.stream().mapToLong(Long::longValue).toArray());
            // 2. 核心优化：预抓取基础元数据（避免循环中多次往返服务器）
            FetchProfile fp = new FetchProfile();
            // 主题、发件人等
            fp.add(FetchProfile.Item.ENVELOPE);
            // 邮件状态
            fp.add(FetchProfile.Item.FLAGS);
            // 所有头信息
            fp.add(IMAPFolder.FetchProfileItem.HEADERS);
            // 邮件大小
            fp.add(IMAPFolder.FetchProfileItem.SIZE);
            imapFolder.fetch(messages, fp);
            List<Message> messageList = List.of(messages);
            List<MimeMessage> needParseMsg = new ArrayList<>();
            String uid = "";
            for (Message message : messageList) {
                try {
                    uid = MailParsingUtil.getMsgUid(folder, message);
                    MimeMessage msg = MailParsingUtil.rebuildMessage(message);
                    msg.setHeader(MailBoxConstant.MIME_IMAP_UID, uid);
                    // 判断uniqueKey是否存在
                    String uniqueKey = MailUniqueIdGenerator.generateUniqueId(msg);
                    if (!existUidSet.contains(uniqueKey)) {
                        needParseMsg.add(msg);
                    }
                } catch (MessagingException e) {
                    log.warn(" uid = {} 该邮件解析失败, 此处忽略", uid, e);
                }
            }
            log.debug("本次扫描账号【{}~{}】-文件夹【{}】-【{}】之后的邮件，共有【{}】封", accountId, accountNo, folderFullName, lastSyncTimeStr, needParseMsg.size());
            return MailParsingJob.beginParseMsg(authInfo, folder, existUidSet, ArrayUtil.toArray(needParseMsg, MimeMessage.class));
        } finally {
            closeStore();
        }
    }


    /**
     * 通过uid接收邮件
     *
     * @param authInfo       邮箱账号信息
     * @param mailFolderInfo 邮箱文件夹
     * @param uids           需要接收的邮件uid
     * @return {#{@link MailInfo}
     */
    public List<MailAllFieldVo> getMailsByUidList(MailAuthInfo authInfo, MailFolderInfo mailFolderInfo, Set<Long> uids) throws MessagingException {
        if (CollUtil.isEmpty(uids)) {
            return Lists.newArrayList();
        }
        Integer folderType = mailFolderInfo.getFolderType();
        Long folderId = mailFolderInfo.getFolderId();
        String folderName = mailFolderInfo.getFolderName();
        String user = authInfo.getUser();
        Long accountId = authInfo.getAccountId();
        log.info("getMailsByUidList uid = {} accountId = {} accountNo = {} folderType = {} folderId = {} folderName = {}", uids, accountId, user, folderType, folderId, folderName);
        try (Folder folder = getFolder(authInfo)) {
            // 直接通过UID获取邮件，避免获取所有邮件
            Set<String> uidSet = uids.stream().map(String::valueOf).collect(Collectors.toSet());
            List<Message> messageList = getMessageByUid(folder, uidSet);
            if (CollUtil.isEmpty(messageList)) {
                return Lists.newArrayList();
            }
            // 得到收件箱中的邮件,并解析
            Set<String> empty = Sets.newHashSet();
            return MailParsingJob.beginParseMsg(authInfo, folder, empty, ArrayUtil.toArray(messageList, Message.class));
        } finally {
            closeStore();
        }
    }


    /**
     * 获取收件箱所有邮件
     *
     * @param authInfo 邮箱账号信息
     * @param uid      已同步的邮件uid imap uid数字 pop uid是字符串
     * @return {#{@link MailInfo}
     */
    public MailAllFieldVo searchMailByUid(MailAuthInfo authInfo, String uid) throws MessagingException {
        try (Folder folder = getFolder(authInfo)) {
            // 得到收件箱中的所有邮件
            Message message = null;
            if (folder instanceof IMAPFolder imapFolder) {
                message = imapFolder.getMessageByUID(Integer.parseInt(uid));
            } else if (folder instanceof POP3Folder pop3Folder) {
                List<Message> messages = getMessageFromPop3ByUid(pop3Folder, Lists.newArrayList(uid));
                if (CollUtil.isNotEmpty(messages)) {
                    message = messages.get(0);
                }
            }
            if (ObjectUtil.isNull(message)) {
                return null;
            }
            MimeMessage mimeMessage = MailParsingUtil.rebuildMessage(message);
            mimeMessage.setHeader(MailBoxConstant.MIME_IMAP_UID, uid);
            // 得到收件箱中的邮件,并解析
            List<MailAllFieldVo> mailReceiveInfos = MailParsingJob.syncParseMsg(authInfo, folder,
                    new HashSet<>(), Lists.newArrayList(mimeMessage));
            if (CollUtil.isEmpty(mailReceiveInfos)) {
                return null;
            }
            return mailReceiveInfos.get(0);
        } finally {
            closeStore();
        }
    }


    /**
     * 通过messageId查询邮件信息
     *
     * @param authInfo  邮箱账号信息
     * @param messageId 已同步的邮件uid imap uid数字 pop uid是字符串
     * @return {#{@link MailInfo}
     */
    public MailAllFieldVo searchMailByMessageId(MailAuthInfo authInfo, String messageId) throws MessagingException {
        try (Folder folder = getFolder(authInfo)) {
            // 得到收件箱中的所有邮件
            Message[] messages = new Message[0];
            SentDateTerm sentDateSearchTerm = new SentDateTerm(ComparisonTerm.GE, new Date());
            if (folder instanceof IMAPFolder imapFolder) {
                // 创建一个搜索条件，只包含今天发送的邮件
                messages = imapFolder.search(sentDateSearchTerm);
            } else if (folder instanceof POP3Folder pop3Folder) {
                messages = pop3Folder.search(sentDateSearchTerm);
            }
            for (Message message : messages) {
                MimeMessage msg = MailParsingUtil.rebuildMessage(message);
                msg.setHeader(MailBoxConstant.MIME_IMAP_UID, MailParsingUtil.getMsgUid(folder, message));
                if (messageId.equals(msg.getMessageID())) {
                    return MailParsingJob.beginParseMsg(authInfo, folder, new HashSet<>(), msg).get(0);
                }
            }
            return null;
        } finally {
            closeStore();
        }
    }


    /**
     * 通过messageId查询邮件发送基础信息
     *
     * @param authInfo  邮箱账号信息
     * @param messageId 已同步的邮件uid imap uid数字 pop uid是字符串
     * @return {#{@link MailInfo}
     */
    public MailSendSimpleVo searchMailSimpleByMessageId(MailAuthInfo authInfo, String messageId) throws MessagingException {
        try (Folder folder = getFolder(authInfo)) {
            // 得到收件箱中的所有邮件
            Message[] messages = new Message[0];
            // 创建一个搜索条件，只包含今天发送的邮件
            SentDateTerm sentDateSearchTerm = new SentDateTerm(ComparisonTerm.GE, new Date());
            if (folder instanceof IMAPFolder imapFolder) {
                // 使用HeaderTerm搜索Message-ID
                HeaderTerm headerTerm = new HeaderTerm("Message-ID", messageId);
                messages = imapFolder.search(headerTerm);
            } else if (folder instanceof POP3Folder pop3Folder) {
                messages = pop3Folder.search(sentDateSearchTerm);
            }
            for (Message msg : messages) {
                MimeMessage mms = MailParsingUtil.rebuildMessage(msg);
                String uid = MailParsingUtil.getMsgUid(folder, msg);
                if (messageId.equals(mms.getMessageID())) {
                    return MailParsingJob.singleParseMsg(messageId, authInfo, folder, mms, uid);
                }
            }
            return null;
        } finally {
            closeStore();
        }
    }


    /**
     * 通过messageId查询邮件发送基础信息
     *
     * @param authInfo  邮箱账号信息
     * @param messageId 已同步的邮件uid imap uid数字 pop uid是字符串
     * @return {#{@link MailInfo}
     */
    public MailSendSimpleVo searchSendMailByMsgId(MailAuthInfo authInfo, String messageId) throws MessagingException {
        try (Folder folder = getFolder(authInfo)) {
            // 得到收件箱中的所有邮件
            Message[] messages = folder.getMessages();
            for (Message msg : messages) {
                MimeMessage mms = (MimeMessage) msg;
                String uid = MailParsingUtil.getMsgUid(folder, msg);
                if (messageId.equals(mms.getMessageID())) {
                    return MailParsingJob.singleParseMsg(messageId, authInfo, folder, mms, uid);
                }
            }
            return null;
        } finally {
            closeStore();
        }
    }

    public Tuple scanMailByUid(MailAuthInfo authInfo, Long uid) throws MessagingException {
        try (Folder folder = getFolder(authInfo)) {
            // 得到收件箱中的所有邮件
            if (folder instanceof IMAPFolder imapFolder) {
                Message message = imapFolder.getMessageByUID(uid);
                if (message != null) {
                    return new Tuple(convertMessageToBytes(message), MailParsingUtil.getSubject((MimeMessage) message));
                }
            }
        } finally {
            closeStore();
        }
        return null;
    }


    /**
     * 将邮件对象转换为字节数组
     */
    private InputStream convertMessageToBytes(Message message) {
        // 将邮件内容写入一个ByteArrayOutputStream中，模拟EML文件的生成
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try {
            message.writeTo(byteArrayOutputStream);
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (MessagingException e) {
            throw new RuntimeException(e);
        }
        // 返回输入流
        return new ByteArrayInputStream(byteArrayOutputStream.toByteArray());
    }

    /**
     * pop3文件夹查找邮件
     *
     * @param pop3Folder op3文件夹
     * @param uidSet     uidSet
     * @return #{@link Message}
     */
    public List<Message> getMessageFromPop3ByUid(POP3Folder pop3Folder, Collection<String> uidSet)
            throws MessagingException {
        FetchProfile fp = new FetchProfile();
        fp.add(UIDFolder.FetchProfileItem.UID);
        pop3Folder.fetch(pop3Folder.getMessages(), fp);
        Message[] messages = pop3Folder.getMessages();
        List<Message> messageList = new ArrayList<>();
        for (Message message : messages) {
            for (String uid : uidSet) {
                try {
                    if (pop3Folder.getUID(message).equals(uid)) {
                        messageList.add(message);
                    }
                } catch (MessagingException e) {
                    log.error("getMessageFromPop3ByUid exception uid = {}", uid);
                }
            }
        }
        return messageList;
    }


    /**
     * 根据邮箱和UID获取消息列表
     *
     * @param folder 邮箱文件夹
     * @param uIds   指定的UID集合
     * @return 消息列表
     * @throws MessagingException 处理消息时发生异常
     */
    public List<Message> getMessageByUid(Folder folder, Set<String> uIds) throws MessagingException {
        List<Message> messages = Lists.newArrayList();
        if (folder instanceof IMAPFolder) {
            UIDFolder uidFolder = (UIDFolder) folder;
            long[] uids = uIds.stream().mapToLong(Long::parseLong).toArray();
            messages = CollUtil.toList(uidFolder.getMessagesByUID(uids));
        } else if (folder instanceof POP3Folder pop3Folder) {
            messages = getMessageFromPop3ByUid(pop3Folder, uIds);
        } else {
            log.error("暂不支持该协议{}", folder.getFullName());
        }
        return messages.stream().filter(Objects::nonNull).collect(Collectors.toList());
    }


    public List<MailFolderCountVo> getMailBoxCount(MailAuthInfo mailAuthInfo) throws MessagingException {
        List<Folder> allFolders = getFolders(mailAuthInfo);
        List<MailFolderCountVo> folderCountList = new ArrayList<>();
        for (Folder folder : allFolders) {
            int messageCount = folder.getMessageCount();
            MailFolderCountVo folderCount = new MailFolderCountVo();
            folderCount.setAccountId(mailAuthInfo.getAccountId());
            folderCount.setFolderName(folder.getName());
            folderCount.setFolderFullName(folder.getFullName());
            folderCount.setCount(messageCount);
            folderCountList.add(folderCount);
        }
        return folderCountList;
    }


}
