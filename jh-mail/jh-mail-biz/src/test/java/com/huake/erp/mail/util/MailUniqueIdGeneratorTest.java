package com.huake.erp.mail.util;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import javax.mail.Message;
import javax.mail.Session;
import javax.mail.internet.MimeMessage;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * MailUniqueIdGenerator 测试类
 * 测试同一封邮件使用 EML 解析生成的 uniqueKey 是否一致
 *
 * @author 杨海生
 * @since 2025-9-11
 */
@Slf4j
class MailUniqueIdGeneratorTest {

    private static final String DEFAULT_FOLDER = "INBOX";
    private static final String OUTPUT_DIR = System.getProperty("user.dir") + "/target/test-eml";
    private static final String FILE_SUFFIX_EML = ".eml";

    /**
     * 测试同一封邮件生成的 uniqueKey 是否一致
     * 参考 MailParsingJobTest#fetchWriteReadParseEml 方法
     */
    @SneakyThrows
    @Test
    void testUniqueKeyConsistency() {
        MailConnectUtil.MailConnection connection = null;
        try {
            // 1) 连接邮件服务器并选取最新一封邮件
            connection = MailConnectUtil.createMailConnection(DEFAULT_FOLDER);
            com.sun.mail.imap.IMAPFolder folder = connection.getFolder();
            int totalCount = folder.getMessageCount();
            Assertions.assertTrue(totalCount > 0, "INBOX 当前没有可用邮件");

            MimeMessage latestMsg = new MimeMessage((MimeMessage)folder.getMessage(totalCount));
            log.info("选择测试邮件 - 主题: {}, 发件人: {}",
                    latestMsg.getSubject(),
                    latestMsg.getFrom() != null && latestMsg.getFrom().length > 0 ? latestMsg.getFrom()[0] : "未知");

            // 2) 第一次生成 uniqueKey（直接从服务器邮件对象）
            String firstUniqueKey = MailUniqueIdGenerator.generateUniqueId(latestMsg);
            log.info("第一次生成的 uniqueKey: {}", firstUniqueKey);

            // 3) 写入本地 .eml 文件
            File dir = FileUtil.mkdir(OUTPUT_DIR);
            String emlName = "mail-unique-test-" + IdUtil.fastSimpleUUID() + FILE_SUFFIX_EML;
            File emlFile = new File(dir, emlName);
            try (FileOutputStream fos = new FileOutputStream(emlFile)) {
                latestMsg.writeTo(fos);
            }
            log.info("已写出 EML 文件: {}", emlFile.getAbsolutePath());
            Assertions.assertTrue(emlFile.exists() && emlFile.length() > 0, ".eml 文件应成功写出并且不为空");

            // 4) 第一次从 EML 文件读取并生成 uniqueKey
            Properties props = new Properties();
            Session session = Session.getInstance(props);
            String secondUniqueKey;
            try (FileInputStream fis = new FileInputStream(emlFile)) {
                MimeMessage emlMsg = new MimeMessage(session, fis);
                secondUniqueKey = MailUniqueIdGenerator.generateUniqueId(emlMsg);
            }
            log.info("第二次生成的 uniqueKey (从EML): {}", secondUniqueKey);

            // 5) 第二次从同一个 EML 文件读取并生成 uniqueKey
            String thirdUniqueKey;
            try (FileInputStream fis = new FileInputStream(emlFile)) {
                MimeMessage emlMsg = new MimeMessage(session, fis);
                thirdUniqueKey = MailUniqueIdGenerator.generateUniqueId(emlMsg);
            }
            log.info("第三次生成的 uniqueKey (从EML): {}", thirdUniqueKey);

            // 6) 验证三次生成的 uniqueKey 是否一致
            Assertions.assertEquals(firstUniqueKey, secondUniqueKey,
                    "服务器邮件对象和EML文件生成的uniqueKey应该一致");
            Assertions.assertEquals(secondUniqueKey, thirdUniqueKey,
                    "同一个EML文件多次解析生成的uniqueKey应该一致");
            Assertions.assertEquals(firstUniqueKey, thirdUniqueKey,
                    "所有方式生成的uniqueKey都应该一致");

            log.info("✅ 测试通过：同一封邮件生成的uniqueKey完全一致");

            // 7) 清理测试文件
            if (emlFile.exists()) {
                emlFile.delete();
                log.info("已清理测试文件: {}", emlFile.getName());
            }

        } finally {
            if (connection != null) {
                connection.close();
            }
        }
    }

    /**
     * 测试指定百分比范围的邮件 uniqueKey 生成一致性
     *
     * @param startPercentage 开始百分比 (0-100)
     * @param endPercentage   结束百分比 (0-100)
     * @param maxTestCount    最大测试邮件数量
     */
    @SneakyThrows
    private void testMailsUniqueKeyConsistencyByPercentage(double startPercentage, double endPercentage, int maxTestCount) {
        MailConnectUtil.MailConnection connection = null;
        try {
            // 1) 连接邮件服务器
            connection = MailConnectUtil.createMailConnection(DEFAULT_FOLDER);
            com.sun.mail.imap.IMAPFolder folder = connection.getFolder();
            int totalCount = folder.getMessageCount();
            Assertions.assertTrue(totalCount > 0, "INBOX 当前没有可用邮件");

            // 2) 计算邮件范围
            int startIndex = Math.max(1, (int) Math.ceil(totalCount * startPercentage / 100.0));
            int endIndex = Math.min(totalCount, (int) Math.floor(totalCount * endPercentage / 100.0));

            // 确保范围有效
            if (startIndex > endIndex) {
                int temp = startIndex;
                startIndex = endIndex;
                endIndex = temp;
            }

            int rangeCount = endIndex - startIndex + 1;
            int actualTestCount = Math.min(maxTestCount, rangeCount);

            log.info("邮件总数: {}, 测试范围: {}%-{}% (第{}封到第{}封), 实际测试: {}封",
                    totalCount, startPercentage, endPercentage, startIndex, endIndex, actualTestCount);

            // 3) 选择测试邮件（在范围内均匀分布）
            MimeMessage[] messages = selectMessagesInRange(folder, startIndex, endIndex, actualTestCount);

            log.info("开始测试 {} 封邮件的uniqueKey一致性", messages.length);

            File dir = FileUtil.mkdir(OUTPUT_DIR);
            Properties props = new Properties();
            Session session = Session.getInstance(props);

            for (int i = 0; i < messages.length; i++) {
                MimeMessage message = messages[i];
                log.info("=== 测试邮件 {} (编号: {}) ===", i + 1, message.getMessageNumber());
                log.info("主题: {}", message.getSubject());

                // 生成原始 uniqueKey
                String originalUniqueKey = MailUniqueIdGenerator.generateUniqueId(message);

                // 写入 EML 文件
                String emlName = "mail-test-" + i + "-" + IdUtil.fastSimpleUUID() + FILE_SUFFIX_EML;
                File emlFile = new File(dir, emlName);
                try (FileOutputStream fos = new FileOutputStream(emlFile)) {
                    message.writeTo(fos);
                }

                // 从 EML 文件生成 uniqueKey
                String emlUniqueKey;
                try (FileInputStream fis = new FileInputStream(emlFile)) {
                    MimeMessage emlMsg = new MimeMessage(session, fis);
                    emlUniqueKey = MailUniqueIdGenerator.generateUniqueId(emlMsg);
                }

                // 验证一致性
                Assertions.assertEquals(originalUniqueKey, emlUniqueKey,
                        String.format("邮件%d(编号:%d)的uniqueKey应该一致", i + 1, message.getMessageNumber()));

                log.info("邮件 {} uniqueKey: {} ✅", i + 1, originalUniqueKey);

                // 清理文件
                if (emlFile.exists()) {
                    emlFile.delete();
                }
            }

            log.info("✅ {}%-{}% 范围内所有邮件的uniqueKey一致性测试通过", startPercentage, endPercentage);

        } finally {
            if (connection != null) {
                connection.close();
            }
        }
    }

