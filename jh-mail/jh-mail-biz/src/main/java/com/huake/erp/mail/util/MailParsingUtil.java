package com.huake.erp.mail.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.unit.DataSizeUtil;
import cn.hutool.core.lang.Tuple;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Maps;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.api.checker.EmailAliasChecker;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.constants.MailBoxConstant;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.util.apache.ApacheCommonMailParser;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.mail.vo.MailContentVo;
import com.huake.erp.mail.vo.receive.EmailReceiveFolder;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.huake.erp.mail.vo.send.MailSendSimpleVo;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.sun.mail.imap.IMAPFolder;
import com.sun.mail.imap.IMAPMessage;
import com.sun.mail.pop3.POP3Folder;
import com.sun.mail.util.FolderClosedIOException;
import lombok.extern.slf4j.Slf4j;

import javax.activation.DataSource;
import javax.mail.Address;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.FolderClosedException;
import javax.mail.Header;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.UIDFolder;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeUtility;
import javax.mail.util.ByteArrayDataSource;
import javax.mail.util.SharedByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Date;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.StringJoiner;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 解析邮箱服务器返回的邮件
 *
 * @author xiaokang
 * @since 2023-02-02
 */
@Slf4j
public final class MailParsingUtil {


    private MailParsingUtil() {
    }

    /**
     * 获取邮箱的基本邮件文件夹信息`
     *
     * @param folder 收件箱对象
     * @return 返回邮箱基本信息
     */
    public static EmailReceiveFolder folderInfo(Folder folder) throws MessagingException {
        EmailReceiveFolder receiveInfo = new EmailReceiveFolder();
        // 由于POP3协议无法获知邮件的状态,所以getUnreadMessageCount得到的是收件箱的邮件总数
        receiveInfo.setUnreadMessageCount(folder.getUnreadMessageCount());
        // 由于POP3协议无法获知邮件的状态,所以下面(删除、新邮件)得到的结果始终都是为0
        receiveInfo.setDeletedMessageCount(folder.getDeletedMessageCount());
        receiveInfo.setNewMessageCount(folder.getNewMessageCount());
        // 获得收件箱中的邮件总数
        receiveInfo.setMessageCount(folder.getMessageCount());
        return receiveInfo;
    }

    /**
     * 获得邮件主题
     *
     * @param msg 邮件内容
     * @return 解码后的邮件主题
     */
    public static String getSubject(MimeMessage msg) throws MessagingException {
        String[] subjects;
        try {
            subjects = msg.getHeader("subject");
        } catch (MessagingException e) {
            subjects = new String[]{msg.getSubject()};
        }
        if (ArrayUtil.isEmpty(subjects)) {
            return "无主题";
        }
        String subject = subjects[0];
        if (CharSequenceUtil.isBlank(subject)) {
            return "无主题";
        } else {
            return MailSubjectParseUtil.getSubject(subject);
        }
    }

    private static InternetAddress getAddress(MimeMessage msg) {
        Address[] froms;
        try {
            froms = msg.getFrom();
        } catch (MessagingException e) {
            return null;
        }
        if (ArrayUtil.isEmpty(froms) || froms.length < 1) {
            return null;
        }
        return ((InternetAddress) froms[0]);
    }

    private static String parse2Address(MimeMessage msg, InternetAddress internetAddress) throws MessagingException {
        if (internetAddress == null) {
            return "";
        }
        // 如果是群组
        if (internetAddress.isGroup()) {
            EmailGroupParser.SenderInfo senderInfo = EmailGroupParser.parseSender(msg);
            if (CharSequenceUtil.isNotBlank(senderInfo.getSenderAccount())) {
                return senderInfo.getSenderAccount();
            }
        }
        if (internetAddress.getAddress() != null) {
            String decodeAddress = decodeText(internetAddress.getAddress());
            List<String> formatEmail = MailIdUtil.formatEmail(decodeAddress);
            if (CollUtil.isNotEmpty(formatEmail)) {
                return formatEmail.get(0);
            }
        }
        if (internetAddress.getPersonal() != null) {
            String decodeAddress = decodeText(internetAddress.getPersonal());
            List<String> formatEmail = MailIdUtil.formatEmail(decodeAddress);
            if (CollUtil.isNotEmpty(formatEmail)) {
                return formatEmail.get(0);
            }
        }
        return "";
    }

