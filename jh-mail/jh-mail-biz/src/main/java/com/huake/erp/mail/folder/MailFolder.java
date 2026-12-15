package com.huake.erp.mail.folder;

import cn.hutool.core.thread.ThreadUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.constants.MailBoxConstant;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.pool.MailStoreWrapper;
import com.huake.erp.mail.util.MailSessionUtil;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.sun.mail.imap.IMAPFolder;
import com.sun.mail.imap.IMAPStore;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import javax.mail.AuthenticationFailedException;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Store;
import javax.mail.UIDFolder;
import javax.mail.internet.MimeMessage;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 邮箱服务器连接服务
 *
 * @author xiaokang
 * @since 2022-12-01
 */
@Slf4j
public class MailFolder extends AbstractFolder {


    private Store store;
    private IMAPFolder currentFolder;
    @Getter
    @Setter
    private MailStoreWrapper mailStoreWrapper;

    /**
     * 查找垃圾邮件文件夹
     *
     * @param store         邮箱的连接对象
     * @param folderBoxEnum 文件夹类型
     * @return 找到的垃圾邮件文件夹，null 如果未找到
     */
    public static Folder findFolder(Store store, MailFolderBoxEnum folderBoxEnum) throws MessagingException {
        // 文件夹
        Set<String> folderList;
        switch (folderBoxEnum) {
            case JUNK -> folderList = MailBoxConstant.FOLDER_JUNK;
            case SEND -> folderList = MailBoxConstant.FOLDER_SENT;
            case INBOX -> folderList = MailBoxConstant.FOLDER_INBOX;
            default -> folderList = new HashSet<>();
        }
        for (String f : folderList) {
            Folder folder = store.getFolder(f);
            if (folder != null) {
                try {
                    // 如果可以正常打开，返回文件夹
                    folder.open(Folder.READ_WRITE);
                    // 打开成功，返回文件夹
                    if (folder.isOpen()) {
                        return folder;
                    }
                } catch (MessagingException ignored) {
                    log.debug("folder open error! folder = {}", folder.getFullName());
                }
            }
        }
        // 没有找到指定的文件夹
        return null;
    }

    /**
     * 获取文件夹排序值
     *
     * @param folderType 文件夹类型
     * @param folderName 文件夹名称
     * @return 排序值
     */
    private static Integer getFolderOrder(Integer folderType, String folderName) {
        if (folderType == null) {
            return 1000; // 默认排序值
        }

        // 根据文件夹类型设置基础排序值
        int baseOrder = switch (folderType) {
            case 1 -> 100; // 收件箱 - 最高优先级
            case 2 -> 200; // 发件箱 - 第二优先级
            case 3 -> 300; // 垃圾箱 - 第三优先级
            case 6 -> 400; // 自定义文件夹 - 最低优先级
            default -> 500; // 其他类型
        };

        // 对于自定义文件夹，根据名称的字母顺序进行细分排序
        if (folderType.equals(MailFolderBoxEnum.CUSTOM_FOLDER.getKey()) && folderName != null) {
            // 取文件夹名称的前两个字符的ASCII值作为排序偏移量（限制在99以内）
            int nameOffset = Math.min(folderName.toLowerCase().hashCode() % 99, 99);
            return baseOrder + Math.abs(nameOffset);
        }

        return baseOrder;
    }

    /**
     * 根据文件夹名称判断文件夹类型
     *
     * @param folderName 文件夹名称
     * @return 文件夹类型
     */
    public static Integer getFolderType(String folderName, IMAPFolder imapFolder) throws MessagingException {
        if (folderName == null) {
            return MailFolderBoxEnum.CUSTOM_FOLDER.getKey();
        }

        folderName = folderName.toLowerCase();
        String[] attributes = imapFolder.getAttributes();
        Set<String> flags = Arrays.stream(attributes)
                .map(String::toLowerCase)
                .collect(Collectors.toSet());

        // 收件箱
        if (MailBoxConstant.FOLDER_INBOX.contains(folderName)) {
            return MailFolderBoxEnum.INBOX.getKey();
        }

        // 发件箱
        if (flags.contains("\\sent") || MailBoxConstant.FOLDER_SENT.contains(folderName)) {
            return MailFolderBoxEnum.SEND.getKey();
        }

        // 垃圾箱
        if (flags.contains("\\junk") || flags.contains("\\spam") || MailBoxConstant.FOLDER_JUNK.contains(folderName)) {
            return MailFolderBoxEnum.JUNK.getKey();
        }

        // 草稿箱
        if (flags.contains("\\drafts") || MailBoxConstant.FOLDER_DRAFT.contains(folderName)) {
            return MailFolderBoxEnum.DRAFT.getKey();
        }

        // 已删除文件夹
        if (flags.contains("\\trash") || MailBoxConstant.FOLDER_DELETED.contains(folderName)) {
            return MailFolderBoxEnum.DELETED.getKey();
        }

        // 默认为自定义
        return MailFolderBoxEnum.CUSTOM_FOLDER.getKey();
    }

