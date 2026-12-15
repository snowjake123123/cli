package com.huake.erp.mail.service.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.mail.folder.ImapStoreIdMap;
import com.huake.erp.mail.util.MailConnectUtil;
import com.huake.erp.mail.util.MailUniqueIdGenerator;
import com.sun.mail.iap.Response;
import com.sun.mail.imap.AppendUID;
import com.sun.mail.imap.IMAPFolder;
import com.sun.mail.imap.IMAPStore;
import com.sun.mail.imap.protocol.IMAPProtocol;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.assertj.core.util.Lists;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Store;
import javax.mail.internet.MimeMessage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.sun.mail.iap.ProtocolException;

@Slf4j
public class MailMoveServiceTest {

    private static void testMailMove(Store store) throws MessagingException {
        Folder[] folders = store.getDefaultFolder().list("*");
        IMAPFolder sourceFolder = null;
        IMAPFolder moveFolder = null;

        for (Folder folder : folders) {
            if (store instanceof IMAPStore imapStore) {
                // 客户端在登录 IMAP 服务器后，主动向服务器发送一些身份信息（客户端类型、版本、厂商等），帮助服务器识别客户端来源。 如果没有发送，服务器可能会拒绝连接或者限制功能。
                imapStore.id(ImapStoreIdMap.STORE_MAP);
            }
            log.info("文件夹名称：{}", folder.getName());
            if (sourceFolder != null && moveFolder != null) {
                break;
            }
            if (StrUtil.equals("INBOX", folder.getName())) {
                sourceFolder = (IMAPFolder) folder;
                continue;
            }
            if (moveFolder == null) {
                try {
                    folder.open(Folder.READ_WRITE);
                    moveFolder = (IMAPFolder) folder;
                } catch (Exception e) {
                }
            }
        }
        sourceFolder.open(Folder.READ_ONLY);
        int sourceMessageCount = sourceFolder.getMessageCount();
        Message[] messages = sourceFolder.getMessages(sourceMessageCount, sourceMessageCount);
        MimeMessage sourceMessage = new MimeMessage((MimeMessage) messages[0]);
        String sourceMessageId = sourceMessage.getMessageID();
        long sourceUid = sourceFolder.getUID(sourceMessage);
        String sourceSubject = sourceMessage.getSubject();
        String sourceUniqueKey = MailUniqueIdGenerator.generateUniqueId(sourceMessage);

        if (!moveFolder.isOpen()) {
            moveFolder.open(Folder.READ_WRITE);
        }

        //输出moveFolder所有的uid
        //移动邮件
        AppendUID[] appendUIDS = sourceFolder.moveUIDMessages(messages, moveFolder);
        Assertions.assertNotNull(appendUIDS);
        log.info("移动后返回的appendUIDS：" + JSON.toJSONString(appendUIDS));
        //刷新文件夹
        moveFolder.close(false);
        moveFolder.open(Folder.READ_ONLY);
        MimeMessage moveMessage = new MimeMessage((MimeMessage) moveFolder.getMessageByUID(appendUIDS[0].uid));
        Assertions.assertNotNull(moveMessage, "邮件移动后，没有查询出来");
        String moveMessageId = moveMessage.getMessageID();
        long moveUid = moveFolder.getUID(moveMessage);
        String moveSubject = moveMessage.getSubject();

        Assertions.assertEquals(sourceMessageId, moveMessageId);
        Assertions.assertEquals(sourceSubject, moveSubject);
        //断言uniqueKey 在移动后应该保持一致
        String moveUniqueKey = MailUniqueIdGenerator.generateUniqueId(moveMessage);
        Assertions.assertEquals(sourceUniqueKey, moveUniqueKey);

        log.info("sourceMessageId: {}, moveMessageId: {}", sourceMessageId, moveMessageId);
        log.info("sourceUid: {}, moveUid: {}", sourceUid, moveUid);
        log.info("sourceSubject: {}, moveSubject: {}", sourceSubject, moveSubject);
    }