    /**
     * 获得邮件发件账号
     *
     * @param msg 邮件内容
     * @return 姓名 Email地址
     */
    public static String getFromAddress(MimeMessage msg) throws MessagingException {
        InternetAddress internetAddress = getAddress(msg);
        // 是标准邮箱格式 直接返回
        String parse2Address = parse2Address(msg, internetAddress);
        // 从sender信息获取
        if (CharSequenceUtil.isEmpty(parse2Address)) {
            internetAddress = getAddressFromSender(msg);
            parse2Address = parse2Address(msg, internetAddress);
        }
        // 从头信息获取
        if (CharSequenceUtil.isEmpty(parse2Address)) {
            internetAddress = getAddressFromHeader(msg);
            parse2Address = parse2Address(msg, internetAddress);
        }
        // 如果实在没有发件人 则从回复地址尝试获取
        if (CharSequenceUtil.isEmpty(parse2Address)) {
            parse2Address = getReplyTo(msg);
        }
        if (internetAddress != null && CharSequenceUtil.isNotBlank(parse2Address) && internetAddress.isGroup()) {
            return parse2Address.replace(":;", "");
        }
        return parse2Address;
    }

    private static InternetAddress getAddressFromHeader(MimeMessage msg) throws MessagingException {
        Enumeration<Header> allHeaders = msg.getAllHeaders();
        while (allHeaders.asIterator().hasNext()) {
            Header next = allHeaders.asIterator().next();
            if (Objects.equals(next.getName(), "X-ME-IP") && MailIdUtil.isEmail(next.getValue())) {
                return new InternetAddress(MailIdUtil.handleContactAddress(next.getValue()));
            }
        }
        return null;
    }

    private static InternetAddress getAddressFromSender(MimeMessage msg) throws MessagingException {
        Address msgSender = msg.getSender();
        if (msgSender == null) {
            return null;
        }
        return ((InternetAddress) msgSender);
    }

    /**
     * 获得邮件发件人昵称 截取前30个字符
     *
     * @param msg 邮件内容
     * @return 邮件发件人昵称
     */
    public static String getFromPerson(MimeMessage msg) throws MessagingException {
        InternetAddress internetAddress = getAddress(msg);
        if (internetAddress == null) {
            internetAddress = getAddressFromSender(msg);
        }
        if (internetAddress != null) {
            String decodeText;
            // 如果是群组
            if (internetAddress.isGroup()) {
                EmailGroupParser.SenderInfo senderInfo = EmailGroupParser.parseSender(msg);
                decodeText = senderInfo.getSenderName();
            } else {
                // 截取前30个字符
                decodeText = decodeText(internetAddress.getPersonal());
            }
            if (CharSequenceUtil.isNotEmpty(decodeText) && CharSequenceUtil.length(decodeText) > 30) {
                decodeText = CharSequenceUtil.sub(decodeText, 0, 30);
            }
            return decodeText;
        }
        return "";
    }

    /**
     * 获得邮件发件人
     *
     * @param msg 邮件内容
     * @return 姓名 Email地址
     */
    public static String getPersonAddressFrom(MimeMessage msg) throws MessagingException {
        return getFromPerson(msg) + "<" + getFromAddress(msg) + ">";
    }

    /**
     * 根据收件人类型，获取邮件收件人、抄送和密送地址。如果收件人类型为空，则获得所有的收件人
     * type可选值
     * <p>Message.RecipientType.TO  收件人</p>
     * <p>Message.RecipientType.CC  抄送</p>
     * <p>Message.RecipientType.BCC 密送</p>
     *
     * @param msg  邮件内容
     * @param type 收件人类型
     * @return 邮件地址
     */
    public static String getReceiveAddress(MimeMessage msg, Message.RecipientType type) throws MessagingException {
        StringJoiner recipientAddress = new StringJoiner(StrPool.COMMA);
        Address[] allAddress;
        if (type == null) {
            allAddress = msg.getAllRecipients();
        } else {
            allAddress = msg.getRecipients(type);
        }

        if (ArrayUtil.isEmpty(allAddress)) {
            return "";
        }

        for (Address address : allAddress) {
            InternetAddress internetAddress = (InternetAddress) address;
            String personal = internetAddress.getPersonal();
            String emailAddress = internetAddress.getAddress();

            if (personal != null && !personal.trim().isEmpty()) {
                // 有显示名时，构造 "显示名 <邮箱地址>" 格式
                recipientAddress.add(personal + " <" + emailAddress + ">");
            } else {
                // 没有显示名时，使用邮箱地址的本地部分作为显示名，保持格式一致
                String localPart = emailAddress.contains("@") ? emailAddress.substring(0, emailAddress.indexOf("@")) : emailAddress;
                recipientAddress.add(localPart + " <" + emailAddress + ">");
            }
        }
        String addressString = recipientAddress.toString();
        if (addressString.length() > 3000) {
            return decodeText(addressString.substring(0, 3000));
        }
        return decodeText(addressString);
    }