    /**
     * 获取最小的Uid
     */
    public static long getMinUid(IMAPFolder folder) {
        try {
            int messageCount = folder.getMessageCount();

            if (messageCount < 1) {
                return -1;
            }

            Message lastMessage = folder.getMessage(1);
            if (lastMessage != null) {
                return folder.getUID(lastMessage);
            }
        } catch (MessagingException e) {
            return -1L;
        }
        return -1L;
    }

    @Override
    public Folder getFolder(MailAuthInfo mailAuthInfo) throws MessagingException {
        return getFolder(mailAuthInfo, 5);
    }

    @Override
    public Store getStore(MailAuthInfo mailAuthInfo, int maxRetryCount) throws MessagingException {
        if (mailAuthInfo.getProtocol().contains("pop")) {
            throw new ServiceException(MailErrorCode.MAIL_FOLDER_NOT_SUPPORT);
        }
        // 1：初始化默认参数
        Properties props = MailSessionUtil.getProps(mailAuthInfo);

        // 2：获取连接
        Session session = Session.getInstance(props);
        session.setDebug(false);

        // 3：获取Store对象
        store = session.getStore(mailAuthInfo.getProtocol());

        // 4、连接邮箱服务器
        AtomicInteger retryCount = new AtomicInteger(1);
        doConnection(mailAuthInfo, retryCount, maxRetryCount);
        if (store instanceof IMAPStore imapStore) {
            // 客户端在登录 IMAP 服务器后，主动向服务器发送一些身份信息（客户端类型、版本、厂商等），帮助服务器识别客户端来源。 如果没有发送，服务器可能会拒绝连接或者限制功能。
            imapStore.id(ImapStoreIdMap.STORE_MAP);
        }
        Folder folder = store.getFolder("INBOX");
        folder.open(Folder.READ_ONLY);
        return store;
    }

    @Override
    public Folder getFolder(MailAuthInfo mailAuthInfo, int maxRetryCount) throws MessagingException {
        if (mailAuthInfo.getFolderFullName() == null) {
            throw new ServiceException(MailErrorCode.MAIL_FOLDER_NON);
        }
        if (mailAuthInfo.getProtocol().contains("pop")) {
            throw new ServiceException(MailErrorCode.MAIL_FOLDER_NOT_SUPPORT);
        }
        // 1：初始化默认参数
        Properties props = MailSessionUtil.getProps(mailAuthInfo);

        // 2：获取连接
        Session session = Session.getInstance(props);
        session.setDebug(false);

        // 3：获取Store对象
        store = session.getStore(mailAuthInfo.getProtocol());
        AtomicInteger retryCount = new AtomicInteger(1);
        // 4、连接邮箱服务器
        doConnection(mailAuthInfo, retryCount, maxRetryCount);
        if (store instanceof IMAPStore imapStore) {
            // 客户端在登录 IMAP 服务器后，主动向服务器发送一些身份信息（客户端类型、版本、厂商等），帮助服务器识别客户端来源。 如果没有发送，服务器可能会拒绝连接或者限制功能。
            imapStore.id(ImapStoreIdMap.STORE_MAP);
        }
        // 5：获取文件夹内容
        Folder folder = store.getFolder(mailAuthInfo.getFolderFullName());
        // Folder.READ_ONLY (只读或者1)        Folder.READ_WRITE(只写或者2)
        folder.open(Folder.READ_WRITE);
        return folder;
    }

