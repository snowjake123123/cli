package com.huake.erp.mail.util;

import com.sun.mail.imap.IMAPFolder;
import lombok.SneakyThrows;
import org.junit.jupiter.api.Test;

import javax.mail.Message;
import javax.mail.internet.MimeMessage;
import java.util.ArrayList;
import java.util.List;

public class MailConnectUtilTest {

    @SneakyThrows
    @Test
    public void testFirstMailUidQQ() {
        IMAPFolder folder = MailConnectUtil.getQQFolder();
        Message message = folder.getMessage(1);
        long minUid = folder.getUID(message);
        System.out.println("第一个的UID:" + minUid);
        int messageCount = folder.getMessageCount();
        Message lastMessage = folder.getMessage(messageCount);
        long maxUid = folder.getUID(lastMessage);
        System.out.println("最后一个uid：" + maxUid);
    }

    @SneakyThrows
    @Test
    public void testMaxAttachment() {
        List<MimeMessage> messageList = new ArrayList<>();
        IMAPFolder qqFolder = MailConnectUtil.getQQFolder();
        int messageCount = qqFolder.getMessageCount();
        Message[] messages = qqFolder.getMessages(messageCount - 1, messageCount);
        long l = Runtime.getRuntime().freeMemory();
        for (Message message : messages) {
            messageList.add(new MimeMessage((MimeMessage) message));
        }
        long l1 = Runtime.getRuntime().freeMemory();
        System.out.println("使用的内存是：" + (l - l1) / 1024 / 1024);
        qqFolder.close();
    }

    @SneakyThrows
    @Test
    public void testFirstMailUidCD() {
        IMAPFolder folder = MailConnectUtil.getCDFolder();
        Message message = folder.getMessage(1);
        long uid = folder.getUID(message);
        System.out.println("第一个的UID:" + uid);
        int messageCount = folder.getMessageCount();
        Message lastMessage = folder.getMessage(messageCount);
        long lastUid = folder.getUID(lastMessage);
        System.out.println("最后一个uid：" + lastUid);
    }
}
