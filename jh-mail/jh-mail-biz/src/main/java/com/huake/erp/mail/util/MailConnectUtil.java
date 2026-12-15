package com.huake.erp.mail.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.mail.folder.FolderInfo;
import com.huake.erp.mail.folder.MailFolder;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.sun.mail.imap.IMAPFolder;
import lombok.Getter;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.junit.Test;

import javax.mail.FetchProfile;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.Session;
import javax.mail.Store;
import javax.mail.search.ComparisonTerm;
import javax.mail.search.OrTerm;
import javax.mail.search.ReceivedDateTerm;
import javax.mail.search.SentDateTerm;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 邮件连接工具类
 * 提供邮件服务器连接和文件夹操作的功能
 *
 * @author 杨海生
 * @since 2025-11-8
 */
@Slf4j
public class MailConnectUtil {
    private static final int DEFAULT_FETCH_COUNT = 10; // 默认同步邮件数量
    private static final int MAX_FETCH_COUNT = 1000; // 安全上限，避免一次拉取过多


    /**
     * 创建邮箱连接并打开指定文件夹
     *
     * @param folderName 要打开的文件夹名称
     * @return 包含Store和Folder的连接信息
     * @throws Exception 连接失败时抛出异常
     */
    @SneakyThrows
    public static MailConnection createMailConnection(String folderName) {
        Store store = getQQStore();

        // 打开指定文件夹
        IMAPFolder folder = (IMAPFolder) store.getFolder(folderName);
        folder.open(Folder.READ_ONLY);

        log.info("成功打开文件夹: {}，邮件总数: {}", folderName, folder.getMessageCount());

        return new MailConnection(store, folder);
    }


    @SneakyThrows
    public static MailConnection createGMailConnection(String folderName) {
        Store store = getGmailStore();

        // 打开指定文件夹
        IMAPFolder folder = (IMAPFolder) store.getFolder(folderName);
        folder.open(Folder.READ_ONLY);

        log.info("成功打开文件夹: {}，邮件总数: {}", folderName, folder.getMessageCount());

        return new MailConnection(store, folder);
    }


    @SneakyThrows
    @NotNull
    public static Store getQQStore() {
        // QQ邮箱配置
        String host = "imap.qq.com";
        int port = 993;
        String username = "1292258400@qq.com";
        String password = System.getenv("QQ_MAIL_PASSWORD"); // 从环境变量获取授权码

        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("QQ邮箱密码未配置，请设置环境变量 QQ_MAIL_PASSWORD");
        }

        log.info("开始连接QQ邮箱服务器...");

        // 配置IMAP连接属性
        Properties props = new Properties();
        props.setProperty("mail.store.protocol", "imaps");
        props.setProperty("mail.imaps.host", host);
        props.setProperty("mail.imaps.port", String.valueOf(port));
        props.setProperty("mail.imaps.ssl.enable", "true");
        props.setProperty("mail.imaps.ssl.trust", "*");

        // 创建会话并连接
        Session session = Session.getInstance(props);
        Store store = session.getStore("imaps");
        store.connect(host, username, password);

        log.info("成功连接到邮箱服务器");
        return store;
    }


    @SneakyThrows
    @NotNull
    public static Store getGmailStore() {
        // QQ邮箱配置
        String host = "74.125.24.109";
        int port = 993;
        String username = "haishengsuc@gmail.com";
        String password = "cervuziqnxdbpuvj";

        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Gamail邮箱密码未配置，请设置环境变量 QQ_MAIL_PASSWORD");
        }

        log.info("开始连接Gmail邮箱服务器...");

        // 配置IMAP连接属性
        Properties props = new Properties();
        props.setProperty("mail.store.protocol", "imaps");
        props.setProperty("mail.imaps.host", host);
        props.setProperty("mail.imaps.port", String.valueOf(port));
        props.setProperty("mail.imaps.ssl.enable", "true");
        props.setProperty("mail.imaps.ssl.trust", "*");

        // 启用压缩功能，减少网络传输数据量