    /**
     * 获取邮箱账号的所有文件夹
     *
     * @param mailAuthInfo 邮箱认证信息
     * @return 文件夹列表
     * @throws MessagingException 邮件异常
     */
    @Override
    public List<FolderInfo> getAllFolderInfos(MailAuthInfo mailAuthInfo, List<FolderInfo> existsFolderInfos) throws MessagingException {
        mailAuthInfo.setFolderFullName("inbox");
        Folder folder = getFolder(mailAuthInfo);
        Store currentStore = folder.getStore();
        if (currentStore instanceof IMAPStore imapStore) {
            // 客户端在登录 IMAP 服务器后，主动向服务器发送一些身份信息（客户端类型、版本、厂商等），帮助服务器识别客户端来源。 如果没有发送，服务器可能会拒绝连接或者限制功能。
            imapStore.id(ImapStoreIdMap.STORE_MAP);
        }

        List<FolderInfo> allFolders = Lists.newArrayList();
        if (existsFolderInfos == null) {
            existsFolderInfos = Lists.newArrayList();
        }

        // 获取默认文件夹（根文件夹）
        try {
            String accountNo = mailAuthInfo.getUser();
            Folder defaultFolder = currentStore.getDefaultFolder();
            // 递归获取所有文件夹
            Map<String, FolderInfo> folderInfoMap = existsFolderInfos.stream().collect(Collectors.toMap(FolderInfo::getFolderFullName,
                    f -> f, (oldVal, newVal) -> newVal));
            getAllFoldersInfoRecursive(defaultFolder, allFolders, folderInfoMap, new HashSet<>());
            // 检查是否存在收件箱、发件箱、垃圾箱
            addFolderInfoIfAbsent(currentStore, allFolders, existsFolderInfos, MailFolderBoxEnum.INBOX, accountNo);
            addFolderInfoIfAbsent(currentStore, allFolders, existsFolderInfos, MailFolderBoxEnum.SEND, accountNo);
            addFolderInfoIfAbsent(currentStore, allFolders, existsFolderInfos, MailFolderBoxEnum.JUNK, accountNo);
        } catch (MessagingException e) {
            log.error("获取邮箱文件夹失败, accountInfo: {}", mailAuthInfo, e);
            throw e;
        } finally {
            // 关闭连接
            closeStore();
        }

        // 按照排序字段对文件夹列表进行排序
        allFolders.sort((f1, f2) -> {
            Integer order1 = f1.getFolderOrder() != null ? f1.getFolderOrder() : 1000;
            Integer order2 = f2.getFolderOrder() != null ? f2.getFolderOrder() : 1000;
            int orderCompare = order1.compareTo(order2);
            // 如果排序值相同，则按文件夹名称排序
            if (orderCompare == 0) {
                String name1 = f1.getFolderName() != null ? f1.getFolderName() : "";
                String name2 = f2.getFolderName() != null ? f2.getFolderName() : "";
                return name1.compareToIgnoreCase(name2);
            }
            return orderCompare;
        });

        return allFolders;
    }

    /**
     * 检查文件夹是否存在 如不存在则创建
     *
     * @param store         邮箱的连接对象
     * @param allFolders    所有文件夹列表
     * @param folderBoxEnum 文件夹类型
     * @param accountNo     邮箱账号
     */
    private void addFolderInfoIfAbsent(Store store, List<FolderInfo> allFolders, List<FolderInfo> existsFolderInfos, MailFolderBoxEnum folderBoxEnum, String accountNo) throws MessagingException {
        // 检查文件夹是否存在
        boolean folderExist = allFolders.stream().anyMatch(f -> folderBoxEnum.getKey().equals(f.getFolderType()));
        // 检查文件夹是否存在
        boolean folderExistInDb = existsFolderInfos.stream().anyMatch(f -> folderBoxEnum.getKey().equals(f.getFolderType()));
        if (!folderExist && !folderExistInDb) {
            Folder folder = findFolder(store, folderBoxEnum);
            if (Objects.isNull(folder)) {
                log.error("邮箱账号{}未找到--{}文件夹", accountNo, folderBoxEnum.getValue());
                return;
            }
            FolderInfo folderInfo = new FolderInfo();
            folderInfo.setFolderId(IdWorker.getId());
            folderInfo.setFolderName(folder.getName());
            folderInfo.setFolderFullName(folder.getFullName());
            folderInfo.setFolderType(folderBoxEnum.getKey());
            // 设置文件夹排序字段
            folderInfo.setFolderOrder(getFolderOrder(folderBoxEnum.getKey(), folder.getName()));
            allFolders.add(folderInfo);
        }
    }