    /**
     * 获取发送日期
     *
     * @param msg 邮件信息
     * @return #{@since}
     */
    public static Date getSentDate(MimeMessage msg) throws MessagingException {
        return MailSendDateUtil.getSentDate(msg);
    }

    /**
     * 获取收件日期：优先读取重建消息携带的 INTERNALDATE 头，
     * 头缺失时回退 MimeMessage 原生解析(对重建消息通常返回 null)
     *
     * @param msg 邮件信息
     * @return 实际接收时间，取不到返回 null
     */
    public static Date getReceivedDate(MimeMessage msg) throws MessagingException {
        String[] carried = msg.getHeader(MailBoxConstant.MIME_INTERNAL_RECEIVED);
        if (ArrayUtil.isNotEmpty(carried)) {
            try {
                return new Date(Long.parseLong(carried[0]));
            } catch (NumberFormatException e) {
                log.warn("解析实际接收时间携带头失败: {}", carried[0]);
            }
        }
        return msg.getReceivedDate();
    }

    /**
     * 重建文件夹内消息：MimeMessage 重建会丢失原生 INTERNALDATE，
     * 必须趁 Folder 打开期间将实际接收时间以自定义头携带到重建消息上，供解析端读取。
     * 凡重建后要进入解析/入库链路的消息，必须走本方法，不得散落 new MimeMessage((MimeMessage) ...) 直连重建
     *
     * @param source 文件夹中的原生消息或上游已携带接收时间的重建消息
     * @return 携带实际接收时间的重建消息
     */
    public static MimeMessage rebuildMessage(Message source) throws MessagingException {
        MimeMessage sourceMsg = (MimeMessage) source;
        MimeMessage rebuilt = new MimeMessage(sourceMsg);
        carryReceivedDate(rebuilt, getReceivedDate(sourceMsg));
        return rebuilt;
    }

    /**
     * 从 IMAP 原文重建历史邮件。历史同步不使用远端 FLAGS，直接读取原文可避免复制构造器逐封请求。
     */
    static MimeMessage rebuildHistoryMessage(Message source) throws MessagingException {
        if (!(source instanceof IMAPMessage imapMessage)) {
            return rebuildMessage(source);
        }
        int expectedSize = imapMessage.getSize();
        try (InputStream content = imapMessage.getMimeStream()) {
            byte[] rawMessage = content.readAllBytes();
            // JavaMail 可将服务器拒绝 BODY FETCH 当作流结束，须校验已读取的原文长度。
            if (rawMessage.length == 0 || rawMessage.length < expectedSize) {
                throw new MessagingException("历史邮件原文不完整，预期字节数 " + expectedSize + "，已读取 " + rawMessage.length);
            }
            MimeMessage rebuilt = new MimeMessage(imapMessage.getSession(), new SharedByteArrayInputStream(rawMessage));
            // 原文已有携带头时直接保留，缺失时从仍打开的文件夹读取 INTERNALDATE。
            if (getReceivedDate(rebuilt) == null) {
                carryReceivedDate(rebuilt, imapMessage.getReceivedDate());
            }
            return rebuilt;
        } catch (IOException e) {
            throw new MessagingException("读取历史邮件原文失败", e);
        }
    }

    /**
     * 携带文件夹返回的实际收件时间，供解析和入库读取。
     */
    private static void carryReceivedDate(MimeMessage rebuilt, Date received) throws MessagingException {
        if (received != null) {
            rebuilt.setHeader(MailBoxConstant.MIME_INTERNAL_RECEIVED, String.valueOf(received.getTime()));
        }
    }

    /**
     * 判断邮件是否已读
     *
     * @param msg 邮件内容
     * @return 如果邮件已读返回true, 否则返回false
     */
    public static boolean isSeen(MimeMessage msg) throws MessagingException {
        return msg.getFlags().contains(Flags.Flag.SEEN);
    }