    /**
     * 在指定范围内选择邮件（均匀分布）
     */
    private MimeMessage[] selectMessagesInRange(com.sun.mail.imap.IMAPFolder folder, int startIndex, int endIndex, int count) throws Exception {
        // 均匀分布选择邮件
        MimeMessage[] selectedMessages = new MimeMessage[count];
        int rangeSize = endIndex - startIndex + 1;
        if (count >= rangeSize) {
            // 如果要测试的数量大于等于范围大小，返回整个范围

            Message[] messages = folder.getMessages(startIndex, endIndex);
            for (int i = 0; i < messages.length; i++) {
                Message message = messages[i];
                selectedMessages[i] = new MimeMessage((MimeMessage)message);
            }
            return selectedMessages;
        }

        for (int i = 0; i < count; i++) {
            int messageIndex = startIndex + (i * rangeSize) / count;
            selectedMessages[i] = new MimeMessage((MimeMessage)folder.getMessage(messageIndex));
        }

        return selectedMessages;
    }

    /**
     * 测试前10%的邮件 uniqueKey 生成一致性
     */
    @Test
    void testFirst10PercentMailsUniqueKeyConsistency() {
        testMailsUniqueKeyConsistencyByPercentage(0, 10, 1);
    }

    /**
     * 测试中间20%-30%的邮件 uniqueKey 生成一致性
     */
    @Test
    void testMiddle20To30PercentMailsUniqueKeyConsistency() {
        testMailsUniqueKeyConsistencyByPercentage(20, 30, 5);
    }

    /**
     * 测试后10%的邮件 uniqueKey 生成一致性
     */
    @Test
    void testLast10PercentMailsUniqueKeyConsistency() {
        testMailsUniqueKeyConsistencyByPercentage(90, 100, 5);
    }

    /**
     * 测试自定义范围的邮件 uniqueKey 生成一致性
     * 可以根据需要修改百分比范围
     */
    @Test
    void testCustomRangeMailsUniqueKeyConsistency() {
        // 测试50%-60%范围的邮件，最多测试3封
        testMailsUniqueKeyConsistencyByPercentage(50, 60, 3);
    }

    /**
     * 测试多个不同百分比范围的邮件 uniqueKey 生成一致性
     * 这个方法会测试多个不同的百分比范围
     */
    @Test
    void testMultipleRangesMailsUniqueKeyConsistency() {
        // 定义要测试的百分比范围
        double[][] ranges = {
                {0, 5},      // 前5%
                {15, 25},    // 15%-25%
                {40, 50},    // 40%-50%
                {75, 85},    // 75%-85%
                {95, 100}    // 后5%
        };

        for (int i = 0; i < ranges.length; i++) {
            double startPercentage = ranges[i][0];
            double endPercentage = ranges[i][1];

            log.info("========== 测试范围 {}: {}%-{}% ==========", i + 1, startPercentage, endPercentage);

            try {
                testMailsUniqueKeyConsistencyByPercentage(startPercentage, endPercentage, 2);
                log.info("范围 {}%-{}% 测试通过 ✅", startPercentage, endPercentage);
            } catch (Exception e) {
                log.error("范围 {}%-{}% 测试失败 ❌", startPercentage, endPercentage, e);
                throw e;
            }
        }

        log.info("🎉 所有百分比范围的uniqueKey一致性测试全部通过！");
    }

    /**
     * 测试随机选择的邮件 uniqueKey 生成一致性
     * 从整个邮箱中随机选择邮件进行测试
     */
    @SneakyThrows
    @Test
    void testRandomMailsUniqueKeyConsistency() {
        MailConnectUtil.MailConnection connection = null;
        try {
            // 1) 连接邮件服务器
            connection = MailConnectUtil.createMailConnection(DEFAULT_FOLDER);
            com.sun.mail.imap.IMAPFolder folder = connection.getFolder();
            int totalCount = folder.getMessageCount();
            Assertions.assertTrue(totalCount > 0, "INBOX 当前没有可用邮件");

            // 2) 随机选择5封邮件进行测试
            int testCount = Math.min(5, totalCount);
            MimeMessage[] messages = new MimeMessage[testCount];

            log.info("邮件总数: {}, 随机选择 {} 封邮件进行测试", totalCount, testCount);

            // 生成随机索引
            java.util.Set<Integer> selectedIndexes = new java.util.HashSet<>();
            java.util.Random random = new java.util.Random();

            while (selectedIndexes.size() < testCount) {
                int randomIndex = random.nextInt(totalCount) + 1; // 邮件编号从1开始
                selectedIndexes.add(randomIndex);
            }

            // 获取随机选择的邮件
            int i = 0;
            for (Integer index : selectedIndexes) {
                messages[i] = new MimeMessage((MimeMessage)folder.getMessage(index));
                log.info("选择邮件编号: {} (主题: {})", index, messages[i].getSubject());
                i++;
            }

            File dir = FileUtil.mkdir(OUTPUT_DIR);
            Properties props = new Properties();
            Session session = Session.getInstance(props);

            // 3) 测试每封邮件的一致性
            for (i = 0; i < messages.length; i++) {
                MimeMessage message = messages[i];
                log.info("=== 测试随机邮件 {} (编号: {}) ===", i + 1, message.getMessageNumber());

                // 生成原始 uniqueKey
                String originalUniqueKey = MailUniqueIdGenerator.generateUniqueId(message);

                // 写入 EML 文件
                String emlName = "mail-random-test-" + i + "-" + IdUtil.fastSimpleUUID() + FILE_SUFFIX_EML;
                File emlFile = new File(dir, emlName);
                try (FileOutputStream fos = new FileOutputStream(emlFile)) {
                    message.writeTo(fos);
                }

                // 从 EML 文件生成 uniqueKey
                String emlUniqueKey;
                try (FileInputStream fis = new FileInputStream(emlFile)) {
                    MimeMessage emlMsg = new MimeMessage(session, fis);
                    emlUniqueKey = MailUniqueIdGenerator.generateUniqueId(emlMsg);
                }

                // 验证一致性
                Assertions.assertEquals(originalUniqueKey, emlUniqueKey,
                        String.format("随机邮件%d(编号:%d)的uniqueKey应该一致", i + 1, message.getMessageNumber()));

                log.info("随机邮件 {} uniqueKey: {} ✅", i + 1, originalUniqueKey);

                // 清理文件
                if (emlFile.exists()) {
                    emlFile.delete();
                }
            }

            log.info("✅ 随机选择的所有邮件uniqueKey一致性测试通过");

        } finally {
            if (connection != null) {
                connection.close();
            }
        }
    }