    /**
     * 检查文件夹是否存在
     *
     * @param store         邮箱的连接对象
     * @param allFolders    所有文件夹列表
     * @param folderBoxEnum 文件夹类型
     * @param accountNo     邮箱账号
     */
    private Folder addFolderIfAbsent(Store store, List<Folder> allFolders, MailFolderBoxEnum folderBoxEnum, String accountNo) throws MessagingException {
        // 检查文件夹是否存在
        Set<String> folderList;
        switch (folderBoxEnum) {
            case JUNK -> folderList = MailBoxConstant.FOLDER_JUNK;
            case SEND -> folderList = MailBoxConstant.FOLDER_SENT;
            case INBOX -> folderList = MailBoxConstant.FOLDER_INBOX;
            default -> folderList = new HashSet<>();
        }
        boolean folderExist = allFolders.stream().anyMatch(f -> folderList.contains(f.getName()));
        if (!folderExist) {
            Folder folder = findFolder(store, folderBoxEnum);
            if (Objects.nonNull(folder)) {
                return folder;
            }
            log.error("邮箱账号{}未找到--{}文件夹", accountNo, folderBoxEnum.getValue());
        }
        return null;
    }

    /**
     * 递归获取所有文件夹
     *
     * @param parentFolder 父文件夹
     * @param allFolders   所有文件夹列表
     * @throws MessagingException 邮件异常
     */
    // 新增方法，添加一个Set参数用于跟踪已处理的文件夹
    private void getAllFoldersInfoRecursive(Folder parentFolder,
                                            List<FolderInfo> allFolders,
                                            Map<String, FolderInfo> folderInfoMap,
                                            Set<String> processedFolders) throws MessagingException {
        try {
            // 获取文件夹完整路径作为唯一标识
            String folderFullName = parentFolder.getFullName();
            // 检查是否已处理过该文件夹，避免循环
            if (processedFolders.contains(folderFullName)) {
                log.warn("检测到循环引用的文件夹，已跳过: {}", folderFullName);
                return;
            }
            // 将当前文件夹添加到已处理集合
            processedFolders.add(folderFullName);
            // 获取子文件夹
            Folder[] subFolders = parentFolder.list();
            for (Folder folder : subFolders) {
                // 检查文件夹是否可以包含邮件
                if (folder instanceof IMAPFolder imapFolder) {
                    String subFolderFullName = imapFolder.getFullName();

                    // 额外检查子文件夹是否已处理
                    if (processedFolders.contains(subFolderFullName)) {
                        log.debug("检测到循环引用的子文件夹，已跳过: {}", subFolderFullName);
                        continue;
                    }
                    if ((folder.getType() & Folder.HOLDS_MESSAGES) != 0) {
                        log.debug("获取到文件夹 name = {} type = {} attr = {}",
                                subFolderFullName, imapFolder.getType(), imapFolder.getAttributes());
                        if (!imapFolder.isOpen()) {
                            imapFolder.open(Folder.READ_ONLY);
                        }
                        convert2FolderInfo(imapFolder, allFolders, folderInfoMap);
                        imapFolder.close(false);
                    }
                    // 如果文件夹可以包含子文件夹，递归获取
                    if ((folder.getType() & Folder.HOLDS_FOLDERS) != 0) {
                        // 递归时传递已处理文件夹集合
                        getAllFoldersInfoRecursive(imapFolder, allFolders, folderInfoMap, processedFolders);
                    }
                }
            }
            // 处理完成后从集合中移除，允许其他路径访问该文件夹
            processedFolders.remove(folderFullName);
        } catch (MessagingException e) {
            log.warn("获取文件夹子目录失败: {}", parentFolder.getFullName(), e);
        } finally {
            // 关闭连接
            if (parentFolder.isOpen()) {
                try {
                    parentFolder.close(false);
                    log.debug("已关闭文件夹: {}", parentFolder.getFullName());
                } catch (MessagingException e) {
                    log.error("关闭文件夹失败: {}", parentFolder.getFullName(), e);
                }
            }
        }
    }

