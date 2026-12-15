package com.huake.erp.mail.constants;

import com.google.common.collect.Sets;

import java.util.Set;


/**
 * 邮箱文件夹常量类
 *
 * @author xiaokang
 * @since 2025-08-06
 */
public final class MailBoxConstant {

    /**
     * POP3只能打开INBOX文件夹，也就是收件箱
     */
    public static final Set<String> FOLDER_INBOX = Sets.newHashSet("INBOX", "inbox", "收件箱", "收件");

    public static final Set<String> FOLDER_SENT = Sets.newHashSet("[gmail]/已发邮件", "已发送", "已发邮件", "已发送邮件", "已发送箱", "寄件", "sent messages", "sent", "发件箱");
    public static final Set<String> FOLDER_JUNK = Sets.newHashSet("[gmail]/垃圾邮件", "junk", "垃圾", "垃圾箱", "垃圾邮件", "spam", "废件", "spam messages", "垃圾文件夹");
    public static final Set<String> FOLDER_DRAFT = Sets.newHashSet("[gmail]/草稿", "草稿箱", "草稿件", "草稿", "draft", "DRAFT");
    public static final Set<String> FOLDER_DELETED = Sets.newHashSet("[gmail]/已删除邮件", "已删除", "已删除邮件", "废弃邮件", "deleted messages", "deleted", "delete");

    /**
     * uid的标识
     */
    public static final String MIME_IMAP_UID = "X-IMAP-UID";

    /**
     * IMAP INTERNALDATE(实际接收时间,毫秒时间戳)的携带标识；
     * MimeMessage 重建会丢失原生 receivedDate，通过该头传递到解析端
     */
    public static final String MIME_INTERNAL_RECEIVED = "X-Internal-Received-Date";

}