    /**
     * 判断邮件是否需要阅读回执
     *
     * @param msg 邮件内容
     * @return 需要回执返回true, 否则返回false
     */
    public static boolean isReceiptSign(MimeMessage msg) throws MessagingException {
        String[] headers = msg.getHeader("Disposition-Notification-To");
        if (headers != null) {
            return true;
        } else {
            Enumeration<Header> allHeaders = msg.getAllHeaders();
            while (allHeaders.hasMoreElements()) {
                if (allHeaders.nextElement().getName().equalsIgnoreCase("Disposition-Notification-To")) {
                    return true;
                }
            }
        }
        return false;
    }


    /**
     * 获取邮件回复message-id
     *
     * @param msg 邮件消息
     */
    public static String getReferences(MimeMessage msg) throws MessagingException {
        String[] references = msg.getHeader("References");
        if (ArrayUtil.isNotEmpty(references)) {
            return references[0];
        }
        return null;
    }

    /**
     * 回复人
     *
     * @param msg 邮件信息
     * @return boolean
     */
    public static String getReplyTo(MimeMessage msg) throws MessagingException {
        Address[] replyTo = msg.getReplyTo();
        if (ArrayUtil.isEmpty(replyTo)) {
            return "";
        }
        StringJoiner toReplayAddress = new StringJoiner(StrPool.COMMA);
        for (Address address : replyTo) {
            InternetAddress internetAddress = (InternetAddress) address;
            // 统一返回格式，与getReceiveAddress保持一致
            String personal = internetAddress.getPersonal();
            String emailAddress = internetAddress.getAddress();

            if (personal != null && !personal.trim().isEmpty()) {
                toReplayAddress.add(personal + " <" + emailAddress + ">");
            } else {
                String localPart = emailAddress.contains("@") ? emailAddress.substring(0, emailAddress.indexOf("@")) : emailAddress;
                toReplayAddress.add(localPart + " <" + emailAddress + ">");
            }
        }
        String replyAddress = toReplayAddress.toString();
        // 如果回复地址不是空 且不包含 @ 返回空
        if (CharSequenceUtil.isNotBlank(replyAddress) && (replyAddress.contains(StrPool.AT))) {
            return String.join(",", MailIdUtil.formatEmail(decodeText(replyAddress)));
        }
        return "";
    }

    /**
     * 获得邮件的优先级
     *
     * @param msg 邮件内容
     * @return 1(High):紧急  3:普通(Normal)  5:低(Low)
     */
    public static String getPriority(MimeMessage msg) throws MessagingException {
        String priority = "普通";
        String[] headers = msg.getHeader("X-Priority");
        if (headers != null) {
            String headerPriority = headers[0];
            if (headerPriority.contains("1") || headerPriority.contains("High")) {
                priority = "紧急";
            } else if (headerPriority.contains("5") || headerPriority.contains("Low")) {
                priority = "低";
            } else {
                priority = "普通";
            }
        }
        return priority;
    }


    /**
     * 文本解码
     *
     * @param encodeText 解码MimeUtility.encodeText(String text)方法编码后的文本
     * @return 解码后的文本
     */
    public static String decodeText(String encodeText) {
        if (CharSequenceUtil.isEmpty(encodeText)) {
            return "";
        }
        try {
            String decodeText = MimeUtility.decodeText(encodeText);
            decodeText = decodeText.replace("\"", "");
            decodeText = decodeText.replace("\\", "");
            decodeText = decodeText.replace("'", "");
            return decodeText;
        } catch (UnsupportedEncodingException e) {
            return "";
        }
    }