    private void convert2FolderInfo(IMAPFolder imapFolder, List<FolderInfo> allFolders, Map<String, FolderInfo> folderInfoMap) throws MessagingException {
        String folderName = imapFolder.getName();
        String fullName = imapFolder.getFullName();
        FolderInfo folderInfo;
        if (folderInfoMap.containsKey(fullName)) {
            return;
        } else {
            folderInfo = new FolderInfo();
            folderInfo.setFolderId(IdWorker.getId());
            folderInfo.setFolderName(folderName);
            folderInfo.setFolderFullName(fullName);
            folderInfo.setFolderType(MailFolder.getFolderType(fullName, imapFolder));
            folderInfo.setLastSyncUid(MailFolder.getMinUid(imapFolder));
            // 已存在的文件夹 增加本次新加的 防止重复
            folderInfoMap.put(fullName, folderInfo);
        }
        if (MailFolderBoxEnum.DRAFT.getKey().equals(folderInfo.getFolderType()) || MailFolderBoxEnum.DELETED.getKey().equals(folderInfo.getFolderType())) {
            // 忽略草稿箱和已删除
            return;
        }

        // 设置文件夹排序字段
        folderInfo.setFolderOrder(getFolderOrder(folderInfo.getFolderType(), folderName));

        if (imapFolder.getParent() != null) {
            allFolders.stream().filter(f -> {
                try {
                    return f.getFolderFullName().equals(imapFolder.getParent().getFullName());
                } catch (MessagingException e) {
                    log.warn("获取文件夹父目录失败: {}", imapFolder.getFullName(), e);
                    return false;
                }
            }).findFirst().ifPresent(f -> folderInfo.setParentFolderId(f.getFolderId()));
        }
        allFolders.add(folderInfo);
    }

    @Override
    public List<Folder> getFolders(MailAuthInfo mailAuthInfo) throws MessagingException {
        // 1：初始化默认参数
        Properties props = MailSessionUtil.getProps(mailAuthInfo);

        // 2：获取连接
        Session session = Session.getInstance(props);
        session.setDebug(false);

        // 3：获取Store对象
        store = session.getStore(mailAuthInfo.getProtocol());
        // 连接邮箱服务器
        AtomicInteger retryCount = new AtomicInteger(1);
        doConnection(mailAuthInfo, retryCount, 3);

        List<Folder> allFolders = Lists.newArrayList();

        // 获取默认文件夹（根文件夹）
        try {
            Folder defaultFolder = store.getDefaultFolder();
            // 递归获取所有文件夹
            getAllFoldersRecursive(defaultFolder, allFolders, new HashSet<>());
            addFolderIfAbsent(store, allFolders, MailFolderBoxEnum.INBOX, mailAuthInfo.getUser());
            addFolderIfAbsent(store, allFolders, MailFolderBoxEnum.SEND, mailAuthInfo.getUser());
            addFolderIfAbsent(store, allFolders, MailFolderBoxEnum.JUNK, mailAuthInfo.getUser());
        } catch (MessagingException e) {
            log.error("获取邮箱文件夹失败, accountInfo: {}", mailAuthInfo, e);
            throw e;
        } finally {
            // 关闭连接
            closeStore();
        }
        return allFolders;
    }

    private void getAllFoldersRecursive(Folder parentFolder, List<Folder> allFolders, Set<String> processedFolders) throws MessagingException {
        // 检查是否已处理过该文件夹，避免循环
        String folderFullName = parentFolder.getFullName();
        // 检查是否已处理过该文件夹，避免循环
        if (processedFolders.contains(folderFullName)) {
            log.warn("检测到循环引用的文件夹，已跳过: {}", folderFullName);
            return;
        }
        // 将当前文件夹添加到已处理集合
        processedFolders.add(folderFullName);
        try {
            // 获取子文件夹
            Folder[] subFolders = parentFolder.list();
            for (Folder folder : subFolders) {
                // 检查文件夹是否可以包含邮件
                if (folder instanceof IMAPFolder imapFolder) {
                    String subFolderFullName = imapFolder.getFullName();

                    // 额外检查子文件夹是否已处理
                    if (processedFolders.contains(subFolderFullName)) {
                        log.debug("检测到循环引用的子文件夹，已跳过: {}", subFolderFullName);
                        continue;
                    }
                    if ((folder.getType() & Folder.HOLDS_MESSAGES) != 0) {
                        log.debug("获取到文件夹 name = {} type = {} attr = {}", folder.getFullName(), folder.getType(), imapFolder.getAttributes());
                        allFolders.add(folder);
                    }
                    // 如果文件夹可以包含子文件夹，递归获取
                    if ((folder.getType() & Folder.HOLDS_FOLDERS) != 0) {
                        getAllFoldersRecursive(folder, allFolders, processedFolders);
                    }
                }
            }
        } catch (MessagingException e) {
            log.warn("获取文件夹子目录失败: {}", parentFolder.getFullName(), e);
        }
    }