    /**
     * 测试没有 messageId 的邮件 uniqueKey 生成一致性
     * 这个测试专门针对缺少 Message-ID 头的邮件，验证降级策略的一致性
     */
    @SneakyThrows
    @Test
    void testMailsWithoutMessageIdUniqueKeyConsistency() {
        int maxTestCount = 5; // 最多测试5封没有messageId的邮件
        MailConnectUtil.MailConnection connection = null;
        try {
            // 1) 连接邮件服务器
            connection = MailConnectUtil.createMailConnection(DEFAULT_FOLDER);
            com.sun.mail.imap.IMAPFolder folder = connection.getFolder();
            int totalCount = folder.getMessageCount();
            Assertions.assertTrue(totalCount > 0, "INBOX 当前没有可用邮件");

            log.info("开始扫描邮箱寻找没有 messageId 的邮件，总邮件数: {}", totalCount);

            // 2) 分批扫描邮件，寻找没有 messageId 的邮件
            int batchSize = 50;
            List<MimeMessage> messagesWithoutId = new ArrayList<>();
            int scannedCount = 0;

            for (int start = 1; start <= totalCount && messagesWithoutId.size() < maxTestCount; start += batchSize) {
                int end = Math.min(start + batchSize - 1, totalCount);
                Message[] messages = folder.getMessages(start, end);

                log.info("扫描邮件 {} - {}", start, end);

                for (Message message : messages) {
                    scannedCount++;
                    try {
                        MimeMessage mimeMessage = new MimeMessage((MimeMessage) message);
                        String messageId = mimeMessage.getMessageID();

                        if (messageId == null || messageId.trim().isEmpty()) {
                            messagesWithoutId.add(mimeMessage);
                            log.info("发现没有 messageId 的邮件 #{}: 主题={}, 发件人={}",
                                    message.getMessageNumber(),
                                    message.getSubject(),
                                    message.getFrom() != null && message.getFrom().length > 0 ? message.getFrom()[0] : "未知");

                            if (messagesWithoutId.size() >= maxTestCount) {
                                break;
                            }
                        }
                    } catch (Exception e) {
                        log.warn("检查邮件 {} 的 messageId 时出错", message.getMessageNumber(), e);
                    }
                }
            }

            log.info("扫描完成，共扫描 {} 封邮件，找到 {} 封没有 messageId 的邮件",
                    scannedCount, messagesWithoutId.size());

            if (messagesWithoutId.isEmpty()) {
                log.info("✅ 没有找到缺少 messageId 的邮件，所有邮件都有有效的 messageId");
                return;
            }

            // 3) 测试没有 messageId 的邮件的 uniqueKey 一致性
            File dir = FileUtil.mkdir(OUTPUT_DIR);
            Properties props = new Properties();
            Session session = Session.getInstance(props);

            // 用于收集所有失败的情况
            java.util.List<String> failureReports = new java.util.ArrayList<>();
            int successCount = 0;
            int failureCount = 0;

            for (int i = 0; i < messagesWithoutId.size(); i++) {
                MimeMessage message = messagesWithoutId.get(i);
                log.info("=== 测试没有 messageId 的邮件 {} (编号: {}) ===", i + 1, message.getMessageNumber());
                log.info("主题: {}", message.getSubject());

                try {
                    // 第一次生成 uniqueKey（直接从服务器邮件对象）
                    String firstUniqueKey = MailUniqueIdGenerator.generateUniqueId(message);
                    log.info("第一次生成的 uniqueKey: {}", firstUniqueKey);

                    // 写入 EML 文件
                    String emlName = "mail-no-msgid-test-" + i + "-" + IdUtil.fastSimpleUUID() + FILE_SUFFIX_EML;
                    File emlFile = new File(dir, emlName);
                    try (FileOutputStream fos = new FileOutputStream(emlFile)) {
                        message.writeTo(fos);
                    }

                    // 第二次从 EML 文件生成 uniqueKey
                    String secondUniqueKey;
                    MimeMessage secondEmlMsg;
                    try (FileInputStream fis = new FileInputStream(emlFile)) {
                        secondEmlMsg = new MimeMessage(session, fis);
                        secondUniqueKey = MailUniqueIdGenerator.generateUniqueId(secondEmlMsg);
                    }
                    log.info("第二次生成的 uniqueKey (从EML): {}", secondUniqueKey);

                    // 第三次从同一个 EML 文件生成 uniqueKey
                    String thirdUniqueKey;
                    MimeMessage thirdEmlMsg;
                    try (FileInputStream fis = new FileInputStream(emlFile)) {
                        thirdEmlMsg = new MimeMessage(session, fis);
                        thirdUniqueKey = MailUniqueIdGenerator.generateUniqueId(thirdEmlMsg);
                    }
                    log.info("第三次生成的 uniqueKey (从EML): {}", thirdUniqueKey);

                    // 检查一致性，但不立即断言失败
                    boolean isConsistent = firstUniqueKey.equals(secondUniqueKey) &&
                            secondUniqueKey.equals(thirdUniqueKey) &&
                            firstUniqueKey.equals(thirdUniqueKey);

                    if (isConsistent) {
                        log.info("没有 messageId 的邮件 {} uniqueKey 一致性验证通过 ✅", i + 1);
                        successCount++;
                    } else {
                        log.error("没有 messageId 的邮件 {} uniqueKey 不一致 ❌", i + 1);
                        failureCount++;

                        // 详细分析不一致的原因
                        String failureReport = analyzeUniqueKeyInconsistency(
                                message, secondEmlMsg, thirdEmlMsg,
                                firstUniqueKey, secondUniqueKey, thirdUniqueKey,
                                i + 1, message.getMessageNumber()
                        );
                        failureReports.add(failureReport);
                    }

                    // 清理文件
                    if (emlFile.exists()) {
                        emlFile.delete();
                    }

                } catch (Exception e) {
                    log.error("测试邮件 {} 时发生异常", i + 1, e);
                    failureCount++;
                    failureReports.add(String.format("邮件%d(编号:%d) - 测试异常: %s",
                            i + 1, message.getMessageNumber(), e.getMessage()));
                }
            }

            // 4) 输出测试结果汇总
            log.info("========================================");
            log.info("没有 messageId 的邮件 uniqueKey 一致性测试结果汇总");
            log.info("========================================");
            log.info("总测试邮件数: {}", messagesWithoutId.size());
            log.info("成功邮件数: {}", successCount);
            log.info("失败邮件数: {}", failureCount);
            log.info("成功率: {}", String.format("%.2f%%", successCount * 100.0 / messagesWithoutId.size()));

            if (failureCount > 0) {
                log.error("========================================");
                log.error("失败详情分析报告");
                log.error("========================================");
                for (int j = 0; j < failureReports.size(); j++) {
                    log.error("失败案例 {}:\n{}", j + 1, failureReports.get(j));
                    log.error("----------------------------------------");
                }

                // 最后统一断言失败，显示所有失败信息
                String summaryMessage = String.format(
                        "没有messageId的邮件uniqueKey一致性测试失败！成功:%d, 失败:%d, 成功率:%.2f%%\n详细失败信息请查看上方日志",
                        successCount, failureCount, successCount * 100.0 / messagesWithoutId.size()
                );
                Assertions.fail(summaryMessage);
            } else {
                log.info("🎉 所有没有 messageId 的邮件 uniqueKey 一致性测试全部通过！");
                log.info("测试总结：共测试了 {} 封没有 messageId 的邮件，降级策略工作正常", messagesWithoutId.size());
            }

        } finally {
            if (connection != null) {
                connection.close();
            }
        }
    }

    /**
     * 分析 uniqueKey 不一致的原因，打印所有参与计算的属性值
     */
    private String analyzeUniqueKeyInconsistency(Message originalMessage,
                                                 MimeMessage emlMsg1,
                                                 MimeMessage emlMsg2,
                                                 String firstKey, String secondKey, String thirdKey,
                                                 int testIndex, int messageNumber) {
        StringBuilder report = new StringBuilder();
        report.append(String.format("邮件%d(编号:%d) uniqueKey不一致分析\n", testIndex, messageNumber));
        report.append(String.format("第一次(原始): %s\n", firstKey));
        report.append(String.format("第二次(EML1): %s\n", secondKey));
        report.append(String.format("第三次(EML2): %s\n", thirdKey));
        report.append("\n=== 详细属性对比 ===\n");

        try {
            // 分析邮件头信息
            analyzeMessageHeaders(report, "原始邮件", originalMessage);
            analyzeMessageHeaders(report, "EML邮件1", emlMsg1);
            analyzeMessageHeaders(report, "EML邮件2", emlMsg2);

            // 分析邮件内容
            analyzeMessageContent(report, "原始邮件", originalMessage);
            analyzeMessageContent(report, "EML邮件1", emlMsg1);
            analyzeMessageContent(report, "EML邮件2", emlMsg2);

            // 专门进行内容差异对比
            compareMessageContents(report, originalMessage, emlMsg1, emlMsg2);

            // 分析附件信息
            analyzeMessageAttachments(report, "原始邮件", originalMessage);
            analyzeMessageAttachments(report, "EML邮件1", emlMsg1);
            analyzeMessageAttachments(report, "EML邮件2", emlMsg2);

        } catch (Exception e) {
            report.append("分析过程中发生异常: ").append(e.getMessage()).append("\n");
            log.error("分析邮件属性时发生异常", e);
        }

        return report.toString();
    }

    /**
     * 分析邮件头信息
     */
    private void analyzeMessageHeaders(StringBuilder report, String messageType, Message message) {
        report.append(String.format("\n--- %s 头信息 ---\n", messageType));

        // MailUniqueIdGenerator 中使用的默认头字段
        String[] headerNames = {"Date", "From", "To", "Subject", "MIME-Version", "Content-Type", "Content-Disposition", "User-Agent", "X-Priority"};

        for (String headerName : headerNames) {
            try {
                String[] headerValues = message.getHeader(headerName);
                if (headerValues != null && headerValues.length > 0) {
                    report.append(String.format("%s: %s\n", headerName, headerValues[0]));
                } else {
                    report.append(String.format("%s: [未找到]\n", headerName));
                }
            } catch (Exception e) {
                report.append(String.format("%s: [获取异常: %s]\n", headerName, e.getMessage()));
            }
        }

        // 额外检查一些重要头信息
        try {
            report.append(String.format("Message-ID: %s\n",
                    message instanceof MimeMessage ?
                            ((MimeMessage) message).getMessageID() : "N/A"));
        } catch (Exception e) {
            report.append(String.format("Message-ID: [获取异常: %s]\n", e.getMessage()));
        }
    }