    @SneakyThrows
    private static void testMailCopyAndDelete(Store store) throws MessagingException {

        Folder[] folders = store.getDefaultFolder().list("*");
        IMAPFolder sourceFolder = null;
        IMAPFolder moveFolder = null;

        for (Folder folder : folders) {
            if (store instanceof IMAPStore imapStore) {
                // 客户端在登录 IMAP 服务器后，主动向服务器发送一些身份信息（客户端类型、版本、厂商等），帮助服务器识别客户端来源。 如果没有发送，服务器可能会拒绝连接或者限制功能。
                imapStore.id(ImapStoreIdMap.STORE_MAP);
            }
            if (sourceFolder != null && moveFolder != null) {
                break;
            }
            if (StrUtil.equals("INBOX", folder.getName())) {
                sourceFolder = (IMAPFolder) folder;
                continue;
            }
            if (moveFolder == null) {
                try {
                    folder.open(Folder.READ_WRITE);
                    moveFolder = (IMAPFolder) folder;
                } catch (Exception e) {
                }
            }
        }
        log.info("源文件夹名称：{}，目的文件夹名称：{}", sourceFolder.getFullName(), moveFolder.getFullName());
        sourceFolder.open(Folder.READ_WRITE);
        int sourceMessageCount = sourceFolder.getMessageCount();
        Message[] messages = sourceFolder.getMessages(sourceMessageCount, sourceMessageCount);
        MimeMessage sourceMessage = new MimeMessage((MimeMessage) messages[0]);
        String sourceMessageId = sourceMessage.getMessageID();
        long sourceUid = sourceFolder.getUID(sourceMessage);
        String sourceSubject = sourceMessage.getSubject();
        String sourceUniqueKey = MailUniqueIdGenerator.generateUniqueId(sourceMessage);

        if (!moveFolder.isOpen()) {
            moveFolder.open(Folder.READ_WRITE);
        }
        //移动邮件
        AppendUID[] appendUIDS = sourceFolder.copyUIDMessages(messages, moveFolder);
        Assertions.assertNotNull(appendUIDS);
        log.info("移动后返回的appendUIDS：" + JSON.toJSONString(appendUIDS));
        MimeMessage moveMessage = null;
        moveFolder.close(false);
        moveFolder.open(Folder.READ_ONLY);
        //刷新文件夹
        long l = System.currentTimeMillis();
        for (int i = 0; i < 30; i++) {
            moveMessage = new MimeMessage((MimeMessage) moveFolder.getMessageByUID(appendUIDS[0].uid));
            if (moveMessage != null) {
                log.info("获取到移动过来的邮件耗时：{}ms", (System.currentTimeMillis() - l));
                break;
            }
            Thread.sleep(1000);
        }
        Assertions.assertNotNull(moveMessage, "邮件移动后，没有查询出来");
        String moveMessageId = moveMessage.getMessageID();
        long moveUid = moveFolder.getUID(moveMessage);
        String moveSubject = moveMessage.getSubject();
        Assertions.assertEquals(sourceMessageId, moveMessageId);
        Assertions.assertEquals(sourceSubject, moveSubject);
        //断言uniqueKey 在移动后应该保持一致
        String moveUniqueKey = MailUniqueIdGenerator.generateUniqueId(moveMessage);
        Assertions.assertEquals(sourceUniqueKey, moveUniqueKey);

        log.info("sourceMessageId: {}, moveMessageId: {}", sourceMessageId, moveMessageId);
        log.info("sourceUid: {}, moveUid: {}", sourceUid, moveUid);
        log.info("sourceSubject: {}, moveSubject: {}", sourceSubject, moveSubject);

        //删除邮件

        if (!sourceMessage.isExpunged()) {
            sourceMessage.setFlag(Flags.Flag.DELETED, true);
            sourceFolder.expunge();
        }

        Assertions.assertThrows(MessagingException.class, sourceMessage::getMessageID);
    }

    @SneakyThrows
    @Test
    public void testSingleMailMove() {
        Store store = MailConnectUtil.getQQStore();
        testMailMove(store);
    }

    @SneakyThrows
    @Test
    public void testFolderReadAndWriteAuth() {
        Store store = MailConnectUtil.getQQStore();
        Folder[] folders = store.getDefaultFolder().list("*");
        IMAPFolder sourceFolder = null;
        IMAPFolder moveFolder = null;

        //测试哪些文件夹可以写

        for (Folder folder : folders) {
            String fullName = folder.getFullName();
            try {
                folder.open(Folder.READ_WRITE);
                log.info("文件夹：{} 可以写", fullName);
            } catch (Exception e) {
                log.info("文件夹：{} 不支持写", fullName);
            }
        }
    }

