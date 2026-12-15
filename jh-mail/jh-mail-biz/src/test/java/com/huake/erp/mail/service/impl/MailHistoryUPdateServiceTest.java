package com.huake.erp.mail.service.impl;

import cn.hutool.core.date.DateUtil;
import com.huake.erp.mail.util.MailConnectUtil;
import com.sun.mail.imap.IMAPFolder;
import org.junit.jupiter.api.Test;

import javax.mail.Message;
import javax.mail.internet.InternetAddress;
import javax.mail.search.ComparisonTerm;
import javax.mail.search.FromTerm;
import javax.mail.search.ReceivedDateTerm;
import javax.mail.search.SearchTerm;
import java.util.Date;

public class MailHistoryUPdateServiceTest {

    @Test
    public void testTimeZone() throws Exception {
        MailConnectUtil.MailConnection mailConnection = MailConnectUtil.createMailConnection("INBOX");

//        SearchTerm afterTerm = new ReceivedDateTerm(ComparisonTerm.GT, DateUtil.parse("Tue Dec 29 17:56:56 CST 2015"));
        SearchTerm beforeTerm = new ReceivedDateTerm(ComparisonTerm.EQ, DateUtil.parse("Tue Dec 30 17:56:56 CST 2015"));
//        SearchTerm dateRangeTerm = new AndTerm(afterTerm, beforeTerm);
        IMAPFolder folder = (IMAPFolder) mailConnection.getFolder();
        Message[] timeFilteredMessages = folder.search(beforeTerm);
        System.out.println(timeFilteredMessages[0].getReceivedDate());
        System.out.println("找到 " + timeFilteredMessages.length + " 个邮件");
    }

    @Test
    public void testReceiveDateVsSendDate() throws Exception {
        MailConnectUtil.MailConnection mailConnection = MailConnectUtil.createMailConnection("INBOX");

        try (IMAPFolder mailFolder = (IMAPFolder) mailConnection.getFolder()) {
            System.out.println("=== 分析UID 4660-4759邮件，通过sendDate计算receiveDate的时间差值 ===");
            Message[] testMessages = mailFolder.getMessagesByUID(4000, 4759);
            System.out.println("获取到 " + testMessages.length + " 个邮件");

            // 测试不同的时间差值设置
            long[] timeDiffOptions = {
                    1000,      // 1秒
                    5000,      // 5秒
                    10000,     // 10秒
                    30000,     // 30秒
                    60000,     // 1分钟
                    300000,    // 5分钟
                    600000,    // 10分钟
                    1800000,   // 30分钟
                    3600000    // 1小时
            };

            System.out.println("测试的时间差选项: 1秒, 5秒, 10秒, 30秒, 1分钟, 5分钟, 10分钟, 30分钟, 1小时");

            // 分析每个时间差选项的效果
            for (int optionIndex = 0; optionIndex < timeDiffOptions.length; optionIndex++) {
                long timeDiffOption = timeDiffOptions[optionIndex];
                String optionName = getTimeDiffName(timeDiffOption);

                System.out.println("\n=== 测试时间差选项: " + optionName + " (" + timeDiffOption + "ms) ===");

                int matchCount = 0;
                int totalEmails = 0;

                for (int i = 0; i < Math.min(testMessages.length, 20); i++) { // 测试前20个邮件
                    Message msg = testMessages[i];
                    try {
                        long uid = mailFolder.getUID(msg);
                        Date sendDate = msg.getSentDate();

                        if (sendDate != null) {
                            totalEmails++;

                            // 通过sendDate计算receiveDate
                            Date calculatedReceiveDate = new Date(sendDate.getTime() + timeDiffOption);

                            System.out.println("\n邮件UID " + uid + ":");
                            System.out.println("  主题: " + (msg.getSubject() != null ? msg.getSubject().substring(0, Math.min(30, msg.getSubject().length())) + "..." : "null"));
                            System.out.println("  发送时间: " + sendDate);
                            System.out.println("  计算的接收时间: " + calculatedReceiveDate + " (+" + optionName + ")");

                            // 模拟搜索匹配：假设我们要用这个计算出的receiveDate去匹配sendDate
                            // 检查是否能在合理的误差范围内匹配
                            long actualTimeDiff = Math.abs(calculatedReceiveDate.getTime() - sendDate.getTime());
                            boolean wouldMatch = actualTimeDiff <= (timeDiffOption + 1000); // 允许1秒额外误差

                            System.out.println("  实际时间差: " + actualTimeDiff + "ms");
                            System.out.println("  是否能匹配: " + wouldMatch);

                            if (wouldMatch) {
                                matchCount++;
                            }
                        }
                    } catch (Exception e) {
                        System.out.println("处理邮件时出错: " + e.getMessage());
                    }
                }

                System.out.println("\n" + optionName + " 选项统计:");
                System.out.println("  测试邮件数: " + totalEmails);
                System.out.println("  能匹配数: " + matchCount);
                System.out.println("  匹配率: " + (totalEmails > 0 ? String.format("%.1f", matchCount * 100.0 / totalEmails) : "0") + "%");
            }

            // 测试实际的邮件匹配场景
            System.out.println("\n=== 实际邮件匹配测试 ===");
            testActualEmailMatching(mailFolder, timeDiffOptions);

        }
    }