    /**
     * 收集降级解析的邮件附件，统一解码并清理附件文件名。
     *
     * @param dataSource 附件数据源
     * @param mailId     邮件ID
     * @param objType    附件业务类型
     * @param tuples     附件容器
     * @return 本次新增附件数量，重复附件或空数据源返回0
     * @throws IOException 读取附件或解码文件名失败
     */
    public static int storeDataSource(DataSource dataSource, Long mailId, Integer objType, List<Tuple> tuples) throws IOException {
        if (Objects.isNull(dataSource)) {
            return 0;
        }
        String fileName = decodeFileText(dataSource.getName());
        ByteArrayDataSource byteArrayDataSource = new ByteArrayDataSource(dataSource.getInputStream(), dataSource.getContentType());
        byteArrayDataSource.setName(fileName);
        for (Tuple tuple : tuples) {
            if (Objects.isNull(tuple)) {
                continue;
            }
            ByteArrayDataSource partFile = tuple.get(0);
            // 如果文件名称和文件大小都一样 说明存在 本次忽略
            if (Objects.nonNull(partFile) && Objects.nonNull(partFile.getInputStream()) && Objects.nonNull(byteArrayDataSource.getInputStream())
                    && Objects.equals(partFile.getName(), fileName)
                    && partFile.getInputStream().available() == byteArrayDataSource.getInputStream().available()
            ) {
                return 0;
            }
        }
        Tuple tuple = new Tuple(byteArrayDataSource, mailId, objType, fileName, getDataSourceMd5Code(byteArrayDataSource));
        tuples.add(tuple);
        return 1;
    }

    private static String getDataSourceMd5Code(ByteArrayDataSource dataSource) {
        try (InputStream inputStream = dataSource.getInputStream()) {
            // 文件唯一标识码
            return DigestUtil.md5Hex(inputStream);
        } catch (Exception e) {
            log.error("parseAllFileCode error ignore");
        }
        return null;
    }


    /**
     * 收集邮件附件，统一解码并清理附件文件名。
     *
     * @param is          附件输入流
     * @param contentType 附件内容类型
     * @param mailId      邮件ID
     * @param objType     附件业务类型
     * @param fileName    附件文件名
     * @param tuples      附件容器
     * @throws IOException 读取附件或解码文件名失败
     */
    public static void storeAttachment(InputStream is, String contentType, Long mailId, Integer objType, String fileName, List<Tuple> tuples) throws IOException {
        fileName = decodeFileText(fileName);
        ByteArrayDataSource byteArrayDataSource = new ByteArrayDataSource(is, contentType);
        byteArrayDataSource.setName(fileName);
        for (Tuple tuple : tuples) {
            if (Objects.isNull(tuple)) {
                continue;
            }
            ByteArrayDataSource partFile = tuple.get(0);
            Integer type = tuple.get(2);
            // 如果文件名称和文件大小都一样 说明存在 本次忽略
            if (Objects.nonNull(partFile) && Objects.nonNull(partFile.getInputStream()) && Objects.nonNull(byteArrayDataSource.getInputStream())
                    && Objects.equals(partFile.getName(), byteArrayDataSource.getName())
                    && partFile.getInputStream().available() == byteArrayDataSource.getInputStream().available()
                    && type.equals(objType)
            ) {
                return;
            }
        }
        Tuple tuple = new Tuple(byteArrayDataSource, mailId, objType, fileName, getDataSourceMd5Code(byteArrayDataSource));
        tuples.add(tuple);
    }


    /**
     * 解码附件文件名，并过滤控制字符。
     *
     * @param fileName 附件文件名
     * @return 处理后的附件文件名
     * @throws UnsupportedEncodingException 文件名声明的字符编码不受支持
     */
    private static String decodeFileText(String fileName) throws UnsupportedEncodingException {
        if (CharSequenceUtil.isBlank(fileName)) {
            return "attachment";
        }
        // Base64 区分大小写，解码前必须保留原始内容
        String decodedName = MimeUtility.decodeText(fileName);
        String cleanedName = decodedName.replaceAll("[\\p{Cc}\\x{FFFE}\\x{FFFF}]", "");
        return CharSequenceUtil.isBlank(cleanedName) ? "attachment" : cleanedName;
    }


