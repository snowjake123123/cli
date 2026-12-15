package com.huake.erp.mail.util;

import com.sun.mail.imap.IMAPFolder;
import org.junit.jupiter.api.Test;

import javax.mail.Message;

public class UidTest {

    @Test
    public void testRepeatUidLoop() throws Exception {
        IMAPFolder imapFolder = MailConnectUtil.get263Folder();

        for (int i = 0; i < 1000000; i++) { // 循环 100 次，避免无限跑挂住
            int messageCount = imapFolder.getMessageCount();
            Message lastMessage = imapFolder.getMessage(messageCount);
            long uid = imapFolder.getUID(lastMessage);

//            long uidNext = imapFolder.getUIDNext();

//            System.out.println("循环第 " + i + " 次");
//            System.out.println("最大 UID: " + uid);
            if (uid == 4365) {
                System.out.println("出现重复");
            }
//            System.out.println("UIDNEXT: " + uidNext);

//            Message msg = imapFolder.getMessageByUID(uidNext);
//            if (msg != null) {
//                System.out.println("UIDNext 对应的邮件标题: " + msg.getSubject());
//            }

            // 暂停 2 秒，避免频繁请求
//            Thread.sleep(2000);
        }
        imapFolder.close(false);
    }
}