    private void doConnection(MailAuthInfo mailAuthInfo, AtomicInteger retryCount, int maxReceiveRetryCount) {
        try {
            store.connect(mailAuthInfo.getUser(), mailAuthInfo.getAuthCode());
            if (store instanceof IMAPStore imapStore) {
                // 客户端在登录 IMAP 服务器后，主动向服务器发送一些身份信息（客户端类型、版本、厂商等），帮助服务器识别客户端来源。 如果没有发送，服务器可能会拒绝连接或者限制功能。
                imapStore.id(ImapStoreIdMap.STORE_MAP);
            }
        } catch (MessagingException e) {
            // 重试次数递增
            // 重试次数小于5次
            if (retryCount.get() < maxReceiveRetryCount) {
                // 获取失败后 每次休眠时间double 第一次1s 第二次2s 第三次3s... 至多4s 因为服务器连接失败或拒绝连接后 一般都有恢复间隔
                ThreadUtil.sleep(retryCount.get(), TimeUnit.SECONDS);
                log.warn("mail server connection retry! user = {} retryCount = {}", mailAuthInfo.getUser(), retryCount.get());
                retryCount.getAndIncrement();
                doConnection(mailAuthInfo, retryCount, maxReceiveRetryCount);
                return;
            }
            // 重试5次后 未连接成功 抛出异常
            log.error("mail server connection failed accountInfo = {} retryCount = {}", mailAuthInfo, retryCount.get(), e);
            if (e.getNextException() instanceof UnknownHostException) {
                throw new ServiceException(MailErrorCode.MAIL_RECEIVE_UNKNOWN_HOST_ERROR);
            }
            if (e.getNextException() instanceof ConnectException) {
                throw new ServiceException(MailErrorCode.MAIL_RECEIVE_CONNECT_TIMEOUT_ERROR);
            }
            if (e.getNextException() instanceof SocketTimeoutException) {
                throw new ServiceException(MailErrorCode.MAIL_RECEIVE_UNKNOWN_PORT_ERROR);
            }
            if (e instanceof AuthenticationFailedException) {
                throw new ServiceException(MailErrorCode.MAIL_AUTH_ERROR);
            }
            if (mailAuthInfo.getProtocol().contains("pop3")) {
                throw new ServiceException(MailErrorCode.MAIL_HOST_POP3_ERROR);
            }
            throw new ServiceException(MailErrorCode.MAIL_CONNECTION_ERROR);
        }
    }

    @Override
    public void closeStore() {
        if (currentFolder != null && currentFolder.isOpen()) {
            try {
                currentFolder.close(false);
            } catch (MessagingException e) {
                log.error("folder close error", e);
            }
        }
        if (store != null && store.isConnected()) {
            try {
                // 关闭连接对象
                store.close();
            } catch (MessagingException e) {
                log.error("store close error", e);
            }
        }
    }

    /**
     * 设置当前IMAP文件夹
     *
     * @param folder IMAP文件夹
     */
    public void setCurrentFolder(Folder folder) {
        if (folder instanceof IMAPFolder imapFolder) {
            this.currentFolder = imapFolder;
        }
    }

    /**
     * 获取文件夹的UID有效性值
     *
     * @return UID有效性值
     * @throws MessagingException 邮件异常
     */
    public long getUIDValidity() throws MessagingException {
        if (currentFolder == null) {
            throw new MessagingException("当前文件夹未设置");
        }
        return currentFolder.getUIDValidity();
    }

    /**
     * 获取下一个UID值
     *
     * @return 下一个UID值
     * @throws MessagingException 邮件异常
     */
    public long getUIDNext() throws MessagingException {
        if (currentFolder == null) {
            throw new MessagingException("当前文件夹未设置");
        }
        long uidNext = currentFolder.getUIDNext();
        if (-1 == uidNext) {
            log.debug("邮箱服务器返回UIDNext=-1，使用备用方法计算: folder={}", currentFolder.getFullName());
            return getNextUidOptimized();
        }
        return uidNext;
    }