    /**
     * 分析邮件内容信息
     */
    private void analyzeMessageContent(StringBuilder report, String messageType, Message message) {
        report.append(String.format("\n--- %s 内容信息 ---\n", messageType));

        try {
            Object content = message.getContent();
            report.append(String.format("内容类型: %s\n", content != null ? content.getClass().getSimpleName() : "null"));

            if (content instanceof String) {
                String textContent = (String) content;
                report.append(String.format("内容长度: %d 字符\n", textContent.length()));
                report.append(String.format("内容哈希: %s\n", Integer.toHexString(textContent.hashCode())));

                // 输出完整的正文内容
                report.append("=== 完整正文内容 ===\n");
                report.append(textContent);
                report.append("\n=== 正文内容结束 ===\n");

                // 输出字符编码信息
                report.append("=== 字符编码分析 ===\n");
                byte[] contentBytes = textContent.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                report.append(String.format("UTF-8 字节长度: %d\n", contentBytes.length));

                // 输出前50个字符的详细信息（包括不可见字符）
                int analyzeLength = Math.min(50, textContent.length());
                report.append(String.format("前%d个字符详细分析:\n", analyzeLength));
                for (int i = 0; i < analyzeLength; i++) {
                    char c = textContent.charAt(i);
                    report.append(String.format("位置%d: '%c' (Unicode: U+%04X, 十进制: %d)\n",
                            i, Character.isISOControl(c) ? '?' : c, (int) c, (int) c));
                }

                // 输出后50个字符的详细信息
                if (textContent.length() > 50) {
                    int startPos = Math.max(0, textContent.length() - 50);
                    report.append(String.format("后50个字符详细分析 (从位置%d开始):\n", startPos));
                    for (int i = startPos; i < textContent.length(); i++) {
                        char c = textContent.charAt(i);
                        report.append(String.format("位置%d: '%c' (Unicode: U+%04X, 十进制: %d)\n",
                                i, Character.isISOControl(c) ? '?' : c, (int) c, (int) c));
                    }
                }

            } else if (content instanceof javax.mail.Multipart) {
                javax.mail.Multipart multipart = (javax.mail.Multipart) content;
                report.append(String.format("多部分内容，部分数: %d\n", multipart.getCount()));

                // 分析每个文本部分的完整内容
                for (int i = 0; i < multipart.getCount(); i++) {
                    javax.mail.BodyPart bodyPart = multipart.getBodyPart(i);
                    String contentType = bodyPart.getContentType().toLowerCase();

                    report.append(String.format("\n--- 部分%d 详细信息 ---\n", i + 1));
                    report.append(String.format("内容类型: %s\n", bodyPart.getContentType()));
                    report.append(String.format("大小: %d\n", bodyPart.getSize()));
                    report.append(String.format("处置: %s\n", bodyPart.getDisposition()));

                    // 如果是文本内容，输出完整内容
                    if (contentType.startsWith("text/")) {
                        try {
                            Object partContent = bodyPart.getContent();
                            if (partContent instanceof String) {
                                String textPartContent = (String) partContent;
                                report.append(String.format("文本内容长度: %d 字符\n", textPartContent.length()));
                                report.append("=== 部分完整文本内容 ===\n");
                                report.append(textPartContent);
                                report.append("\n=== 部分文本内容结束 ===\n");

                                // 字符编码分析
                                byte[] partBytes = textPartContent.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                                report.append(String.format("UTF-8 字节长度: %d\n", partBytes.length));
                            }
                        } catch (Exception partEx) {
                            report.append(String.format("获取部分内容异常: %s\n", partEx.getMessage()));
                        }
                    }
                }
            }

        } catch (Exception e) {
            report.append(String.format("内容分析异常: %s\n", e.getMessage()));
            e.printStackTrace(); // 打印完整的异常堆栈，便于调试
        }
    }

    /**
     * 分析邮件附件信息
     */
    private void analyzeMessageAttachments(StringBuilder report, String messageType, Message message) {
        report.append(String.format("\n--- %s 附件信息 ---\n", messageType));

        try {
            Object content = message.getContent();
            if (content instanceof javax.mail.Multipart) {
                javax.mail.Multipart multipart = (javax.mail.Multipart) content;
                int attachmentCount = 0;

                for (int i = 0; i < multipart.getCount(); i++) {
                    javax.mail.BodyPart bodyPart = multipart.getBodyPart(i);
                    String disposition = bodyPart.getDisposition();

                    if (disposition != null && (disposition.equalsIgnoreCase("attachment") || disposition.equalsIgnoreCase("inline"))) {
                        attachmentCount++;
                        report.append(String.format("附件%d:\n", attachmentCount));
                        report.append(String.format("  文件名: %s\n", bodyPart.getFileName()));
                        report.append(String.format("  内容类型: %s\n", bodyPart.getContentType()));
                        report.append(String.format("  大小: %d\n", bodyPart.getSize()));
                        report.append(String.format("  处置: %s\n", disposition));
                    }
                }

                if (attachmentCount == 0) {
                    report.append("无附件\n");
                } else {
                    report.append(String.format("总附件数: %d\n", attachmentCount));
                }
            } else {
                report.append("非多部分内容，无附件\n");
            }

        } catch (Exception e) {
            report.append(String.format("附件分析异常: %s\n", e.getMessage()));
        }
    }

    /**
     * 专门对比邮件内容的差异，精确定位不同的字符
     */
    private void compareMessageContents(StringBuilder report, Message originalMessage,
                                        MimeMessage emlMsg1,
                                        MimeMessage emlMsg2) {
        report.append("\n========== 内容差异对比分析 ==========\n");

        try {
            // 提取三个邮件的文本内容
            String originalContent = extractTextContent(originalMessage);
            String emlContent1 = extractTextContent(emlMsg1);
            String emlContent2 = extractTextContent(emlMsg2);

            report.append(String.format("原始邮件内容长度: %d\n", originalContent != null ? originalContent.length() : 0));
            report.append(String.format("EML邮件1内容长度: %d\n", emlContent1 != null ? emlContent1.length() : 0));
            report.append(String.format("EML邮件2内容长度: %d\n", emlContent2 != null ? emlContent2.length() : 0));

            // 对比原始邮件和EML邮件1
            if (originalContent != null && emlContent1 != null) {
                report.append("\n--- 原始邮件 vs EML邮件1 差异分析 ---\n");
                compareStrings(report, "原始", originalContent, "EML1", emlContent1);
            }

            // 对比原始邮件和EML邮件2
            if (originalContent != null && emlContent2 != null) {
                report.append("\n--- 原始邮件 vs EML邮件2 差异分析 ---\n");
                compareStrings(report, "原始", originalContent, "EML2", emlContent2);
            }

            // 对比EML邮件1和EML邮件2
            if (emlContent1 != null && emlContent2 != null) {
                report.append("\n--- EML邮件1 vs EML邮件2 差异分析 ---\n");
                compareStrings(report, "EML1", emlContent1, "EML2", emlContent2);
            }

        } catch (Exception e) {
            report.append(String.format("内容差异对比异常: %s\n", e.getMessage()));
            e.printStackTrace();
        }
    }

    /**
     * 提取邮件的文本内容
     */
    private String extractTextContent(Message message) throws Exception {
        Object content = message.getContent();

        if (content instanceof String) {
            return (String) content;
        } else if (content instanceof javax.mail.Multipart) {
            javax.mail.Multipart multipart = (javax.mail.Multipart) content;
            StringBuilder textContent = new StringBuilder();

            for (int i = 0; i < multipart.getCount(); i++) {
                javax.mail.BodyPart bodyPart = multipart.getBodyPart(i);
                String contentType = bodyPart.getContentType().toLowerCase();

                if (contentType.startsWith("text/")) {
                    Object partContent = bodyPart.getContent();
                    if (partContent instanceof String) {
                        textContent.append(partContent);
                    }
                }
            }

            return textContent.toString();
        }

        return null;
    }