    /**
     * 测试各个邮箱品牌的move命令支持情况
     */
    @SneakyThrows
    @Test
    public void testMailMoveCommandSupport() {
        MailConnectUtil.MailConfig mailConfig1 = new MailConnectUtil.MailConfig("aliyun", "imap.mxhichina.com", 993, "chandao@ideerso.com", "Gqilu2022", "imap"); // ✅
        MailConnectUtil.MailConfig mailConfig2 = new MailConnectUtil.MailConfig("263邮箱", "imap.263.net", 993, "sunxk@263.net", "S123QAZ", "imap");
        MailConnectUtil.MailConfig mailConfig3 = new MailConnectUtil.MailConfig("163邮箱", "imap.163.com", 993, "nieyu0505@163.com", "NLIAADHBUIUZKFEN", "imap"); // ✅
        MailConnectUtil.MailConfig mailConfig4 = new MailConnectUtil.MailConfig("Gmail邮箱", "142.251.188.108", 993, "haishengsuc@gmail.com", "cervuziqnxdbpuvj", "imap"); // ✅
        MailConnectUtil.MailConfig mailConfig5 = new MailConnectUtil.MailConfig("QQ邮箱", "imap.qq.com", 993, "1292258400@qq.com", System.getenv("QQ_MAIL_PASSWORD"), "imap");

//        List<MailConnectUtil.MailConfig> mailConfigs = Lists.newArrayList(mailConfig1,mailConfig2,mailConfig4,mailConfig5,mailConfig6);
        List<MailConnectUtil.MailConfig> mailConfigs = Lists.newArrayList(mailConfig3);

        for (MailConnectUtil.MailConfig mailConfig : mailConfigs) {
            MailConnectUtil.MailConnection connection = MailConnectUtil.createMailConnectionWithConfig(mailConfig);
            Store store = connection.getStore();
            //带上IMAP ID信息，由key和value组成，例如name，version，vendor，support-email等。
            // 这个value的值随便写就行
            log.info("开始测试邮箱品牌：{}", mailConfig.getName());
            try {
                //测试移动
                testMailMove(store);
                //先复制，再删除
//                testMailCopyAndDelete(store);
            } catch (Exception e) {
                log.info("不支持的邮箱品牌：{}", mailConfig.getName());
                e.printStackTrace();
            }
            store.close();
        }
    }

    @Test
    public void testQQSendMessageCount() throws MessagingException {
        Store store = MailConnectUtil.getQQStore();
        IMAPFolder folder = (IMAPFolder) store.getFolder("Sent Messages");
        folder.open(Folder.READ_ONLY);
        Message messageByUID = folder.getMessageByUID(207);
        System.out.println(messageByUID != null ? "查询出消息" : "没有查询出消息");
        for (Message message : folder.getMessages()) {
            log.info("{}", folder.getUID(message));
        }
        System.out.println(folder.getMessageCount());
        folder.close();
    }

    @Test
    public void testCopyDeleteWay() throws MessagingException {
        Store store = MailConnectUtil.getQQStore();
        testMailCopyAndDelete(store);
    }

    @SneakyThrows
    @Test
    public void testMoveAfterMailByUid() {
        MailConnectUtil.MailConfig mailConfig = new MailConnectUtil.MailConfig("aliyun", "imap.mxhichina.com", 993, "chandao@ideerso.com", "Gqilu2022", "imap"); // ✅
        MailConnectUtil.MailConnection connection = MailConnectUtil.createMailConnectionWithConfig(mailConfig);
        Store store = connection.getStore();
        IMAPFolder folder = (IMAPFolder) store.getFolder("已删除邮件");
        folder.open(Folder.READ_ONLY);
        log.info("最大的uid:{}", folder.getUIDNext());
        Message messageByUID = folder.getMessageByUID(9629);
        Assertions.assertNotNull(messageByUID);
        Assertions.assertNotNull(folder.getUID(messageByUID));
        folder.close(false);
    }