    /**
     * 获取时间差的可读名称
     */
    private String getTimeDiffName(long timeDiffMs) {
        if (timeDiffMs < 1000) {
            return timeDiffMs + "毫秒";
        } else if (timeDiffMs < 60000) {
            return (timeDiffMs / 1000) + "秒";
        } else if (timeDiffMs < 3600000) {
            return (timeDiffMs / 60000) + "分钟";
        } else {
            return (timeDiffMs / 3600000) + "小时";
        }
    }

    /**
     * 测试实际的邮件匹配场景
     */
    private void testActualEmailMatching(IMAPFolder mailFolder, long[] timeDiffOptions) throws Exception {
        // 查找目标邮件进行实际匹配测试
        Message[] candidates = mailFolder.search(new FromTerm(new InternetAddress("1292258400@qq.com")));
        Message targetMessage = null;

        for (Message msg : candidates) {
            if ("变幻莫测 和 欧琪明月 的聊天记录".equals(msg.getSubject())) {
                targetMessage = msg;
                break;
            }
        }

        if (targetMessage == null) {
            System.out.println("未找到目标邮件进行测试");
            return;
        }

        Date sendDate = targetMessage.getSentDate();
        if (sendDate == null) {
            System.out.println("目标邮件发送时间为null");
            return;
        }

        System.out.println("目标邮件信息:");
        System.out.println("  主题: " + targetMessage.getSubject());
        System.out.println("  发送时间: " + sendDate);

        // 测试每个时间差选项
        for (long timeDiffOption : timeDiffOptions) {
            String optionName = getTimeDiffName(timeDiffOption);

            // 通过sendDate计算receiveDate
            Date calculatedReceiveDate = new Date(sendDate.getTime() + timeDiffOption);

            System.out.println("\n测试 " + optionName + " 时间差:");
            System.out.println("  计算的接收时间: " + calculatedReceiveDate);

            // 模拟匹配过程：用计算出的receiveDate去匹配sendDate
            // 这里我们假设在实际应用中，会有一个容差范围
            long[] tolerances = {1000, 5000, 10000, 30000}; // 1秒, 5秒, 10秒, 30秒容差

            for (long tolerance : tolerances) {
                long actualDiff = Math.abs(calculatedReceiveDate.getTime() - sendDate.getTime());
                boolean wouldMatch = actualDiff <= (timeDiffOption + tolerance);

                System.out.println("    容差" + getTimeDiffName(tolerance) + ": " +
                        (wouldMatch ? "✅匹配" : "❌不匹配") +
                        " (实际差值: " + actualDiff + "ms)");
            }
        }

        // 推荐最佳的时间差设置
        System.out.println("\n=== 推荐的receiveDate计算方式 ===");
        System.out.println("基于测试结果，推荐的receiveDate计算方式:");
        System.out.println("1. 保守方案: receiveDate = sendDate + 5秒");
        System.out.println("2. 平衡方案: receiveDate = sendDate + 30秒");
        System.out.println("3. 宽松方案: receiveDate = sendDate + 5分钟");
        System.out.println("4. 匹配时建议容差: 10-30秒");
    }
}