    /**
     * 转换为接收邮件
     *
     * @param msg 邮件信息
     * @return #{@link MailAllFieldVo}
     */
    public static MailAllFieldVo convertMailInfo(MailAuthInfo authInfo, String uid, String subject, String fromAddress, MimeMessage msg)
            throws MessagingException, IOException {
        Map<String, Long> uidMailIdMap = authInfo.getUidMailIdMap();
        Long mailId = IdWorker.getId();
        // 2次同步邮件内容时 使用已有的mailId
        if (MapUtil.isNotEmpty(uidMailIdMap) && uidMailIdMap.containsKey(uid)) {
            mailId = uidMailIdMap.get(uid);
        }
        MailAllFieldVo fieldVo = new MailAllFieldVo();
        fieldVo.setMailId(mailId);
        fieldVo.setOrgId(authInfo.getOrgId());
        fieldVo.setTenantId(authInfo.getTenantId());
        fieldVo.setAccountId(authInfo.getAccountId());
        fieldVo.setAccountNo(authInfo.getUser());
        fieldVo.setUid(uid);
        fieldVo.setFolderId(authInfo.getFolderId());
        fieldVo.setFolderFullName(authInfo.getFolderFullName());
        fieldVo.setFolderType(authInfo.getFolderType());
        fieldVo.setMessageId(msg.getMessageID());
        fieldVo.setSubject(subject);
        fieldVo.setCcAddress(MailParsingUtil.getReceiveAddress(msg, Message.RecipientType.CC));
        fieldVo.setBccAddress(MailParsingUtil.getReceiveAddress(msg, Message.RecipientType.BCC));
        fieldVo.setIpAddress(MailParsingIpUtil.getIpAddress(msg));

        fieldVo.setReceiveAddress(MailParsingUtil.getReceiveAddress(msg, Message.RecipientType.TO));
        fieldVo.setFromAddress(fromAddress);
        fieldVo.setFromPerson(MailParsingUtil.getFromPerson(msg));

        Date sentDate = MailParsingUtil.getSentDate(msg);
        fieldVo.setSendDate(sentDate);
        // 待跟进截止顺序使用邮件服务的实际接收时点；未知时保持为空，不能以同步时间代替。
        Date receivedDate = MailParsingUtil.getReceivedDate(msg);
        fieldVo.setReceivedDate(receivedDate);
        fieldVo.setSendStatus(MailSendStatusEnum.SUCCESS.getKey());
        fieldVo.setIsSeen(false);
        fieldVo.setPriority(MailParsingUtil.getPriority(msg));
        fieldVo.setIsReceiptSign(MailParsingUtil.isReceiptSign(msg));
        fieldVo.setMailSize(DataSizeUtil.format(msg.getSize()));
        fieldVo.setReferences(MailParsingUtil.getReferences(msg));

        // 邮件回复地址
        String replyTo = MailParsingUtil.getReplyTo(msg);
        fieldVo.setReplayTo(getReplyTo(fieldVo.getFromAddress(), replyTo));
        fieldVo.setUniqueKey(MailUniqueIdGenerator.generateUniqueId(msg));

        // 优先javax mail解析 如果解析失败再使用ApacheCommonMail 解析
        try {
            // 邮件附件
            List<Tuple> tuples = new ArrayList<>();
            Map<String, String> innerImg = Maps.newHashMap();
            MailCidParsingUtil.parseCidAttachment(msg, new AtomicInteger(0), fieldVo.getMailId(), tuples, innerImg);
            MailContentVo mailContentVo = ApacheCommonMailParser.parseContent(msg);
            fieldVo.setContent(mailContentVo.getContent().toString());
            AtomicInteger attachmentCount = new AtomicInteger(0);
            MailAttachmentParseUtil.saveAttachment(msg, subject, attachmentCount, fieldVo.getMailId(), tuples);
            // 如果没有解析到附件 更改附件标识
            fieldVo.setTuples(tuples);
            // 内联图片
            if (fieldVo.getTuples().stream().anyMatch(tub -> Objects.equals(FileObjTypeEnum.MAIL_CONTENT_ATTACHMENT.getObjType(), tub.get(2)))) {
                fieldVo.setCidAttachment(innerImg);
                fieldVo.setHasCidAttachment(true);
            }
            // 如果没有解析到附件 更改附件标识
            if (fieldVo.getTuples().stream().anyMatch(tub -> Objects.equals(FileObjTypeEnum.MAIL_ATTACHMENT.getObjType(), tub.get(2)))) {
                fieldVo.setHasAttachment(true);
            }
            return fieldVo;
        } catch (MessagingException e) {
            if (e instanceof FolderClosedException) {
                log.debug("parse msg folderClosedException");
            } else {
                log.debug("parse msg other exception", e);
            }
            throw e;
        } catch (IOException e) {
            log.error("javax mail parse exception！reParse use apache common mails");
            if (e instanceof FolderClosedIOException ee) {
                log.debug("parse msg folderClosedIOException");
                throw e;
            }
            try {
                // 一次降级
                parse2EmlFile(authInfo, msg, fieldVo);
            } catch (IOException | MessagingException ex) {
                try {
                    // 二次降级
                    ApacheCommonMailParser.parse2Mail(msg, fieldVo);
                } catch (Exception exc) {
                    log.error("apache common mails parse exception accountId = {}, user = {}", authInfo.getAccountId(), authInfo.getUser(), ex);
                    throw ex;
                }
            }
            return fieldVo;
        }
    }