    @SneakyThrows
    @Test
    public void testDeletedByUid() {
        MailConnectUtil.MailConfig mailConfig = new MailConnectUtil.MailConfig("aliyun", "imap.mxhichina.com", 993, "chandao@ideerso.com", "Gqilu2022", "imap"); // ✅
        MailConnectUtil.MailConnection connection = MailConnectUtil.createMailConnectionWithConfig(mailConfig);
        Store store = connection.getStore();
        IMAPFolder folder = (IMAPFolder) store.getFolder("INBOX");
        folder.open(Folder.READ_ONLY);
        Message messageByUID = folder.getMessageByUID(14695);
        Assertions.assertNotNull(messageByUID);
        Assertions.assertNotNull(folder.getUID(messageByUID));
        folder.close(false);
    }

    @SneakyThrows
    @Test
    public void testNewMail() {
        MailConnectUtil.MailConfig mailConfig = new MailConnectUtil.MailConfig("aliyun", "imap.mxhichina.com", 993, "chandao@ideerso.com", "Gqilu2022", "imap"); // ✅
        MailConnectUtil.MailConnection connection = MailConnectUtil.createMailConnectionWithConfig(mailConfig);
        Store store = connection.getStore();
        IMAPFolder folder = (IMAPFolder) store.getFolder("INBOX");
        folder.open(Folder.READ_ONLY);
        Message message = folder.getMessage(folder.getMessageCount());
        log.info("message的uid:{}", folder.getUID(message));
        log.info("{}的总邮件数为：{}", folder.getFullName(), folder.getMessageCount());
        Assertions.assertNotNull(message);
        Assertions.assertNotNull(folder.getUID(message));
        folder.close(false);
    }

    @SneakyThrows
    @Test
    public void test163MailConnect() {
        MailConnectUtil.MailConfig mailConfig = new MailConnectUtil.MailConfig("163邮箱", "imap.163.com", 993, "nieyu0505@163.com", "NLIAADHBUIUZKFEN", "imap"); // ✅
        MailConnectUtil.MailConnection connection = MailConnectUtil.createMailConnectionWithConfig(mailConfig);
        Store store = connection.getStore();
        if (store instanceof IMAPStore imapStore) {
            // 客户端在登录 IMAP 服务器后，主动向服务器发送一些身份信息（客户端类型、版本、厂商等），帮助服务器识别客户端来源。 如果没有发送，服务器可能会拒绝连接或者限制功能。
            imapStore.id(ImapStoreIdMap.STORE_MAP);
        }
        IMAPFolder folder = (IMAPFolder) store.getFolder("INBOX");
        folder.open(Folder.READ_ONLY);
        if (store instanceof IMAPStore imapStore) {
            // 客户端在登录 IMAP 服务器后，主动向服务器发送一些身份信息（客户端类型、版本、厂商等），帮助服务器识别客户端来源。 如果没有发送，服务器可能会拒绝连接或者限制功能。
            imapStore.id(ImapStoreIdMap.STORE_MAP);
        }
        Folder folder1 = store.getFolder("已发送");
        folder1.open(Folder.READ_ONLY);
    }


    @SneakyThrows
    @Test
    public void testCommandGetUids() {

        IMAPFolder qqFolder = MailConnectUtil.getQQFolder();
        // 通过 doCommand 发送 UID FETCH 命令
        @SuppressWarnings("unchecked")
        List<String> responses = (List<String>) qqFolder.doCommand(new IMAPFolder.ProtocolCommand() {
            @SneakyThrows
            @Override
            public Object doCommand(IMAPProtocol protocol) throws ProtocolException {
                // 执行原始命令：获取前 10 封邮件的 UID
                protocol.writeCommand("UID FETCH 1:* (UID)", null);
                List<String> lines = new ArrayList<>();
                Response r;
                while (true) {
                    r = protocol.readResponse();
                    if (r.isOK() || r.isNO() || r.isBAD()) {
                        break;
                    }
                    lines.add(r.toString());
                }
                return lines;
            }
        });

        Pattern p = Pattern.compile("UID (\\d+)");
        List<Long> uids = new ArrayList<>();
        for (String line : responses) {
            Matcher m = p.matcher(line);
            if (m.find()) {
                uids.add(Long.parseLong(m.group(1)));
            }
        }
        qqFolder.close();
        System.out.println(uids);
    }