    /**
     * 精确对比两个字符串的差异
     */
    private void compareStrings(StringBuilder report, String name1, String str1, String name2, String str2) {
        if (str1.equals(str2)) {
            report.append(String.format("%s 和 %s 内容完全相同\n", name1, name2));
            return;
        }

        report.append(String.format("%s 和 %s 内容不同！\n", name1, name2));
        report.append(String.format("%s 长度: %d, %s 长度: %d\n", name1, str1.length(), name2, str2.length()));

        // 找出第一个不同的字符位置
        int minLength = Math.min(str1.length(), str2.length());
        int firstDiffPos = -1;

        for (int i = 0; i < minLength; i++) {
            if (str1.charAt(i) != str2.charAt(i)) {
                firstDiffPos = i;
                break;
            }
        }

        if (firstDiffPos != -1) {
            report.append(String.format("第一个不同字符位置: %d\n", firstDiffPos));

            // 显示差异位置周围的上下文
            int contextStart = Math.max(0, firstDiffPos - 20);
            int contextEnd1 = Math.min(str1.length(), firstDiffPos + 21);
            int contextEnd2 = Math.min(str2.length(), firstDiffPos + 21);

            report.append(String.format("\n%s 在位置%d周围的内容:\n", name1, firstDiffPos));
            String context1 = str1.substring(contextStart, contextEnd1);
            report.append(String.format("'%s'\n", context1.replaceAll("\\r", "\\\\r").replaceAll("\\n", "\\\\n").replaceAll("\\t", "\\\\t")));

            report.append(String.format("\n%s 在位置%d周围的内容:\n", name2, firstDiffPos));
            String context2 = str2.substring(contextStart, contextEnd2);
            report.append(String.format("'%s'\n", context2.replaceAll("\\r", "\\\\r").replaceAll("\\n", "\\\\n").replaceAll("\\t", "\\\\t")));

            // 详细分析差异字符
            report.append(String.format("\n位置%d的字符详细对比:\n", firstDiffPos));
            if (firstDiffPos < str1.length()) {
                char c1 = str1.charAt(firstDiffPos);
                report.append(String.format("%s[%d]: '%c' (Unicode: U+%04X, 十进制: %d)\n",
                        name1, firstDiffPos, Character.isISOControl(c1) ? '?' : c1, (int) c1, (int) c1));
            } else {
                report.append(String.format("%s[%d]: [超出字符串长度]\n", name1, firstDiffPos));
            }

            if (firstDiffPos < str2.length()) {
                char c2 = str2.charAt(firstDiffPos);
                report.append(String.format("%s[%d]: '%c' (Unicode: U+%04X, 十进制: %d)\n",
                        name2, firstDiffPos, Character.isISOControl(c2) ? '?' : c2, (int) c2, (int) c2));
            } else {
                report.append(String.format("%s[%d]: [超出字符串长度]\n", name2, firstDiffPos));
            }
        } else if (str1.length() != str2.length()) {
            // 长度不同但前面部分相同
            report.append("前面部分内容相同，但长度不同\n");
            if (str1.length() > str2.length()) {
                report.append(String.format("%s 比 %s 多 %d 个字符\n", name1, name2, str1.length() - str2.length()));
                report.append(String.format("多出的内容: '%s'\n",
                        str1.substring(str2.length()).replaceAll("\\r", "\\\\r").replaceAll("\\n", "\\\\n").replaceAll("\\t", "\\\\t")));
            } else {
                report.append(String.format("%s 比 %s 多 %d 个字符\n", name2, name1, str2.length() - str1.length()));
                report.append(String.format("多出的内容: '%s'\n",
                        str2.substring(str1.length()).replaceAll("\\r", "\\\\r").replaceAll("\\n", "\\\\n").replaceAll("\\t", "\\\\t")));
            }
        }

        // 统计所有不同的字符位置
        java.util.List<Integer> diffPositions = new java.util.ArrayList<>();
        for (int i = 0; i < minLength; i++) {
            if (str1.charAt(i) != str2.charAt(i)) {
                diffPositions.add(i);
            }
        }

        if (diffPositions.size() > 1) {
            report.append(String.format("\n总共发现 %d 个不同的字符位置: %s\n",
                    diffPositions.size(), diffPositions.toString()));
        }
    }

    /**
     * 统计邮箱中没有 messageId 的邮件数量和比例
     * 这个测试方法用于分析邮箱中缺少 Message-ID 的邮件情况
     */
    @SneakyThrows
    @Test
    void testAnalyzeMailsWithoutMessageId() {
        MailConnectUtil.MailConnection connection = null;
        try {
            // 1) 连接邮件服务器
            connection = MailConnectUtil.createMailConnection(DEFAULT_FOLDER);
            com.sun.mail.imap.IMAPFolder folder = connection.getFolder();
            int totalCount = folder.getMessageCount();
            Assertions.assertTrue(totalCount > 0, "INBOX 当前没有可用邮件");

            log.info("开始分析邮箱中没有 messageId 的邮件，总邮件数: {}", totalCount);

            // 2) 分批扫描所有邮件
            int batchSize = 100;
            int emptyMessageIdCount = 0;
            int scannedCount = 0;
            java.util.List<String> sampleSubjects = new java.util.ArrayList<>();
            int maxSamples = 10; // 最多记录10个样本主题

            for (int start = 1; start <= totalCount; start += batchSize) {
                int end = Math.min(start + batchSize - 1, totalCount);
                Message[] messages = folder.getMessages(start, end);

                log.info("分析邮件 {} - {} ({})", start, end, String.format("%.1f%%", end * 100.0 / totalCount));

                for (Message message : messages) {
                    scannedCount++;
                    try {
                        MimeMessage mimeMessage = (MimeMessage) message;
                        String messageId = mimeMessage.getMessageID();

                        if (messageId == null || messageId.trim().isEmpty()) {
                            emptyMessageIdCount++;

                            // 记录样本主题
                            if (sampleSubjects.size() < maxSamples) {
                                String subject = message.getSubject();
                                if (subject == null) {
                                    subject = "无主题";
                                }
                                sampleSubjects.add(String.format("邮件#%d: %s", message.getMessageNumber(), subject));
                            }
                        }
                    } catch (Exception e) {
                        log.warn("检查邮件 {} 的 messageId 时出错", message.getMessageNumber(), e);
                    }
                }
            }

            // 3) 输出统计结果
            log.info("========================================");
            log.info("邮箱 messageId 分析报告");
            log.info("========================================");
            log.info("总邮件数: {}", scannedCount);
            log.info("没有 messageId 的邮件数: {}", emptyMessageIdCount);
            log.info("有 messageId 的邮件数: {}", scannedCount - emptyMessageIdCount);
            log.info("没有 messageId 的邮件比例: {}", String.format("%.2f%%", emptyMessageIdCount * 100.0 / scannedCount));

            if (emptyMessageIdCount > 0) {
                log.info("========================================");
                log.info("没有 messageId 的邮件样本 (最多显示{}个):", maxSamples);
                for (String sample : sampleSubjects) {
                    log.info("  - {}", sample);
                }
                log.info("========================================");
                log.warn("⚠️ 发现 {} 封邮件缺少 messageId，这些邮件将使用内容哈希策略生成 uniqueKey", emptyMessageIdCount);
            } else {
                log.info("✅ 所有邮件都有有效的 messageId，无需使用降级策略");
            }

            // 4) 如果有没有 messageId 的邮件，测试一封的性能
            if (emptyMessageIdCount > 0) {
                log.info("========================================");
                log.info("测试没有 messageId 邮件的 uniqueKey 生成性能");

                // 找到第一封没有 messageId 的邮件
                MimeMessage testMessage = null;
                for (int start = 1; start <= totalCount; start += batchSize) {
                    int end = Math.min(start + batchSize - 1, totalCount);
                    Message[] messages = folder.getMessages(start, end);

                    for (Message message : messages) {
                        try {
                            MimeMessage mimeMessage = new MimeMessage((MimeMessage) message);
                            String messageId = mimeMessage.getMessageID();

                            if (messageId == null || messageId.trim().isEmpty()) {
                                testMessage = mimeMessage;
                                break;
                            }
                        } catch (Exception e) {
                            // 继续寻找
                        }
                    }
                    if (testMessage != null) {
                        break;
                    }
                }

                if (testMessage != null) {
                    log.info("测试邮件: #{}, 主题: {}", testMessage.getMessageNumber(), testMessage.getSubject());

                    // 测试生成时间
                    long startTime = System.nanoTime();
                    String uniqueKey = MailUniqueIdGenerator.generateUniqueId(testMessage);
                    long endTime = System.nanoTime();

                    double durationMs = (endTime - startTime) / 1_000_000.0;
                    log.info("uniqueKey: {}", uniqueKey);
                    log.info("生成耗时: {}ms", String.format("%.2f", durationMs));
                }
            }

        } finally {
            if (connection != null) {
                connection.close();
            }
        }
    }