    /**
     * 获取下一个UID值（优化版本）
     * 优先使用最后一条邮件的UID来计算，避免获取所有邮件
     *
     * @return 下一个UID值
     * @throws MessagingException 邮件异常
     */
    public long getNextUidOptimized() throws MessagingException {
        if (currentFolder == null) {
            throw new MessagingException("当前文件夹未设置");
        }

        UIDFolder uidFolder = currentFolder;
        int messageCount = currentFolder.getMessageCount();

        // 如果文件夹为空，返回1
        if (messageCount == 0) {
            log.debug("文件夹为空，返回UID=1: folder={}", currentFolder.getFullName());
            return 1;
        }

        try {
            // 优化：只获取最后一条邮件的UID，避免获取所有邮件
            Message lastMessage = currentFolder.getMessage(messageCount);
            long lastUid = uidFolder.getUID(lastMessage);

            if (lastUid > 0) {
                log.debug("通过最后一条邮件计算UID: folder={}, lastUid={}, nextUid={}",
                        currentFolder.getFullName(), lastUid, lastUid + 1);
                return lastUid + 1;
            }
        } catch (MessagingException e) {
            log.warn("获取最后一条邮件UID失败，使用备用方法: folder={}, error={}",
                    currentFolder.getFullName(), e.getMessage());
        }

        // 备用方法：使用原有的获取所有邮件UID的方法
        log.info("使用兜底方案获取下一个UID值");
        return getNextUid();
    }

    /**
     * 获取下一个UID值
     * 当邮箱服务器不支持UIDNEXT扩展或返回-1时使用此方法
     *
     * @return 下一个UID值，如果文件夹为空则返回1
     * @throws MessagingException 邮件异常
     */
    public long getNextUid() throws MessagingException {
        if (currentFolder == null) {
            throw new MessagingException("当前文件夹未设置");
        }
        // 确保该文件夹是 UIDFolder
        UIDFolder uidFolder = currentFolder;
        // 获取所有邮件的 UID
        Message[] messages = currentFolder.getMessages();
        List<Long> uids = new ArrayList<>();
        // 遍历邮件数组，获取每个邮件的 UID
        Arrays.stream(messages).parallel().forEach(message -> {
            if (message instanceof MimeMessage) {
                // 获取邮件的 UID
                try {
                    long uid = uidFolder.getUID(message);
                    uids.add(uid);
                } catch (MessagingException e) {
                    log.error("获取邮件 UID 出错");
                }
            }
        });
        // 如果没有邮件，返回 1（符合IMAP协议规范，第一个邮件的UID从1开始）
        if (uids.isEmpty()) {
            return 1;
        }
        // 排序 UID
        Collections.sort(uids);
        // 返回最大 UID
        return uids.get(uids.size() - 1) + 1;
    }

    /**
     * 获取最小的Uid
     */
    public long getMinUid() {
        return getMinUid(currentFolder);
    }

    /**
     * 获取uid指定范围的邮件
     *
     * @param start UID起始位置
     * @param end   UID结束位置
     * @return 邮件数组
     * @throws MessagingException 邮件异常
     */
    public Message[] getMessagesByUID(int start, int end) throws MessagingException {
        if (currentFolder == null) {
            throw new MessagingException("当前文件夹未设置");
        }
        return currentFolder.getMessagesByUID(start, end);
    }

    /**
     * 获取指定范围的邮件
     *
     * @param start 起始位置
     * @param end   结束位置
     * @return 邮件数组
     * @throws MessagingException 邮件异常
     */
    public Message[] getMessages(int start, int end) throws MessagingException {
        if (currentFolder == null) {
            throw new MessagingException("当前文件夹未设置");
        }
        return currentFolder.getMessages(start, end);
    }

    public boolean isOpen() throws MessagingException {
        if (currentFolder == null) {
            throw new MessagingException("当前文件夹未设置");
        }
        return currentFolder.isOpen();
    }


    public void open(int mode) throws MessagingException {
        if (currentFolder == null) {
            throw new MessagingException("当前文件夹未设置");
        }
        currentFolder.open(mode);
    }


    public Folder getFolder() {
        return currentFolder;
    }

}