//        props.setProperty("mail.imaps.compress.enable", "true");
        // 设置超时时间
        props.setProperty("mail.imaps.connectiontimeout", "60000");
        props.setProperty("mail.imaps.timeout", "60000");
        // 启用部分获取，提高性能
        props.setProperty("mail.imaps.partialfetch", "false");
        // 设置fetch大小
        props.setProperty("mail.imaps.fetchsize", "1048576");
        // 启用组合命令，提高IMAP操作性能
        props.setProperty("mail.imap.enable-combined-commands", "true");

        // 创建会话并连接
        Session session = Session.getInstance(props);
        Store store = session.getStore("imaps");
        store.connect(host, username, password);

        log.info("成功连接到邮箱服务器（已启用压缩）");
        return store;
    }

    public static IMAPFolder getQQFolder() {
        String folderName = "INBOX";
        MailConnection mailConnection = createMailConnection(folderName);
        return mailConnection.getFolder();
    }

    public static IMAPFolder getCDFolder() {
        String folderName = "INBOX";
        MailConfig mailConfig = new MailConfig("QQ邮箱", "imap.mxhichina.com", 993, "chandao@ideerso.com", "Gqilu2022", "imap");
        MailConnection connectionWithConfig = createMailConnectionWithConfig(mailConfig, folderName);
        return connectionWithConfig.getFolder();
    }

    public static IMAPFolder get263Folder() {
        String folderName = "INBOX";
        MailConfig mailConfig = new MailConfig("263邮箱", "imap.263.net", 993, "sunxk@263.net", "S123QAZ", "imap");
        MailConnection connectionWithConfig = createMailConnectionWithConfig(mailConfig, folderName);
        return connectionWithConfig.getFolder();
    }

    /**
     * 测试单个邮箱服务商的最大连接数
     *
     * @param config 邮箱配置信息
     */
    private static void testSingleMailProviderMaxConnections(MailConfig config) {
        log.info("========================================");
        log.info("开始测试 {} 的最大连接数", config.getName());
        log.info("========================================");

        final int MAX_TEST_CONNECTIONS = 1000; // 最大测试连接数
        final int THREAD_POOL_SIZE = 50;     // 线程池大小

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
        CountDownLatch latch = new CountDownLatch(MAX_TEST_CONNECTIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        List<MailConnection> connections = new ArrayList<>();

        long startTime = System.currentTimeMillis();

        // 并发创建连接
        for (int i = 0; i < MAX_TEST_CONNECTIONS; i++) {
            final int connectionIndex = i + 1;

            executor.submit(() -> {
                try {
                    MailConnection connection = createMailConnectionWithConfig(config, "INBOX");

                    synchronized (connections) {
                        connections.add(connection);
                    }

                    successCount.incrementAndGet();

                    if (connectionIndex % 5 == 0) {
                        log.info("{} - 成功创建第 {} 个连接", config.getName(), connectionIndex);
                    }

                } catch (Exception e) {
                    failCount.incrementAndGet();
                    log.warn("{} - 第 {} 个连接创建失败: {}", config.getName(), connectionIndex, e.getMessage());
                } finally {
                    latch.countDown();
                }
            });
        }

        try {
            // 等待所有连接尝试完成
            latch.await();

            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;

            // 输出测试结果
            log.info("{} 连接测试结果:", config.getName());
            log.info("  总测试连接数: {}", MAX_TEST_CONNECTIONS);
            log.info("  成功连接数: {}", successCount.get());
            log.info("  失败连接数: {}", failCount.get());
            log.info("  成功率: {}%", String.format("%.2f", successCount.get() * 100.0 / MAX_TEST_CONNECTIONS));
            log.info("  总耗时: {} ms", duration);
            log.info("  平均每个连接耗时: {} ms", duration / MAX_TEST_CONNECTIONS);

            // 关闭所有成功的连接
            log.info("开始关闭 {} 的所有连接...", config.getName());

            synchronized (connections) {
                for (MailConnection connection : connections) {
                    try {
                        long l = System.currentTimeMillis();
                        connection.close();
                        log.info("关闭连接耗时: {} ms", System.currentTimeMillis() - l);
                    } catch (Exception e) {
                        log.warn("关闭连接时出错: {}", e.getMessage());
                    }
                }
            }
            while (true) {
                if (connections.isEmpty()) {
                    break;
                }
            }
            log.info("{} 的 {} 个连接已全部关闭", config.getName(), connections.size());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("{} 连接测试被中断", config.getName());
        } finally {
            executor.shutdown();
        }
    }

    /**
     * 使用指定配置创建邮箱连接
     *
     * @param config     邮箱配置
     * @param folderName 文件夹名称
     * @return 邮箱连接
     * @throws Exception 连接失败时抛出异常
     */
    @SneakyThrows
    private static MailConnection createMailConnectionWithConfig(MailConfig config, String folderName) {

        MailAuthInfo mailAuthInfo = new MailAuthInfo();
        mailAuthInfo.setHost(config.getHost());
        mailAuthInfo.setPort(config.getPort());
        mailAuthInfo.setUser(config.getUsername());
        mailAuthInfo.setAuthCode(config.getPassword());
        mailAuthInfo.setProtocol(config.getProtocol());
        // 是否启用ssl
        mailAuthInfo.setImapEnableSsl(true);
        mailAuthInfo.setPopEnableSsl(true);
        mailAuthInfo.setSmtpEnableSsl(true);
        mailAuthInfo.setSmtpEnableSsl(true);
        mailAuthInfo.setFolderFullName(folderName);
        // 创建会话并连接
        Folder folder = new MailFolder().getFolder(mailAuthInfo);
        return new MailConnection(folder.getStore(), (IMAPFolder) folder);
    }

    @SneakyThrows
    public static MailConnection createMailConnectionWithConfig(MailConfig config) {

        MailAuthInfo mailAuthInfo = new MailAuthInfo();
        mailAuthInfo.setHost(config.getHost());
        mailAuthInfo.setPort(config.getPort());
        mailAuthInfo.setUser(config.getUsername());
        mailAuthInfo.setAuthCode(config.getPassword());
        mailAuthInfo.setProtocol(config.getProtocol());
        // 是否启用ssl
        mailAuthInfo.setImapEnableSsl(true);
        mailAuthInfo.setPopEnableSsl(true);
        mailAuthInfo.setSmtpEnableSsl(true);
        mailAuthInfo.setSmtpEnableSsl(true);
        // 创建会话并连接
        Store store = new MailFolder().getStore(mailAuthInfo, 0);
        return new MailConnection(store, null);
    }

    /**
     * 主方法，用于直接运行连接测试
     */
    public static void main(String[] args) throws Exception {
        if (args == null || args.length < 2) {
            System.out.println("用法: java -jar jh-mail-biz-jar-with-dependencies.jar <同步邮件数> <EML保存目录>");
            System.out.println("示例: java -jar jh-mail-biz-jar-with-dependencies.jar 10 /data/eml/gmail");
            return;
        }
        int fetchCount;
        try {
            fetchCount = Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            System.out.println("第一个参数<同步邮件数>必须是整数，例如: 10");
            return;
        }
        if (fetchCount <= 0) {
            fetchCount = DEFAULT_FETCH_COUNT;
        }
        if (fetchCount > MAX_FETCH_COUNT) {
            fetchCount = MAX_FETCH_COUNT;
        }
        String emlDir = args[1];
        cn.hutool.core.io.FileUtil.mkdir(emlDir);
        testGmailReceiveAndSaveEml(fetchCount, emlDir);
    }

    /**
     * 通过UID循环获取邮件，对比数量
     */
    private static void testGetMessagesByUID(IMAPFolder folder) {
        try {
            // 获取UID范围
            long uidNext = folder.getUIDNext();
            System.out.println("UIDNext: " + uidNext);

            // 获取UID有效性
            long uidValidity = folder.getUIDValidity();
            System.out.println("UIDValidity: " + uidValidity);

            // 循环每个UID，逐个获取邮件并计数
            int uidCount = 0;
            Date earliestDate = null;
            Date latestDate = null;
            System.out.println("开始循环UID从1到" + (uidNext - 1) + "...");

            for (long uid = 1; uid < uidNext; uid++) {
                try {
                    Message message = folder.getMessageByUID(uid);
                    if (message != null) {
                        uidCount++;

                        // 记录时间范围
                        try {
                            Date sentDate = message.getSentDate();
                            if (sentDate != null) {
                                if (earliestDate == null || sentDate.before(earliestDate)) {
                                    earliestDate = sentDate;
                                }
                                if (latestDate == null || sentDate.after(latestDate)) {
                                    latestDate = sentDate;
                                }
                            }
                        } catch (Exception e) {
                            // 忽略时间获取错误
                        }

                        if (uidCount % 10 == 0) {
                            System.out.println("已找到 " + uidCount + " 封邮件，当前UID: " + uid);
                        }
                    }
                } catch (Exception e) {
                    // UID不存在或其他错误，继续下一个
                }
            }

            System.out.println("通过UID循环获取到的邮件总数: " + uidCount);
            if (earliestDate != null && latestDate != null) {
                System.out.println("UID方式获取的最早邮件时间: " + earliestDate);
                System.out.println("UID方式获取的最新邮件时间: " + latestDate);
            }

        } catch (Exception e) {
            System.out.println("通过UID获取邮件时出错: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void testDnsParse() throws UnknownHostException {
        InetAddress address = InetAddress.getByName("smtp.gmail.com");
        System.out.println(address);
    }

    /**
     * 测试Gmail收取inbox邮件并保存为eml文件
     */
    @SneakyThrows
    public static void testGmailReceiveAndSaveEml() {
        // 无参包装：采用默认数量与默认目录
        testGmailReceiveAndSaveEml(DEFAULT_FETCH_COUNT, "eml_files/gmail");
    }

    @SneakyThrows
    public static void testGmailReceiveAndSaveEml(int fetchCount, String emlDir) {
        long startTime = System.currentTimeMillis();
        MailConnection gmailConnection = createGMailConnection("INBOX");
        try {
            IMAPFolder folder = gmailConnection.getFolder();
            int totalMessages = folder.getMessageCount();
            log.info("Gmail INBOX邮件总数: {}", totalMessages);

            if (totalMessages == 0) {
                log.warn("INBOX中没有邮件");
                return;
            }

            int safeFetch = Math.min(Math.max(fetchCount, 1), MAX_FETCH_COUNT);
            safeFetch = Math.min(safeFetch, totalMessages);
            Message[] messages = folder.getMessages(totalMessages - safeFetch + 1, totalMessages);

            // 预取邮件内容
            FetchProfile fp = new FetchProfile();
            fp.add(FetchProfile.Item.ENVELOPE);
            fp.add(FetchProfile.Item.CONTENT_INFO);
            folder.fetch(messages, fp);

            // 创建保存目录（兼容 Linux/Windows）
            cn.hutool.core.io.FileUtil.mkdir(emlDir);

            // 保存邮件为 eml 文件
            for (int i = 0; i < messages.length; i++) {
                try {
                    long uid = folder.getUID(messages[i]);
                    String subject = cn.hutool.core.util.StrUtil.blankToDefault(messages[i].getSubject(), "no_subject");
                    subject = cn.hutool.core.io.FileUtil.cleanInvalid(subject);
                    subject = cn.hutool.core.text.StrFormatter.format("{}", subject.length() > 50 ? subject.substring(0, 50) : subject);

                    String fileName = cn.hutool.core.text.StrFormatter.format("{}_{}.eml", uid, subject);
                    String filePath = emlDir + "/" + fileName;

                    try (java.io.FileOutputStream fos = new java.io.FileOutputStream(filePath)) {
                        messages[i].writeTo(fos);
                        log.info("保存邮件 [{}/{}]: UID={}, 主题={}", i + 1, messages.length, uid, subject);
                    }
                } catch (Exception e) {
                    log.error("保存第{}封邮件失败", i + 1, e);
                }
            }

            log.info("Gmail邮件收取完成，共处理{}封邮件", messages.length);
        } finally {
            long endTime = System.currentTimeMillis();
            long totalTime = endTime - startTime;
            log.info("总耗时: {} ms ({}秒)", totalTime, totalTime / 1000.0);
            gmailConnection.close();
        }
    }

    /**
     * 按日期搜索：查找指定日期之前的邮件（包含发送日期或接收日期更早的）
     *
     * @param folder     目标文件夹
     * @param beforeDate 截止日期（不包含该日）
     */
    private static void searchEmailsBeforeDate(IMAPFolder folder, Date beforeDate) {
        try {
            // 同时考虑 SentDate 和 ReceivedDate（部分邮件可能无 SentDate）
            SentDateTerm sentBefore = new SentDateTerm(ComparisonTerm.LT, beforeDate);
            ReceivedDateTerm receivedBefore = new ReceivedDateTerm(ComparisonTerm.LT, beforeDate);
            OrTerm orTerm = new OrTerm(sentBefore, receivedBefore);

            Message[] msgs = folder.search(orTerm);
            System.out.println("2009年前（实际使用 2010-01-01 前）搜索到邮件数量: " + msgs.length);

            if (msgs.length > 0) {
                // 输出最早和最晚的时间用于确认
                Date minDate = null, maxDate = null;
                for (Message m : msgs) {
                    try {
                        Date d = m.getSentDate();
                        if (d == null) {
                            d = m.getReceivedDate();
                        }
                        if (d != null) {
                            if (minDate == null || d.before(minDate)) {
                                minDate = d;
                            }
                            if (maxDate == null || d.after(maxDate)) {
                                maxDate = d;
                            }
                        }
                    } catch (Exception ignore) {
                    }
                }
                if (minDate != null) {
                    System.out.println("搜索结果中最早时间: " + minDate);
                }
                if (maxDate != null) {
                    System.out.println("搜索结果中最晚时间: " + maxDate);
                }
            }
        } catch (Exception e) {
            System.out.println("按日期搜索邮件出错: " + e.getMessage());
        }
    }

    /**
     * 测试单个邮箱文件夹邮件数量
     */
    @Test
    public void testMailFolderCount() {
        try {
            MailConfig mailConfig = new MailConfig("QQ邮箱", "imap.mxhichina.com", 993, "chandao@ideerso.com", "Gqilu2022", "imaps");
            MailConnection connectionWithConfig = createMailConnectionWithConfig(mailConfig, "INBOX");
            IMAPFolder folder = connectionWithConfig.getFolder();
            log.info("邮箱文件夹名称: {} 邮件数量: {}", folder.getName(), folder.getMessageCount());
        } catch (Exception e) {
            log.error("测试单个邮箱文件夹邮件数量失败", e);
        }
    }

    /**
     * 测试单个邮箱文件夹邮件数量
     */
    public void testMailFolderNextUid() {
        try {
            MailConfig mailConfig = new MailConfig("QQ邮箱", "imap.mxhichina.com", 993, "chandao@ideerso.com", "Gqilu2022", "imap");
            MailConnection connectionWithConfig = createMailConnectionWithConfig(mailConfig, "INBOX");
            IMAPFolder folder = connectionWithConfig.getFolder();
            System.out.println(folder.getUIDNext());
            System.out.println(folder.getUIDNext());
            System.out.println(folder.getUIDNext());
            System.out.println(folder.getUIDNext());
        } catch (Exception e) {
            log.error("测试单个邮箱文件夹邮件数量失败", e);
        }
    }

    /**
     * 测试单个邮箱文件夹邮件数量
     */
    @Test
    public void searchAllUids() {
        try {
//            MailConfig mailConfig = new MailConfig("aliyun", "imap.mxhichina.com", 993, "chandao@ideerso.com", "Gqilu2022", "imap"); // ✅
//            MailConfig mailConfig = new MailConfig("263邮箱", "imap.263.net", 993, "sunxk@263.net", "S123QAZ", "imap"); // ✅
//            MailConfig mailConfig = new MailConfig("189邮箱", "imap.189.cn", 993, "18191251227@189.cn", "Zd%1Ul%2r=8Hh!4Z", "imap"); // ✅
//            MailConfig mailConfig = new MailConfig("163邮箱", "imap.163.com", 993, "nieyu0505001@163.com", "GYLWSFSYITXIYZET", "imap"); // ✅
//            MailConfig mailConfig = new MailConfig("Gmail邮箱", "imap.gmail.com", 993, "sunxk68@gmail.com", "tytaduhnibznniju", "imap"); // ✅
            MailConfig mailConfig = new MailConfig("QQ邮箱", "imap.qq.com", 993, "hiccupya@qq.com", "tzutjnshiyqqcjai", "imap"); // ✅
            MailConnection connectionWithConfig = createMailConnectionWithConfig(mailConfig, "INBOX");
            IMAPFolder folder = connectionWithConfig.getFolder();
            Set<Long> uids = MailFolderUidUtil.searchAllUid(folder, 1000);
            MailAuthInfo authInfo = new MailAuthInfo();
            authInfo.setHost(mailConfig.getHost());
            authInfo.setPort(mailConfig.getPort());
            authInfo.setUser(mailConfig.getUsername());
            authInfo.setAuthCode(mailConfig.getPassword());
            authInfo.setProtocol(mailConfig.getProtocol());
            // 是否启用ssl
            authInfo.setImapEnableSsl(true);
            authInfo.setPopEnableSsl(true);
            authInfo.setSmtpEnableSsl(true);
            authInfo.setSmtpEnableSsl(true);
//            Message messageByUID = folder.getMessageByUID(1321);
//            List<MailAllFieldVo> mailReceiveInfos = MailParsingJobTest.syncParseMsg(authInfo, folder,
//                    new HashSet<>(), Lists.newArrayList(messageByUID));
//            Message messageByUID2 = folder.getMessageByUID(1322);
//            List<MailAllFieldVo> mailReceiveInfos2 = MailParsingJobTest.syncParseMsg(authInfo, folder,
//                    new HashSet<>(), Lists.newArrayList(messageByUID2));
            System.out.println("最大uid: " + CollUtil.max(uids));
            System.out.println("最小uid: " + CollUtil.min(uids));
            System.out.println("uids: " + uids.size());
        } catch (Exception e) {
            log.error("测试单个邮箱文件夹邮件数量失败", e);
        }
    }

    /**
     * 测试获取指定文件夹中 lastSyncDate 之后的所有 UID
     */
    public void searchAllUidSinceLastSyncTime() {
        try {
            MailConfig mailConfig = new MailConfig("aliyun", "imap.mxhichina.com", 993, "gitlab@ideerso.com", "Gqilu2022", "imap"); // ✅
//            MailConfig mailConfig = new MailConfig("263邮箱", "imap.263.net", 143, "sunxk@263.net", "S123QAZ", "imap"); // ✅
//            MailConfig mailConfig = new MailConfig("189邮箱", "imap.189.cn", 143, "18191251227@189.cn", "Yn@1Zw%4x@9Dg=9W", "imap"); // ✅
//            MailConfig mailConfig = new MailConfig("163邮箱", "imap.163.com", 993, "nieyu0505001@163.com", "GYLWSFSYITXIYZET", "imap"); // ✅
//            MailConfig mailConfig = new MailConfig("Gmail邮箱", "imap.gmail.com", 993, "haishengsuc@gmail.com", "cervuziqnxdbpuvj", "imaps"); // ✅
            MailConnection connectionWithConfig = createMailConnectionWithConfig(mailConfig, "inbox");
            IMAPFolder folder = connectionWithConfig.getFolder();
            DateTime dateTime = DateUtil.offsetWeek(new Date(), -1);
            System.out.println(dateTime);
            Set<Long> uidsSinceLastSyncTime = MailFolderUidUtil.searchUidSinceLastSyncTime(folder, DateUtil.parse("2025-08-30 13:00:00", "yyyy-MM-dd HH:mm:ss"));
            System.out.println(uidsSinceLastSyncTime);
        } catch (Exception e) {
            log.error("测试获取指定文件夹中 lastSyncDate 之后的所有 UID失败", e);
        }
    }

    /**
     * 测试多个邮箱品牌的最大连接数
     * 通过并发创建连接来测试每个邮箱服务商的连接限制
     */
    public void testMaxConnections() {
        log.info("开始测试邮箱品牌最大连接数...");

        // 配置不同邮箱品牌的连接信息
        List<MailConfig> mailConfigs = new ArrayList<>();

        // QQ邮箱配置
//        mailConfigs.add(new MailConfig("QQ邮箱", "imap.qq.com", 993, "1292258400@qq.com", System.getenv("QQ_MAIL_PASSWORD"), "imaps"));

        //测试阿里云企业邮箱
//         mailConfigs.add(new MailConfig("阿里云企业邮箱", "imap.mxhichina.com", 993, "chandao@ideerso.com", "Gqilu2022", "imap"));

        // 163邮箱配置（示例，需要实际账号）
        // mailConfigs.add(new MailConfig("163邮箱", "imap.163.com", 993, "your163@163.com", "your_password", "imaps"));

        // Gmail配置（示例，需要实际账号）
//         mailConfigs.add(new MailConfig("Gmail", "imap.gmail.com", 993, "haishengsuc@gmail.com", "", "imaps"));

        //263邮箱配置
        mailConfigs.add(new MailConfig("263邮箱", "imap.263.net", 993, "sunxk@263.net", "S123QAZ", "imap"));
        // 新浪邮箱配置（示例，需要实际账号）
        // mailConfigs.add(new MailConfig("新浪邮箱", "imap.sina.com", 993, "your_sina@sina.com", "your_password", "imaps"));

        // 测试每个邮箱品牌
        for (MailConfig config : mailConfigs) {
            testSingleMailProviderMaxConnections(config);

            // 每个邮箱品牌测试完后等待一段时间，避免频繁连接
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        log.info("所有邮箱品牌连接测试完成！");
    }

    @Test
    public void testMailFolder() throws Exception {
        MailConfig mailConfig = new MailConfig("aliyun", "imap.mxhichina.com", 993, "gitlab@ideerso.com", "Gqilu2022", "imap");
        MailAuthInfo authInfo = new MailAuthInfo();
        authInfo.setHost(mailConfig.getHost());
        authInfo.setPort(mailConfig.getPort());
        authInfo.setUser(mailConfig.getUsername());
        authInfo.setAuthCode(mailConfig.getPassword());
        authInfo.setProtocol(mailConfig.getProtocol());
        // 是否启用ssl
        authInfo.setImapEnableSsl(true);
        authInfo.setPopEnableSsl(true);
        authInfo.setSmtpEnableSsl(true);
        authInfo.setSmtpEnableSsl(true);
        List<FolderInfo> allFolderInfos = new MailFolder().getAllFolderInfos(authInfo, null);
        System.out.println(allFolderInfos.size());
        System.out.println(allFolderInfos);
    }

    public void testFolderCount() throws Exception {
        // 先列出所有文件夹，找到发件箱
        MailConnection inboxConnection = createMailConnection("INBOX");
        Store store = inboxConnection.getStore();

        try {
            System.out.println("=== 所有文件夹列表 ===");
            Folder[] folders = store.getDefaultFolder().list("*");
            for (Folder f : folders) {
                System.out.println("文件夹: " + f.getName() + " (全名: " + f.getFullName() + ")");
            }

            // 尝试常见的发件箱名称
            String[] sentFolderNames = {"Sent Messages", "Sent", "已发送", "&XfJT0ZAB-", "INBOX.Sent"};
            IMAPFolder sentFolder = null;

            for (String folderName : sentFolderNames) {
                try {
                    IMAPFolder testFolder = (IMAPFolder) store.getFolder(folderName);
                    if (testFolder.exists()) {
                        sentFolder = testFolder;
                        sentFolder.open(Folder.READ_ONLY);
                        System.out.println("\n找到发件箱: " + folderName);
                        break;
                    }
                } catch (Exception e) {
                    // 继续尝试下一个
                }
            }

            if (sentFolder == null) {
                System.out.println("未找到发件箱，使用INBOX进行测试");
                sentFolder = inboxConnection.getFolder();
            }

            // 检查发件箱邮件数量
            System.out.println("\n=== 发件箱 邮件统计 ===");
            int totalCount = sentFolder.getMessageCount();
            System.out.println("getMessageCount(): " + totalCount);

            Message[] allMessages = sentFolder.getMessages();
            System.out.println("getMessages().length: " + allMessages.length);

            // 检查邮件时间范围
            if (allMessages.length > 0) {
                System.out.println("\n=== 邮件时间范围 ===");
                try {
                    System.out.println("第一封邮件时间: " + allMessages[0].getSentDate());
                    System.out.println("最后一封邮件时间: " + allMessages[allMessages.length - 1].getSentDate());
                } catch (Exception e) {
                    System.out.println("获取邮件时间失败: " + e.getMessage());
                }
            }

            // 通过UID获取邮件数量
            System.out.println("\n=== 通过UID获取邮件 ===");
//            testGetMessagesByUID(sentFolder);

            // 按日期搜索2009年前邮件
            System.out.println("\n=== 按日期搜索：2009年前邮件 ===");
//            searchEmailsBeforeDate(sentFolder, new java.util.GregorianCalendar(2010, java.util.Calendar.JANUARY, 1).getTime());

        } finally {
            inboxConnection.close();
        }
    }

    /**
     * 邮箱连接信息封装类
     */
    @Getter
    public static class MailConnection {
        private final Store store;
        private final IMAPFolder folder;
        private volatile boolean wasConnected = true; // 记录连接初始状态

        MailConnection(Store store, IMAPFolder folder) {
            this.store = store;
            this.folder = folder;
        }


        /**
         * 关闭连接
         */
        public void close() {
            try {
                if (store != null && store.isConnected()) {
                    store.close();
                    log.info("邮箱存储连接已关闭");
                }
            } catch (Exception e) {
                log.warn("关闭邮箱连接时发生错误", e);
            }
        }
    }

    /**
     * 邮箱配置信息
     */
    @Getter
    public static class MailConfig {
        private final String name;
        private final String host;
        private final int port;
        private final String username;
        private final String password;
        private final String protocol;

        public MailConfig(String name, String host, int port, String username, String password, String protocol) {
            this.name = name;
            this.host = host;
            this.port = port;
            this.username = username;
            this.password = password;
            this.protocol = protocol;
        }
    }
}