    /**
     * 测试使用指定的 EML 文件生成 uniqueKey
     * 可以用于测试特定的 EML 文件
     */
    @SneakyThrows
    @Test
    void testSpecificEmlFileUniqueKey() {
        // 这个测试方法可以用于测试特定的EML文件
        // 如果需要测试特定文件，可以修改文件路径
        String emlFilePath = "E:\\work\\大邮件发送\\测试内嵌图片.eml";
        File emlFile = new File(emlFilePath);

        // 如果文件不存在，跳过测试
        if (!emlFile.exists()) {
            log.info("指定的EML文件不存在，跳过测试: {}", emlFilePath);
            return;
        }

        Properties props = new Properties();
        Session session = Session.getInstance(props);

        // 第一次读取生成 uniqueKey
        String firstUniqueKey;
        try (FileInputStream fis = new FileInputStream(emlFile)) {
            MimeMessage emlMsg = new MimeMessage(session, fis);
            firstUniqueKey = MailUniqueIdGenerator.generateUniqueId(emlMsg);
        }

        // 第二次读取生成 uniqueKey
        String secondUniqueKey;
        try (FileInputStream fis = new FileInputStream(emlFile)) {
            MimeMessage emlMsg = new MimeMessage(session, fis);
            secondUniqueKey = MailUniqueIdGenerator.generateUniqueId(emlMsg);
        }

        // 验证一致性
        Assertions.assertEquals(firstUniqueKey, secondUniqueKey,
                "同一个EML文件多次解析生成的uniqueKey应该一致");

        log.info("指定EML文件uniqueKey: {}", firstUniqueKey);
        log.info("✅ 指定EML文件uniqueKey一致性测试通过");
    }

    /**
     * 测试换行符标准化对 uniqueKey 的影响
     * 专门用于验证 \r\n vs \n 换行符差异问题
     */
    @SneakyThrows
    @Test
    void testLineEndingNormalizationEffect() {
        MailConnectUtil.MailConnection connection = null;
        try {
            // 1) 连接邮件服务器并选取一封邮件
            connection = MailConnectUtil.createMailConnection(DEFAULT_FOLDER);
            com.sun.mail.imap.IMAPFolder folder = connection.getFolder();
            int totalCount = folder.getMessageCount();
            Assertions.assertTrue(totalCount > 0, "INBOX 当前没有可用邮件");

            Message originalMessage = folder.getMessage(totalCount);
            log.info("测试邮件主题: {}", originalMessage.getSubject());

            // 2) 获取原始内容
            String originalContent = extractTextContent(originalMessage);
            if (originalContent == null) {
                log.info("邮件没有文本内容，跳过测试");
                return;
            }

            log.info("原始内容长度: {} 字符", originalContent.length());

            // 3) 创建标准化版本的内容
            String normalizedContent = normalizeLineEndings(originalContent);
            log.info("标准化后内容长度: {} 字符", normalizedContent.length());
            log.info("长度差异: {} 字符", originalContent.length() - normalizedContent.length());

            // 4) 分析换行符情况
            analyzeLineEndings(originalContent, "原始内容");
            analyzeLineEndings(normalizedContent, "标准化内容");

            // 5) 写入EML文件并读取
            File dir = FileUtil.mkdir(OUTPUT_DIR);
            String emlName = "line-ending-test-" + IdUtil.fastSimpleUUID() + FILE_SUFFIX_EML;
            File emlFile = new File(dir, emlName);
            try (FileOutputStream fos = new FileOutputStream(emlFile)) {
                originalMessage.writeTo(fos);
            }

            Properties props = new Properties();
            Session session = Session.getInstance(props);
            String emlContent;
            try (FileInputStream fis = new FileInputStream(emlFile)) {
                MimeMessage emlMsg = new MimeMessage(session, fis);
                emlContent = extractTextContent(emlMsg);
            }

            if (emlContent != null) {
                log.info("EML内容长度: {} 字符", emlContent.length());
                analyzeLineEndings(emlContent, "EML内容");

                // 6) 对比差异
                if (!originalContent.equals(emlContent)) {
                    log.warn("原始内容和EML内容不同！");
                    compareContentDifferences(originalContent, emlContent);

                    // 分析是否是IMAP多出字符的问题
                    analyzeExtraCharacters(originalContent, emlContent);
                } else {
                    log.info("✅ 原始内容和EML内容完全相同");
                }

                // 7) 测试去除多余字符后是否一致
                String cleanedOriginalContent = removeExtraCharacters(originalContent, emlContent);
                if (cleanedOriginalContent.equals(emlContent)) {
                    log.info("✅ 去除IMAP多余字符后内容完全一致");
                    log.info("建议在MailUniqueIdGenerator中去除这些多余字符");
                } else {
                    log.warn("❌ 即使去除多余字符后内容仍不一致");
                }
            }

            // 清理文件
            if (emlFile.exists()) {
                emlFile.delete();
            }

        } finally {
            if (connection != null) {
                connection.close();
            }
        }
    }

    /**
     * 标准化换行符
     */
    private String normalizeLineEndings(String content) {
        if (content == null) {
            return null;
        }
        // 将所有的 \r\n 和 \r 都转换为 \n
        return content.replaceAll("\\r\\n", "\n").replaceAll("\\r", "\n");
    }

    /**
     * 分析内容中的换行符情况
     */
    private void analyzeLineEndings(String content, String contentType) {
        if (content == null) {
            log.info("{}: 内容为空", contentType);
            return;
        }

        int crlfCount = 0; // \r\n 计数
        int lfCount = 0;   // 单独的 \n 计数
        int crCount = 0;   // 单独的 \r 计数

        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if (c == '\r') {
                if (i + 1 < content.length() && content.charAt(i + 1) == '\n') {
                    crlfCount++;
                    i++; // 跳过下一个 \n
                } else {
                    crCount++;
                }
            } else if (c == '\n') {
                lfCount++;
            }
        }