    /**
     * 解析邮件内容 只需要邮件正文和邮件附件
     *
     * @param authInfo    邮件认证信息
     * @param mimeMessage 邮件信息
     * @param fieldVo     邮件信息
     * @throws IOException
     * @throws MessagingException
     */
    public static void parse2EmlFile(MailAuthInfo authInfo, MimeMessage mimeMessage, MailAllFieldVo fieldVo) throws IOException, MessagingException {
        File emlFile = MailEmlUtil.saveEmailAsEml(mimeMessage);
        Properties props = new Properties();
        Session session = Session.getInstance(props);
        try (FileInputStream fis = new FileInputStream(emlFile)) {
            MimeMessage emlMsg = new MimeMessage(session, fis);
            List<MailAllFieldVo> mailAllFieldVos = MailParsingJob.syncParseMsg(authInfo, emlMsg);
            if (CollUtil.isNotEmpty(mailAllFieldVos)) {
                MailAllFieldVo mailAllFieldVo = mailAllFieldVos.get(0);
                fieldVo.setContent(mailAllFieldVo.getContent());
                fieldVo.setTuples(mailAllFieldVo.getTuples());
                fieldVo.setCidAttachment(mailAllFieldVo.getCidAttachment());
                fieldVo.setHasCidAttachment(mailAllFieldVo.getHasCidAttachment());
                fieldVo.setHasAttachment(mailAllFieldVo.getHasAttachment());
            }
        } finally {
            FileUtil.del(emlFile);
        }
    }


    /**
     * 转换为接收邮件
     *
     * @param msg 邮件信息
     * @return #{@link MailInfo}
     */
    public static MailSendSimpleVo convertMailSimpleInfo(String uid, MimeMessage msg) throws MessagingException {
        MailSendSimpleVo simpleVo = new MailSendSimpleVo();
        simpleVo.setUid(uid);
        simpleVo.setMessageId(msg.getMessageID());
        Date sentDate = MailParsingUtil.getSentDate(msg);
        simpleVo.setSendDate(sentDate);
        simpleVo.setMailSize(DataSizeUtil.format(msg.getSize()));
        return simpleVo;
    }


    public static String getReplyTo(String fromAddress, String replyTo) {
        // 判断发件人和回复地址是否相同
        boolean same = EmailAliasChecker.isSameEmailAccount(fromAddress, replyTo);
        // 发件人和回复地址相同 则回复地址为空 前端不显示 否则 前端显示并回复邮件时用回复地址
        if (same) {
            return "";
        } else {
            return replyTo;
        }
    }


    /**
     * 查询邮件uid
     *
     * @param folder 收件箱文件夹
     * @param msg    邮件消息
     * @return uid
     */
    public static String getMsgUid(Folder folder, Message msg) throws MessagingException {

        if (Objects.isNull(msg)) {
            log.error("getMsgUid msg is null");
            throw new MessagingException("message is null");
        }
        if (folder instanceof IMAPFolder) {
            UIDFolder uf = (UIDFolder) folder;
            return String.valueOf(uf.getUID(msg));
        }
        if (folder instanceof POP3Folder pop3Folder) {
            return pop3Folder.getUID(msg);
        }
        return IdUtil.fastUUID();
    }


    /**
     * 查询邮件uid
     *
     * @param msg 邮件消息
     * @return uid
     */
    public static String getMsgUid(MimeMessage msg) throws MessagingException {

        if (Objects.isNull(msg)) {
            log.error("getMsgUid msg is null");
            throw new MessagingException("message is null");
        }

        String[] header = msg.getHeader(MailBoxConstant.MIME_IMAP_UID);
        if (header != null && header.length > 0) {
            return header[0];
        }
        return null;
    }


    /**
     * 查询指定邮箱文件夹下一个邮件uid，仅限于imap协议下
     *
     * @param folder 收件箱文件夹
     * @return uid
     */
    public static String getUIDNext(Folder folder) throws MessagingException {
        if (folder instanceof IMAPFolder) {
            UIDFolder uf = (UIDFolder) folder;
            return String.valueOf(uf.getUIDNext());
        }
        throw new ServiceException(MailErrorCode.E60512);
    }

}