    @Test
    public void testReciveWithImap() throws Exception {
        String user = "nieyu0505@163.com";// 邮箱的用户名
        String password = "NLIAADHBUIUZKFEN"; // 邮箱的密码

        Properties prop = System.getProperties();
        prop.put("mail.store.protocol", "imap");
        prop.put("mail.imap.host", "imap.163.com");
        prop.put("mail.smtp.auth", "true");

        //这部分就是解决异常的关键所在，设置IAMP ID信息
        HashMap IAM = new HashMap();
        //带上IMAP ID信息，由key和value组成，例如name，version，vendor，support-email等。
        // 这个value的值随便写就行
        IAM.put("name", "myname");
        IAM.put("version", "1.0.0");
        IAM.put("vendor", "myclient");
        IAM.put("support-email", "testmail@test.com");

        Session session = Session.getInstance(prop);
        // 使用imap会话机制，连接服务器
        int total = 0;
        IMAPStore store = (IMAPStore) session.getStore("imap");
        store.connect(user, password);
        store.id(IAM);

        IMAPFolder folder = (IMAPFolder) store.getFolder("INBOX"); // 收件箱
        folder.open(Folder.READ_WRITE);
        // 获取总邮件数
        total = folder.getMessageCount();
        System.out.println("-----------------共有邮件：" + total + " 封--------------");
        // 得到收件箱文件夹信息，获取邮件列表
        System.out.println("未读邮件数：" + folder.getUnreadMessageCount());
        Message[] messages = folder.getMessages();
        int messageNumber = 0;
        for (Message message : messages) {
            System.out.println("发送时间：" + message.getSentDate());
            System.out.println("主题：" + message.getSubject());
            System.out.println("内容：" + message.getContent());
            Flags flags = message.getFlags();
            if (flags.contains(Flags.Flag.SEEN)) {
                System.out.println("这是一封已读邮件");
            } else {
                System.out.println("未读邮件");
            }

            //每封邮件都有一个MessageNumber，可以通过邮件的MessageNumber在收件箱里面取得该邮件
            messageNumber = message.getMessageNumber();
        }
        Message message = folder.getMessage(messageNumber);
        System.out.println(message.getContent() + message.getContentType());
        // 释放资源
        if (folder != null) {
            folder.close(true);
        }

        if (store != null) {
            store.close();
        }
    }

    @SneakyThrows
    @Test
    public void testMailMoveCommand() {
        MailConnectUtil.MailConfig mailConfig1 = new MailConnectUtil.MailConfig("aliyun", "imap.mxhichina.com", 993, "chandao@ideerso.com", "Gqilu2022", "imap"); // ✅
        MailConnectUtil.MailConfig mailConfig2 = new MailConnectUtil.MailConfig("263邮箱", "imap.263.net", 993, "sunxk@263.net", "S123QAZ", "imap");
        MailConnectUtil.MailConfig mailConfig3 = new MailConnectUtil.MailConfig("163邮箱", "imap.163.com", 993, "nieyu0505@163.com", "NLIAADHBUIUZKFEN", "imap"); // ✅
        MailConnectUtil.MailConfig mailConfig4 = new MailConnectUtil.MailConfig("Gmail邮箱", "142.251.188.108", 993, "haishengsuc@gmail.com", "cervuziqnxdbpuvj", "imap"); // ✅
        MailConnectUtil.MailConfig mailConfig5 = new MailConnectUtil.MailConfig("QQ邮箱", "imap.qq.com", 993, "1292258400@qq.com", System.getenv("QQ_MAIL_PASSWORD"), "imap");

        List<MailConnectUtil.MailConfig> mailConfigs = Lists.newArrayList(mailConfig1,mailConfig2,mailConfig3,mailConfig4,mailConfig5);
//        List<MailConnectUtil.MailConfig> mailConfigs = Lists.newArrayList(mailConfig5);

        for (MailConnectUtil.MailConfig mailConfig : mailConfigs) {
            MailConnectUtil.MailConnection connection = MailConnectUtil.createMailConnectionWithConfig(mailConfig);
            Store store = connection.getStore();
            // 1) 检查 capability
            boolean supportsMove = false;
            boolean supportsUidPlus = false;
            if (store instanceof IMAPStore) {
                IMAPStore imapStore = (IMAPStore) store;
                supportsMove = imapStore.hasCapability("MOVE");      // 检查 MOVE
                supportsUidPlus = imapStore.hasCapability("UIDPLUS"); // 检查 UIDPLUS（备选）
            }
            log.info("邮箱品牌：{},supportsMove:{},支持supportsUidPlus:{}",mailConfig.getName(), supportsMove,supportsUidPlus);
            store.close();
        }
    }
}