        log.info("{} 换行符分析:", contentType);
        log.info("  \\r\\n (CRLF) 数量: {}", crlfCount);
        log.info("  \\n (LF) 数量: {}", lfCount);
        log.info("  \\r (CR) 数量: {}", crCount);
        log.info("  总换行符数量: {}", crlfCount + lfCount + crCount);
    }

    /**
     * 对比两个内容的差异（重命名并增强）
     */
    private void compareContentDifferences(String content1, String content2) {
        log.info("=== 换行符差异详细分析 ===");

        int minLength = Math.min(content1.length(), content2.length());
        java.util.List<Integer> diffPositions = new java.util.ArrayList<>();

        for (int i = 0; i < minLength; i++) {
            if (content1.charAt(i) != content2.charAt(i)) {
                diffPositions.add(i);
            }
        }

        log.info("发现 {} 个字符差异位置", diffPositions.size());

        // 显示前10个差异位置的详细信息
        int showCount = Math.min(10, diffPositions.size());
        for (int i = 0; i < showCount; i++) {
            int pos = diffPositions.get(i);
            char c1 = content1.charAt(pos);
            char c2 = content2.charAt(pos);

            log.info("位置{}: 原始='{}' (U+{}) vs EML='{}' (U+{})",
                    pos,
                    getCharDescription(c1), String.format("%04X", (int) c1),
                    getCharDescription(c2), String.format("%04X", (int) c2));
        }

        if (diffPositions.size() > showCount) {
            log.info("... 还有 {} 个差异位置未显示", diffPositions.size() - showCount);
        }
    }

    /**
     * 获取字符的描述
     */
    private String getCharDescription(char c) {
        switch (c) {
            case '\r':
                return "\\r";
            case '\n':
                return "\\n";
            case '\t':
                return "\\t";
            default:
                return Character.isISOControl(c) ? "?" : String.valueOf(c);
        }
    }

    /**
     * 分析IMAP内容是否比EML内容多出了字符
     */
    private void analyzeExtraCharacters(String imapContent, String emlContent) {
        log.info("=== IMAP多余字符分析 ===");

        if (imapContent.length() <= emlContent.length()) {
            log.info("IMAP内容长度不大于EML内容，不是多余字符问题");
            return;
        }

        int extraCount = imapContent.length() - emlContent.length();
        log.info("IMAP内容比EML内容多 {} 个字符", extraCount);

        // 尝试找出多余字符的位置和内容
        java.util.List<ExtraCharInfo> extraChars = findExtraCharacters(imapContent, emlContent);

        log.info("发现 {} 个多余字符段:", extraChars.size());
        for (int i = 0; i < extraChars.size(); i++) {
            ExtraCharInfo info = extraChars.get(i);
            log.info("多余字符段{}: 位置{}-{}, 内容: {}",
                    i + 1, info.startPos, info.endPos,
                    getCharSequenceDescription(info.chars));
        }
    }

    /**
     * 找出IMAP内容中多余的字符
     */
    private java.util.List<ExtraCharInfo> findExtraCharacters(String imapContent, String emlContent) {
        java.util.List<ExtraCharInfo> extraChars = new java.util.ArrayList<>();

        int imapPos = 0;
        int emlPos = 0;

        while (imapPos < imapContent.length() && emlPos < emlContent.length()) {
            if (imapContent.charAt(imapPos) == emlContent.charAt(emlPos)) {
                // 字符匹配，继续
                imapPos++;
                emlPos++;
            } else {
                // 字符不匹配，可能是IMAP多出了字符
                int extraStart = imapPos;

                // 向前查找，看看能否重新匹配
                boolean foundMatch = false;
                for (int lookAhead = 1; lookAhead <= 10 && imapPos + lookAhead < imapContent.length(); lookAhead++) {
                    if (imapContent.charAt(imapPos + lookAhead) == emlContent.charAt(emlPos)) {
                        // 找到匹配，说明中间的字符是多余的
                        String extraCharStr = imapContent.substring(extraStart, imapPos + lookAhead);
                        extraChars.add(new ExtraCharInfo(extraStart, imapPos + lookAhead - 1, extraCharStr));
                        imapPos += lookAhead;
                        foundMatch = true;
                        break;
                    }
                }

                if (!foundMatch) {
                    // 无法重新匹配，可能是替换而不是插入
                    imapPos++;
                    emlPos++;
                }
            }
        }

        // 如果IMAP还有剩余字符，都是多余的
        if (imapPos < imapContent.length()) {
            String remainingChars = imapContent.substring(imapPos);
            extraChars.add(new ExtraCharInfo(imapPos, imapContent.length() - 1, remainingChars));
        }

        return extraChars;
    }

    /**
     * 去除IMAP内容中的多余字符，使其与EML内容匹配
     */
    private String removeExtraCharacters(String imapContent, String emlContent) {
        log.info("=== 尝试清理IMAP多余字符 ===");

        String cleaned = imapContent;
        log.info("原始IMAP长度: {}", imapContent.length());
        log.info("目标EML长度: {}", emlContent.length());

        // 方法1: 去除所有 \r\n 组合
        cleaned = cleaned.replaceAll("\\r\\n", "\n");
        log.info("去除\\r\\n后长度: {}, 是否匹配: {}", cleaned.length(), cleaned.equals(emlContent));

        if (!cleaned.equals(emlContent)) {
            // 方法2: 去除所有 \r
            cleaned = imapContent.replaceAll("\\r", "");
            log.info("去除所有\\r后长度: {}, 是否匹配: {}", cleaned.length(), cleaned.equals(emlContent));
        }

        if (!cleaned.equals(emlContent)) {
            // 方法3: 更激进的清理
            cleaned = imapContent.replaceAll("\\r\\n", "").replaceAll("\\r", "").replaceAll("\\n", "\n");
            log.info("激进清理后长度: {}, 是否匹配: {}", cleaned.length(), cleaned.equals(emlContent));
        }

        // 如果还是不匹配，进行详细的字符对比分析
        if (!cleaned.equals(emlContent)) {
            log.warn("清理后仍不匹配，进行详细分析...");
            performDetailedComparison(cleaned, emlContent);
        }

        return cleaned;
    }

    /**
     * 执行详细的字符对比分析
     */
    private void performDetailedComparison(String str1, String str2) {
        log.info("=== 详细字符对比分析 ===");
        log.info("字符串1长度: {}", str1.length());
        log.info("字符串2长度: {}", str2.length());

        int minLength = Math.min(str1.length(), str2.length());
        java.util.List<Integer> diffPositions = new java.util.ArrayList<>();

        // 找出所有不同的位置
        for (int i = 0; i < minLength; i++) {
            if (str1.charAt(i) != str2.charAt(i)) {
                diffPositions.add(i);
            }
        }

        log.info("发现 {} 个字符差异位置", diffPositions.size());

        // 显示前20个差异位置
        int showCount = Math.min(20, diffPositions.size());
        for (int i = 0; i < showCount; i++) {
            int pos = diffPositions.get(i);
            char c1 = str1.charAt(pos);
            char c2 = str2.charAt(pos);

            // 显示差异位置周围的上下文
            int contextStart = Math.max(0, pos - 10);
            int contextEnd1 = Math.min(str1.length(), pos + 11);
            int contextEnd2 = Math.min(str2.length(), pos + 11);

            String context1 = str1.substring(contextStart, contextEnd1);
            String context2 = str2.substring(contextStart, contextEnd2);

            log.info("差异位置{}: ", pos);
            log.info("  IMAP[{}]: '{}' (U+{}) 上下文: '{}'",
                    pos, getCharDescription(c1), String.format("%04X", (int) c1),
                    context1.replaceAll("\\r", "\\\\r").replaceAll("\\n", "\\\\n").replaceAll("\\t", "\\\\t"));
            log.info("  EML[{}]:  '{}' (U+{}) 上下文: '{}'",
                    pos, getCharDescription(c2), String.format("%04X", (int) c2),
                    context2.replaceAll("\\r", "\\\\r").replaceAll("\\n", "\\\\n").replaceAll("\\t", "\\\\t"));
        }

        if (diffPositions.size() > showCount) {
            log.info("... 还有 {} 个差异位置未显示", diffPositions.size() - showCount);
        }

        // 如果长度不同，显示多出的部分
        if (str1.length() != str2.length()) {
            if (str1.length() > str2.length()) {
                String extra = str1.substring(str2.length());
                log.info("IMAP多出的内容 (位置{}开始): '{}'", str2.length(),
                        extra.replaceAll("\\r", "\\\\r").replaceAll("\\n", "\\\\n").replaceAll("\\t", "\\\\t"));
            } else {
                String extra = str2.substring(str1.length());
                log.info("EML多出的内容 (位置{}开始): '{}'", str1.length(),
                        extra.replaceAll("\\r", "\\\\r").replaceAll("\\n", "\\\\n").replaceAll("\\t", "\\\\t"));
            }
        }

        // 分析差异模式
        analyzeDifferencePatterns(diffPositions, str1, str2);
    }

    /**
     * 分析差异模式
     */
    private void analyzeDifferencePatterns(java.util.List<Integer> diffPositions, String str1, String str2) {
        if (diffPositions.isEmpty()) {
            return;
        }

        log.info("=== 差异模式分析 ===");

        // 统计不同类型的字符差异
        java.util.Map<String, Integer> patternCount = new java.util.HashMap<>();

        for (int pos : diffPositions) {
            if (pos < str1.length() && pos < str2.length()) {
                char c1 = str1.charAt(pos);
                char c2 = str2.charAt(pos);
                String pattern = String.format("%s->%s", getCharDescription(c1), getCharDescription(c2));
                patternCount.put(pattern, patternCount.getOrDefault(pattern, 0) + 1);
            }
        }

        log.info("差异模式统计:");
        for (java.util.Map.Entry<String, Integer> entry : patternCount.entrySet()) {
            log.info("  {}: {} 次", entry.getKey(), entry.getValue());
        }
    }

    /**
     * 获取字符序列的描述
     */
    private String getCharSequenceDescription(String chars) {
        StringBuilder desc = new StringBuilder();
        desc.append("'");
        for (int i = 0; i < chars.length(); i++) {
            char c = chars.charAt(i);
            desc.append(getCharDescription(c));
        }
        desc.append("' (");
        for (int i = 0; i < chars.length(); i++) {
            if (i > 0) {
                desc.append(" ");
            }
            desc.append(String.format("U+%04X", (int) chars.charAt(i)));
        }
        desc.append(")");
        return desc.toString();
    }

    /**
     * 多余字符信息类
     */
    private static class ExtraCharInfo {
        final int startPos;
        final int endPos;
        final String chars;

        ExtraCharInfo(int startPos, int endPos, String chars) {
            this.startPos = startPos;
            this.endPos = endPos;
            this.chars = chars;
        }
    }

    /**
     * 专门分析当前发现的4字符差异问题
     * 针对位置1289-1290和42057-42058的\r\n差异进行深度分析
     */
    @SneakyThrows
    @Test
    void analyzeSpecificCharacterDifferences() {
        MailConnectUtil.MailConnection connection = null;
        try {
            // 1) 连接邮件服务器并选取一封邮件
            connection = MailConnectUtil.createMailConnection(DEFAULT_FOLDER);
            com.sun.mail.imap.IMAPFolder folder = connection.getFolder();
            int totalCount = folder.getMessageCount();
            Assertions.assertTrue(totalCount > 0, "INBOX 当前没有可用邮件");

            Message originalMessage = folder.getMessage(totalCount);
            log.info("分析邮件主题: {}", originalMessage.getSubject());

            // 2) 获取IMAP和EML内容
            String imapContent = extractTextContent(originalMessage);
            if (imapContent == null) {
                log.info("邮件没有文本内容，跳过分析");
                return;
            }

            // 写入EML文件并读取
            File dir = FileUtil.mkdir(OUTPUT_DIR);
            String emlName = "specific-analysis-" + IdUtil.fastSimpleUUID() + FILE_SUFFIX_EML;
            File emlFile = new File(dir, emlName);
            try (FileOutputStream fos = new FileOutputStream(emlFile)) {
                originalMessage.writeTo(fos);
            }

            Properties props = new Properties();
            Session session = Session.getInstance(props);
            String emlContent;
            try (FileInputStream fis = new FileInputStream(emlFile)) {
                MimeMessage emlMsg = new MimeMessage(session, fis);
                emlContent = extractTextContent(emlMsg);
            }

            if (emlContent == null) {
                log.info("EML文件没有文本内容，跳过分析");
                return;
            }

            // 3) 分析特定位置的差异
            analyzeSpecificPositions(imapContent, emlContent, new int[]{1289, 42057});

            // 4) 尝试不同的修复策略
            testDifferentCleaningStrategies(imapContent, emlContent);

            // 清理文件
            if (emlFile.exists()) {
                emlFile.delete();
            }

        } finally {
            if (connection != null) {
                connection.close();
            }
        }
    }

    /**
     * 分析特定位置的字符差异
     */
    private void analyzeSpecificPositions(String imapContent, String emlContent, int[] positions) {
        log.info("=== 特定位置字符分析 ===");

        for (int pos : positions) {
            log.info("分析位置 {} 周围的内容:", pos);

            // 显示IMAP内容在该位置的情况
            int contextStart = Math.max(0, pos - 30);
            int contextEnd = Math.min(imapContent.length(), pos + 31);
            String imapContext = imapContent.substring(contextStart, contextEnd);

            log.info("IMAP位置{}周围内容 ({}到{}):", pos, contextStart, contextEnd - 1);
            log.info("'{}'", imapContext.replaceAll("\\r", "\\\\r").replaceAll("\\n", "\\\\n").replaceAll("\\t", "\\\\t"));

            // 显示该位置的具体字符
            if (pos < imapContent.length()) {
                char c = imapContent.charAt(pos);
                log.info("IMAP[{}]: '{}' (U+{})", pos, getCharDescription(c), String.format("%04X", (int) c));
            }
            if (pos + 1 < imapContent.length()) {
                char c = imapContent.charAt(pos + 1);
                log.info("IMAP[{}]: '{}' (U+{})", pos + 1, getCharDescription(c), String.format("%04X", (int) c));
            }

            // 尝试在EML内容中找到对应的位置
            int emlPos = findCorrespondingPosition(imapContent, emlContent, pos);
            if (emlPos >= 0) {
                int emlContextStart = Math.max(0, emlPos - 30);
                int emlContextEnd = Math.min(emlContent.length(), emlPos + 31);
                String emlContext = emlContent.substring(emlContextStart, emlContextEnd);

                log.info("EML对应位置{}周围内容 ({}到{}):", emlPos, emlContextStart, emlContextEnd - 1);
                log.info("'{}'", emlContext.replaceAll("\\r", "\\\\r").replaceAll("\\n", "\\\\n").replaceAll("\\t", "\\\\t"));
            } else {
                log.info("在EML内容中未找到对应位置");
            }

            log.info("---");
        }
    }

    /**
     * 在EML内容中找到对应IMAP位置的大概位置
     */
    private int findCorrespondingPosition(String imapContent, String emlContent, int imapPos) {
        // 简单策略：取IMAP位置前后的一段文本，在EML中搜索
        int searchStart = Math.max(0, imapPos - 20);
        int searchEnd = Math.min(imapContent.length(), imapPos + 20);
        String searchText = imapContent.substring(searchStart, searchEnd);

        // 去除可能的差异字符后搜索
        String cleanSearchText = searchText.replaceAll("\\r\\n", "\n").replaceAll("\\r", "");
        int foundPos = emlContent.indexOf(cleanSearchText);

        if (foundPos >= 0) {
            return foundPos + (imapPos - searchStart);
        }

        return -1;
    }

    /**
     * 测试不同的清理策略
     */
    private void testDifferentCleaningStrategies(String imapContent, String emlContent) {
        log.info("=== 测试不同的清理策略 ===");

        // 策略1: 只去除 \r\n
        String strategy1 = imapContent.replaceAll("\\r\\n", "\n");
        log.info("策略1 (\\r\\n -> \\n): 长度{}, 匹配: {}", strategy1.length(), strategy1.equals(emlContent));

        // 策略2: 去除所有 \r
        String strategy2 = imapContent.replaceAll("\\r", "");
        log.info("策略2 (去除所有\\r): 长度{}, 匹配: {}", strategy2.length(), strategy2.equals(emlContent));

        // 策略3: 去除多余的连续换行
        String strategy3 = imapContent.replaceAll("\\r\\n", "\n").replaceAll("\\n{2,}", "\n");
        log.info("策略3 (标准化+去重复换行): 长度{}, 匹配: {}", strategy3.length(), strategy3.equals(emlContent));

        // 策略4: 更激进的空白字符标准化
        String strategy4 = imapContent.replaceAll("\\r\\n", "\n").replaceAll("\\r", "").replaceAll("\\s+", " ");
        log.info("策略4 (激进空白标准化): 长度{}, 匹配: {}", strategy4.length(), strategy4.equals(emlContent));

        // 找出最接近的策略
        String[] strategies = {strategy1, strategy2, strategy3, strategy4};
        String[] strategyNames = {"策略1", "策略2", "策略3", "策略4"};

        int bestMatch = -1;
        int minDiff = Integer.MAX_VALUE;

        for (int i = 0; i < strategies.length; i++) {
            int diff = Math.abs(strategies[i].length() - emlContent.length());
            if (diff < minDiff) {
                minDiff = diff;
                bestMatch = i;
            }
        }

        if (bestMatch >= 0) {
            log.info("最接近的策略: {}, 长度差异: {}", strategyNames[bestMatch], minDiff);
            if (minDiff > 0) {
                log.info("即使最佳策略仍有差异，需要更深入的分析");
                performDetailedComparison(strategies[bestMatch], emlContent);
            }
        }
    }
}
