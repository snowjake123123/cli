package com.huake.erp.mail.util;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.mail.constants.MailBoxConstant;
import com.sun.mail.imap.IMAPFolder;
import lombok.Getter;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;

import javax.mail.Address;
import javax.mail.BodyPart;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Multipart;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 邮件唯一id生成器
 *
 * @author xiaokang
 * @since 2025-02-21
 */
@Slf4j
public class MailUniqueIdGenerator {

    // 默认用于计算哈希的邮件头字段
    private static final String[] DEFAULT_HASH_HEADERS = {"Date", "From", "To", "Subject", "MIME-Version", "Content-Type", "Content-Disposition", "User-Agent", "X-Priority"};

    // 包含邮件地址的头字段（需要去除引号）
    private static final Set<String> ADDRESS_HEADERS = Set.of("from", "to", "cc", "bcc", "reply-to", "sender", "return-path", "delivered-to", "x-original-to");

    /**
     * 邮件主题标签提取正则表达式
     * 匹配格式: Re: [标签] 主题内容
     */
    private static final Pattern SUBJECT_TAG_PATTERN = Pattern.compile("^(Re: )*(\\[\\w[\\w_-]*\\w\\] )+(.+)", Pattern.DOTALL);


    /**
     * 生成邮件唯一ID
     * 优先使用Message-ID，如果不存在则使用邮件内容哈希
     *
     * @param message 邮件消息对象
     * @return 唯一ID
     */
    @SneakyThrows
    public static String generateUniqueId(Message message) {
        return generateUniqueId(new MimeMessage((MimeMessage) message));
    }

    /**
     * 生成邮件唯一ID
     * 优先使用Message-ID，如果不存在则使用邮件内容哈希
     *
     * @param message 邮件消息对象
     * @return 唯一ID
     */
    public static String generateUniqueId(MimeMessage message) {
        long totalStartTime = System.nanoTime();
        String strategy;
        String uid = null;
        try {
            String[] headUids = message.getHeader(MailBoxConstant.MIME_IMAP_UID);
            if (ArrayUtil.isEmpty(headUids)) {
                uid = getMessageUidSafely(message);
            } else {
                uid = headUids[0];
            }
            // 优先尝试使用Message-ID
            long messageIdStartTime = System.nanoTime();
            String messageId = message.getMessageID();
            if (messageId != null && !messageId.trim().isEmpty()) {
                strategy = "Message-ID策略";
                log.debug("使用Message-ID生成唯一标识: {}", messageId);
                String result = generateUniqueId(messageId);

                // 获取邮件信息用于日志
                String folderName = getMessageFolderSafely(message);


                long totalDuration = System.nanoTime() - totalStartTime;
                log.debug("邮件唯一ID生成完成 - 策略: {}, 文件夹: {}, UID: {}, 总耗时: {}ms",
                        strategy, folderName, uid, String.format("%.2f", totalDuration / 1_000_000.0));

                return result;
            }
            long messageIdDuration = System.nanoTime() - messageIdStartTime;
            log.debug("Message-ID提取耗时: {}ms", String.format("%.2f", messageIdDuration / 1_000_000.0));

            // 如果Message-ID不存在，获取邮件信息用于日志，然后使用邮件内容哈希
            String subject = getMessageSubjectSafely(message);
            String folderName = getMessageFolderSafely(message);

            log.debug("Message-ID不存在，使用邮件内容生成哈希 - 主题: {}, 文件夹: {}, UID: {}", subject, folderName, uid);

            try {
                long contentStartTime = System.nanoTime();
                strategy = "邮件头+邮件内容+附件策略";
                String result = generateMessageHashWithAttachments(message, true, true, uid);
                long contentDuration = System.nanoTime() - contentStartTime;
                long totalDuration = System.nanoTime() - totalStartTime;

                log.debug("邮件唯一ID生成完成 - 策略: {}, 文件夹: {}, UID: {}, 内容解析耗时: {}ms, 总耗时: {}ms",
                        strategy, folderName, uid, String.format("%.2f", contentDuration / 1_000_000.0),
                        String.format("%.2f", totalDuration / 1_000_000.0));

                return result;
            } catch (Exception contentEx) {
                long objectStartTime = System.nanoTime();
                strategy = "邮件对象策略";
                log.warn("邮件内容哈希计算失败，使用整个邮件对象计算哈希 - 主题: {}, 文件夹: {}, UID: {}", subject, folderName, uid, contentEx);
                String result = generateMessageObjectHashStreaming(message);
                long objectDuration = System.nanoTime() - objectStartTime;
                long totalDuration = System.nanoTime() - totalStartTime;

                log.debug("邮件唯一ID生成完成 - 策略: {}, 文件夹: {}, UID: {}, 对象解析耗时: {}ms, 总耗时: {}ms",
                        strategy, folderName, uid, String.format("%.2f", objectDuration / 1_000_000.0),
                        String.format("%.2f", totalDuration / 1_000_000.0));

                return result;
            }

        } catch (Exception e) {
            // 获取邮件信息用于错误日志
            String subject = getMessageSubjectSafely(message);
            String folderName = getMessageFolderSafely(message);

            // 输出详细的错误信息
            log.error("生成邮件唯一ID失败 - 主题: {}, 文件夹: {}, UID: {}", subject, folderName, uid, e);

            // 降级处理：使用时间戳和随机数
            String fallbackId = DigestUtils.md5Hex(System.currentTimeMillis() + "_" + Math.random());
            long totalDuration = System.nanoTime() - totalStartTime;

            log.warn("使用降级策略生成ID: {} - 主题: {}, 文件夹: {}, UID: {}, 总耗时: {}ms", fallbackId, subject, folderName, uid, String.format("%.2f", totalDuration / 1_000_000.0));

            return fallbackId;
        }
    }

    /**
     * 基于Message对象生成唯一ID（兼容旧接口）
     */
    public static String generateUniqueId(String messageId) {
        return HashUtil.sha224Hash(messageId);
    }

    /**
     * 生成用于判重的组合key
     * 当前实现：uniqueKey + accountId
     *
     * @param uniqueKey 邮件的唯一标识
     * @param accountId 账户ID
     * @return 用于判重的组合key
     * @author 杨海生
     * @since 2025-8-23
     */
    public static String generateDuplicateCheckKey(String uniqueKey, Long accountId) {
        if (uniqueKey == null || accountId == null) {
            throw new IllegalArgumentException("uniqueKey和accountId不能为空");
        }
        // 当前逻辑：uniqueKey + "_" + accountId
        // 后续如果不需要accountId，只需要修改这里返回uniqueKey即可
        return uniqueKey + "_" + accountId;
    }

    /**
     * 将uniqueKey集合转换为判重key集合
     *
     * @param uniqueKeys 原始uniqueKey集合
     * @param accountId  账户ID
     * @return 转换后的判重key集合
     * @author 杨海生
     * @since 2025-8-23
     */
    public static Set<String> convertToDuplicateCheckKeys(Set<String> uniqueKeys, Long accountId) {
        if (uniqueKeys == null || uniqueKeys.isEmpty()) {
            return new HashSet<>();
        }
        if (accountId == null) {
            throw new IllegalArgumentException("accountId不能为空");
        }

        return uniqueKeys.stream()
                .map(uniqueKey -> generateDuplicateCheckKey(uniqueKey, accountId))
                .collect(Collectors.toSet());
    }

    /**
     * 安全获取邮件UID
     */
    private static String getMessageUidSafely(Message message) {
        try {
            // 尝试通过UIDFolder接口获取UID
            Folder folder = message.getFolder();
            if (folder instanceof IMAPFolder imapFolder) {
                long uid = imapFolder.getUID(message);
                if (uid != -1) {
                    return String.valueOf(uid);
                }
            }
            // 降级使用消息编号
            return "MSG#" + message.getMessageNumber();
        } catch (Exception e) {
            // 最后降级使用消息编号
            try {
                return "MSG#" + message.getMessageNumber();
            } catch (Exception ex) {
                return "未知UID";
            }
        }
    }


    private static String generateMessageObjectHashStreaming(Message message) {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-224");
        } catch (NoSuchAlgorithmException e) {
            log.error("SHA-224 算法不支持，使用 UUID 降级", e);
            return UUID.randomUUID().toString().replace("-", "");
        }

        long start = System.nanoTime();
        try (DigestOutputStream digestOut = new DigestOutputStream(OutputStream.nullOutputStream(), digest)) {
            // 直接把整个 RFC822 邮件写到 digestOut
            message.writeTo(digestOut);

            // 获取最终哈希值
            byte[] hashBytes = digest.digest();
            String result = bytesToHex(hashBytes);

            long duration = System.nanoTime() - start;
            log.debug("流式SHA-224计算完成，耗时: {}ms", String.format("%.2f", duration / 1_000_000.0));
            return result;

        } catch (Exception e) {
            log.error("流式哈希计算失败，使用 UUID 降级", e);
            return UUID.randomUUID().toString().replace("-", "");
        }
    }

    /**
     * 字节数组转十六进制字符串
     */
    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /**
     * 基于邮件内容生成哈希值（包含附件元数据）
     *
     * @param message            邮件消息对象
     * @param includeBody        是否包含邮件正文
     * @param includeAttachments 是否包含附件元数据
     * @param uid
     * @return SHA-224哈希值
     */
    public static String generateMessageHashWithAttachments(Message message, boolean includeBody, boolean includeAttachments, String uid) throws MessagingException {
        StringBuilder hashInput = new StringBuilder();

        // 处理头部字段
        for (String headerName : DEFAULT_HASH_HEADERS) {
            String[] headerValues = message.getHeader(headerName);
            if (headerValues != null && headerValues.length > 0) {
                String normalizedValue = normalizeHeaderValue(headerName.toLowerCase(), headerValues[0]);
                if (normalizedValue != null && !normalizedValue.trim().isEmpty()) {
                    hashInput.append(headerName).append(": ").append(normalizedValue).append("\n");
                }
            }
        }

        boolean hasContent = false;

        // 如果需要包含邮件正文
        if (includeBody) {
            try {
                String bodyHash = calculateBodyHash(message, false);
                if (StrUtil.isNotBlank(bodyHash)) {
                    hashInput.append("Body: ").append(bodyHash).append("\n");
                }
                hasContent = true;
            } catch (Exception e) {
                String subject = getMessageSubjectSafely(message);
                String folderName = getMessageFolderSafely(message);
                log.warn("计算邮件体哈希失败，跳过正文内容 - 主题: {}, 文件夹: {}, UID: {}", subject, folderName, uid, e);
            }
        }

        // 如果需要包含附件元数据
        if (includeAttachments) {
            try {
                String attachmentMetadata = calculateAttachmentMetadata(message);
                if (!attachmentMetadata.isEmpty()) {
                    hashInput.append("Attachments: ").append(attachmentMetadata).append("\n");
                    hasContent = true;
                }
            } catch (Exception e) {
                String subject = getMessageSubjectSafely(message);
                String folderName = getMessageFolderSafely(message);
                log.warn("计算附件元数据失败，跳过附件信息 - 主题: {}, 文件夹: {}, UID: {}", subject, folderName, uid, e);
            }
        }

        // 如果头部和内容都没有成功获取，抛出异常让上层使用邮件对象哈希
        if (hashInput.isEmpty() || !hasContent) {
            String subject = getMessageSubjectSafely(message);
            String folderName = getMessageFolderSafely(message);

            // 检查是否至少有头部信息
            boolean hasHeaders = false;
            for (String headerName : DEFAULT_HASH_HEADERS) {
                try {
                    String[] headerValues = message.getHeader(headerName);
                    if (headerValues != null && headerValues.length > 0) {
                        hasHeaders = true;
                        break;
                    }
                } catch (Exception ignored) {
                    // 继续检查其他头部
                }
            }

            if (!hasHeaders) {
                throw new RuntimeException("无法获取邮件头部和内容信息 - 主题: " + subject + ", 文件夹: " + folderName + ", UID: " + uid);
            }
        }

        // 使用HashUtil计算SHA-224哈希
        return HashUtil.sha224Hash(hashInput.toString());
    }

    /**
     * 标准化头部字段值
     */
    private static String normalizeHeaderValue(String headerName, String value) {
        if (value == null) {
            return null;
        }

        // 标准化空白字符
        value = value.replaceAll("\\s+", " ").trim();

        switch (headerName) {
            case "subject":
                return normalizeSubject(value);
            case "content-type":
                int semicolon = value.indexOf(';');
                return semicolon > 0 ? value.substring(0, semicolon).trim() : value;
            case "date":
                return normalizeDate(value);
            case "to":
            case "message-id":
                if (value.matches("^<[^<>,]+>$")) {
                    return value.substring(1, value.length() - 1);
                }
                break;
            default:
        }

        // 对包含邮件地址的字段去除引号
        if (ADDRESS_HEADERS.contains(headerName)) {
            value = value.replace("\"", "");
        }

        return value;
    }

    /**
     * 标准化主题字段
     */
    private static String normalizeSubject(String subject) {
        String result = subject;

        while (true) {
            var matcher = SUBJECT_TAG_PATTERN.matcher(result);
            if (!matcher.matches()) {
                break;
            }
            result = matcher.group(3);
        }

        return result;
    }

    /**
     * 标准化日期字段
     */
    private static String normalizeDate(String dateStr) {
        try {
            Date date = javax.mail.internet.MailDateFormat.getInstance().parse(dateStr);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
            return sdf.format(date);
        } catch (Exception e) {
            return dateStr;
        }
    }

    /**
     * 计算邮件体哈希
     * 对于大内容采用高性能采样策略，保证性能
     */
    private static String calculateBodyHash(Message message, boolean normalized) throws Exception {
        String content = getMessageContent(message);
        if (content == null) {
            return StrUtil.EMPTY;
        }

        // 内容大小阈值：超过1万字符采用采样策略
        final int SAMPLING_THRESHOLD = 10000;

        if (content.length() > SAMPLING_THRESHOLD) {
            log.debug("邮件内容较大({} 字符)，采用采样策略计算哈希", content.length());
            return HashUtil.sha224Hash(sampleLargeContentFast(content, normalized));
        } else {
            if (normalized) {
                content = content.replaceAll("\\s", "");
            }
            return HashUtil.sha224Hash(content);
        }
    }

    /**
     * 高性能采样处理大内容
     * 采用头部+中间+尾部采样策略，按字符数计算
     *
     * @param content    原始内容
     * @param normalized 是否需要标准化（去除空白字符）
     * @return 采样后的内容
     * @author 杨海生
     * @since 2025-8-26
     */
    private static String sampleLargeContentFast(String content, boolean normalized) {
        final int HEAD_SIZE = 4000; // 头部4000字符
        final int MIDDLE_SIZE = 3000; // 中间采样3000字符
        final int TAIL_SIZE = 3000; // 尾部3000字符

        int contentLength = content.length();
        StringBuilder result = new StringBuilder(12000); // 预分配容量

        // 添加长度信息
        result.append("LEN:").append(contentLength).append("|");

        // 头部采样
        int headEnd = Math.min(HEAD_SIZE, contentLength);
        String headPart = content.substring(0, headEnd);
        if (normalized) {
            headPart = headPart.replaceAll("\\s", "");
        }
        result.append(headPart).append("|H|");

        // 中间采样
        if (contentLength > HEAD_SIZE + TAIL_SIZE + MIDDLE_SIZE) {
            int middleStart = (contentLength - MIDDLE_SIZE) / 2;
            int middleEnd = middleStart + MIDDLE_SIZE;
            String middlePart = content.substring(middleStart, middleEnd);
            if (normalized) {
                middlePart = middlePart.replaceAll("\\s", "");
            }
            result.append(middlePart).append("|M|");
        }

        // 尾部采样
        if (contentLength > HEAD_SIZE) {
            int tailStart = Math.max(HEAD_SIZE, contentLength - TAIL_SIZE);
            String tailPart = content.substring(tailStart);
            if (normalized) {
                tailPart = tailPart.replaceAll("\\s", "");
            }
            result.append(tailPart).append("|T|");
        }

        return result.toString();
    }


    /**
     * 获取邮件内容（增强编码容错处理）
     */
    private static String getMessageContent(Message message) throws Exception {
        try {
            Object content = message.getContent();
            if (content instanceof String c) {
                return c;
            } else if (content instanceof Multipart m) {
                return getMultipartContent(m);
            }
            return StrUtil.EMPTY;
        } catch (java.io.UnsupportedEncodingException e) {
            // 处理编码异常，尝试使用原始输入流读取
            log.warn("邮件编码异常，: {}", e.getMessage());
            return StrUtil.EMPTY;
        }
    }

    /**
     * 获取多部分邮件内容（增强编码容错处理）
     */
    private static String getMultipartContent(Multipart multipart) throws Exception {
        StringBuilder content = new StringBuilder();
        int count = multipart.getCount();

        for (int i = 0; i < count; i++) {
            BodyPart bodyPart = multipart.getBodyPart(i);

            if (bodyPart.isMimeType("multipart/*")) {
                if (bodyPart.getContent() instanceof Multipart m) {
                    content.append(getMultipartContent(m));
                }
                continue;
            }

            String contentType = bodyPart.getContentType().toLowerCase();
            if (contentType.startsWith("text/")) {
                try {
                    Object partContent = bodyPart.getContent();
                    if (partContent instanceof String) {
                        content.append(partContent);
                    }
                } catch (java.io.UnsupportedEncodingException encodingEx) {
                    // 处理编码异常
                    log.warn("文本部分编码异常: {}, 尝试降级处理", encodingEx.getMessage());
                } catch (Exception e) {
                    log.warn("无法解码文本部分", e);
                }
            }
        }

        return content.toString();
    }


    /**
     * 使用指定字符集解码，从contentType中提取charset
     */
    private static String tryDecodeWithMultipleCharsets(byte[] buffer, int length, String contentType) {
        // 从contentType中提取charset
        String charset = null;
        if (contentType != null && contentType.toLowerCase().contains("charset=")) {
            int charsetIndex = contentType.toLowerCase().indexOf("charset=");
            if (charsetIndex != -1) {
                String charsetPart = contentType.substring(charsetIndex + 8); // "charset="长度为8
                // 处理分号分隔的情况
                int semicolonIndex = charsetPart.indexOf(';');
                if (semicolonIndex != -1) {
                    charsetPart = charsetPart.substring(0, semicolonIndex);
                }
                // 去除引号和空白字符，清理\r\n
                charset = charsetPart.trim().replaceAll("[\"'\r\n]", "");
            }
        }

        // 如果提取到了charset，优先使用
        if (charset != null && !charset.isEmpty()) {
            try {
                return new String(buffer, 0, length, charset);
            } catch (Exception e) {
                log.debug("使用指定字符集 {} 解码失败，降级使用UTF-8", charset, e);
            }
        }

        // 降级使用UTF-8
        return new String(buffer, 0, length, StandardCharsets.UTF_8);
    }

    /**
     * 计算附件元数据
     */
    private static String calculateAttachmentMetadata(Message message) throws Exception {
        List<AttachmentInfo> attachments = extractAttachmentInfo(message);

        if (attachments.isEmpty()) {
            return "";
        }

        // 按文件名排序，确保哈希的一致性
        attachments.sort(Comparator.comparing(AttachmentInfo::getFileName));

        StringBuilder metadata = new StringBuilder();
        metadata.append("Count:").append(attachments.size()).append(";");

        for (AttachmentInfo attachment : attachments) {
            metadata.append("File:").append(attachment.getFileName()).append(",").append("Size:").append(attachment.getSize()).append(",").append("Type:").append(attachment.getContentType())
                    .append(";");
        }

        return metadata.toString();
    }

    /**
     * 提取附件信息
     */
    private static List<AttachmentInfo> extractAttachmentInfo(Message message) throws Exception {
        List<AttachmentInfo> attachments = new ArrayList<>();

        Object content = message.getContent();
        if (content instanceof Multipart multipart) {
            extractAttachmentInfoFromMultipart(multipart, attachments);
        }

        return attachments;
    }

    /**
     * 从多部分邮件中提取附件信息
     */
    private static void extractAttachmentInfoFromMultipart(Multipart multipart, List<AttachmentInfo> attachments) throws Exception {
        int count = multipart.getCount();

        for (int i = 0; i < count; i++) {
            BodyPart bodyPart = multipart.getBodyPart(i);

            if (bodyPart.isMimeType("multipart/*")) {
                if (bodyPart.getContent() instanceof Multipart m) {
                    extractAttachmentInfoFromMultipart(m, attachments);
                }
                continue;
            }

            if (isAttachment(bodyPart)) {
                AttachmentInfo attachmentInfo = createAttachmentInfo(bodyPart);
                if (attachmentInfo != null) {
                    attachments.add(attachmentInfo);
                }
            }
        }
    }

    /**
     * 判断是否为附件（增强版，参考MailAttachmentParseUtil逻辑）
     */
    private static boolean isAttachment(BodyPart bodyPart) throws MessagingException {
        String disposition = getEnhancedDisposition(bodyPart);
        String contentType = bodyPart.getContentType();
        if (contentType != null) {
            contentType = contentType.toLowerCase();
        } else {
            contentType = "";
        }

        // 明确标记为附件的
        if (disposition.toLowerCase().contains("attachment")) {
            return true;
        }

        // 包含文件名的情况
        boolean containsFileName = disposition.toLowerCase().contains("filename");
        boolean containsInline = disposition.toLowerCase().contains("inline");

        if (containsFileName) {
            // 内联且包含文件名的情况，需要进一步判断是否为真正的附件
            if (containsInline) {
                return isRealAttachment(bodyPart);
            }
            return true;
        }

        // 非文本类型且有文件名的
        if (!contentType.startsWith("text/") && bodyPart.getFileName() != null) {
            return true;
        }

        // 扩展的附件类型判断
        return isAttachmentByContentType(contentType);
    }

    /**
     * 根据内容类型判断是否为附件
     */
    private static boolean isAttachmentByContentType(String contentType) {
        if (contentType == null || contentType.trim().isEmpty()) {
            return false;
        }

        contentType = contentType.toLowerCase();

        return contentType.startsWith("application/") || contentType.startsWith("image/") || contentType.startsWith("audio/") || contentType.startsWith("video/") || contentType.startsWith("font/") ||
                contentType.startsWith("model/") || contentType.startsWith("message/rfc822") || contentType.startsWith("chemical/") || contentType.equals("application/octet-stream") ||
                contentType.startsWith("x-world/") || contentType.startsWith("x-conference/");
    }

    /**
     * 获取增强的disposition信息
     */
    private static String getEnhancedDisposition(BodyPart bodyPart) throws MessagingException {
        String disposition = bodyPart.getDisposition();

        if (disposition != null && !disposition.trim().isEmpty()) {
            return disposition;
        }

        String contentTypeStr = bodyPart.getContentType();
        if (contentTypeStr == null || contentTypeStr.trim().isEmpty()) {
            return "";
        }

        try {
            String[] parts = contentTypeStr.split(";");
            String mainType = parts[0].trim().toLowerCase();

            boolean hasNameParam = false;
            for (int i = 1; i < parts.length; i++) {
                String param = parts[i].trim().toLowerCase();
                if (param.startsWith("name=")) {
                    hasNameParam = true;
                    break;
                }
            }

            if (isLikelyAttachmentType(mainType, hasNameParam)) {
                return "attachment";
            }

        } catch (Exception e) {
            // 解析失败，使用原始逻辑
        }

        return "";
    }

    /**
     * 判断是否为可能的附件类型
     */
    private static boolean isLikelyAttachmentType(String contentType, boolean hasNameParam) {
        if (hasNameParam) {
            return true;
        }

        return contentType.startsWith("application/") || contentType.startsWith("image/") || contentType.startsWith("audio/") || contentType.startsWith("video/") || contentType.startsWith("font/") ||
                contentType.startsWith("model/") || contentType.equals("application/octet-stream");
    }

    /**
     * 判断内联内容是否为真正的附件
     */
    private static boolean isRealAttachment(BodyPart bodyPart) throws MessagingException {
        String contentID = getContentID(bodyPart);

        String[] xAttachmentIds = bodyPart.getHeader("X-Attachment-Id");
        if (xAttachmentIds == null) {
            return contentID == null || contentID.trim().isEmpty();
        }

        String xAttachmentId = xAttachmentIds[0];
        if (xAttachmentId == null || xAttachmentId.trim().isEmpty()) {
            return false;
        }

        if (contentID != null && !contentID.trim().isEmpty()) {
            String xAttachmentIdWithBrackets = "<" + xAttachmentId + ">";
            return !xAttachmentId.equals(contentID) && !xAttachmentIdWithBrackets.equals(contentID);
        }

        return true;
    }

    /**
     * 获取Content-ID
     */
    private static String getContentID(BodyPart bodyPart) throws MessagingException {
        String[] contentIds = bodyPart.getHeader("Content-ID");
        if (contentIds != null && contentIds.length > 0) {
            return contentIds[0];
        }
        return "";
    }

    /**
     * 创建附件信息对象
     */
    private static AttachmentInfo createAttachmentInfo(BodyPart bodyPart) throws Exception {
        String fileName = extractFileName(bodyPart);
        String contentType = extractContentType(bodyPart);
        int size = calculateAttachmentSize(bodyPart);

        return new AttachmentInfo(fileName, contentType, size);
    }

    /**
     * 提取文件名
     */
    private static String extractFileName(BodyPart bodyPart) throws MessagingException {
        String fileName = bodyPart.getFileName();

        if (fileName == null) {
            String contentTypeStr = bodyPart.getContentType();
            if (contentTypeStr != null) {
                String[] parts = contentTypeStr.split(";");
                for (int i = 1; i < parts.length; i++) {
                    String param = parts[i].trim();
                    if (param.toLowerCase().startsWith("name=")) {
                        fileName = param.substring(5).trim();
                        if (fileName.startsWith("\"") && fileName.endsWith("\"")) {
                            fileName = fileName.substring(1, fileName.length() - 1);
                        }
                        break;
                    }
                }
            }
        }

        if (fileName == null) {
            fileName = generateDefaultFileName(bodyPart);
        }

        return fileName;
    }

    /**
     * 生成默认文件名
     */
    private static String generateDefaultFileName(BodyPart bodyPart) throws MessagingException {
        String contentType = bodyPart.getContentType();
        if (contentType != null) {
            contentType = contentType.toLowerCase();

            if (contentType.startsWith("image/jpeg")) {
                return "unnamed_image.jpg";
            }
            if (contentType.startsWith("image/png")) {
                return "unnamed_image.png";
            }
            if (contentType.startsWith("application/pdf")) {
                return "unnamed_document.pdf";
            }
            if (contentType.contains("officedocument.wordprocessingml")) {
                return "unnamed_document.docx";
            }
            if (contentType.contains("officedocument.spreadsheetml")) {
                return "unnamed_spreadsheet.xlsx";
            }
            if (contentType.startsWith("application/zip")) {
                return "unnamed_archive.zip";
            }
            if (contentType.startsWith("text/plain")) {
                return "unnamed_text.txt";
            }
            if (contentType.startsWith("audio/")) {
                return "unnamed_audio.mp3";
            }
            if (contentType.startsWith("video/")) {
                return "unnamed_video.mp4";
            }
            if (contentType.startsWith("message/rfc822")) {
                return "unnamed_email.eml";
            }
        }

        return "unnamed_attachment";
    }

    /**
     * 提取内容类型
     */
    private static String extractContentType(BodyPart bodyPart) throws MessagingException {
        String contentType = bodyPart.getContentType();
        if (contentType != null) {
            int semicolon = contentType.indexOf(';');
            if (semicolon > 0) {
                contentType = contentType.substring(0, semicolon).trim();
            }
        } else {
            contentType = "application/octet-stream";
        }
        return contentType;
    }

    /**
     * 计算附件大小
     */
    private static int calculateAttachmentSize(BodyPart bodyPart) throws Exception {
        int size = bodyPart.getSize();
        if (size == -1) {
            try (InputStream is = bodyPart.getInputStream()) {
                size = 0;
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = is.read(buffer)) != -1) {
                    size += bytesRead;
                }
            } catch (Exception e) {
                size = 0;
            }
        }
        return size;
    }

    /**
     * 测试方法：连接QQ邮箱服务器并测试哈希生成
     *
     * @param args 命令行参数
     *             - 无参数或任意参数: 运行邮件哈希生成测试
     *             - "messageId": 运行空MessageId检测测试
     *             - "streaming": 运行流式哈希计算测试
     */
    public static void main(String[] args) {
        log.info("MailUniqueIdGenerator 测试工具");
        log.info("========================================");
        args = new String[]{"1"};
        if (args.length > 0 && "messageId".equals(args[0])) {
            log.info("运行模式: 空MessageId检测测试");
            testEmptyMessageId();
        } else if (args.length > 0 && "streaming".equals(args[0])) {
            log.info("运行模式: 流式哈希计算测试");
            testStreamingHashGeneration();
        } else {
            log.info("运行模式: 邮件哈希生成测试");
            log.info("提示: 使用参数 'messageId' 可运行空MessageId检测测试");
            log.info("提示: 使用参数 'streaming' 可运行流式哈希计算测试");
            testMailHashGeneration();
        }
    }


    /**
     * 测试空MessageId的邮件
     */
    public static void testEmptyMessageId() {
        MailConnectUtil.MailConnection connection = null;

        try {
            log.info("开始测试空MessageId...");
            connection = MailConnectUtil.createMailConnection("INBOX");

            IMAPFolder folder = (IMAPFolder) connection.getFolder();

            // 获取所有邮件进行MessageId检测
            int messageCount = folder.getMessageCount();
            if (messageCount == 0) {
                log.warn("收件箱中没有邮件");
                return;
            }

            // 分批处理邮件，避免内存问题
            int batchSize = 50;
            int emptyMessageIdCount = 0;
            int totalProcessed = 0;

            log.info("开始检测空MessageId，总邮件数: {}", messageCount);

            for (int start = 1; start <= messageCount; start += batchSize) {
                int end = Math.min(start + batchSize - 1, messageCount);
                Message[] messages = folder.getMessages(start, end);


                log.info("处理邮件 {} - {}", start, end);

                for (int i = 0; i < messages.length; i++) {
                    Message message = messages[i];
                    MimeMessage mimeMessage = (MimeMessage) message;
                    totalProcessed++;

                    try {
                        String messageId = mimeMessage.getMessageID();

                        if (messageId == null || messageId.trim().isEmpty()) {
                            emptyMessageIdCount++;
                            log.warn("发现空MessageId邮件 #{}: 主题={}, 发件人={}, 发送时间={}", start + i, message.getSubject(), getFromAddress(message), message.getSentDate());
                        }

                    } catch (Exception e) {
                        log.error("处理邮件 {} 时出错", start + i, e);
                    }
                }
            }

            // 统计结果
            log.info("========================================");
            log.info("MessageId检测完成");
            log.info("========================================");
            log.info("总邮件数: {}", totalProcessed);
            log.info("空MessageId邮件数: {}", emptyMessageIdCount);
            log.info("空MessageId比例: {}%", String.format("%.2f", emptyMessageIdCount * 100.0 / totalProcessed));

            if (emptyMessageIdCount == 0) {
                log.info("✅ 所有邮件都有有效的MessageId");
            } else {
                log.warn("⚠️ 发现 {} 封邮件缺少MessageId，将使用内容哈希策略", emptyMessageIdCount);
            }

        } catch (MessagingException e) {
            log.error("邮箱连接或操作失败", e);
        } catch (Exception e) {
            log.error("测试过程中发生错误", e);
        } finally {
            // 关闭连接
            if (connection != null) {
                connection.close();
                log.info("已关闭邮箱连接");
            }
        }
    }

    /**
     * 测试邮件哈希生成功能
     */
    public static void testMailHashGeneration() {
        MailConnectUtil.MailConnection connection = null;

        try {
            log.info("开始测试邮件哈希生成功能...");
            connection = MailConnectUtil.createMailConnection("INBOX");

            IMAPFolder folder = connection.getFolder();

            // 获取最近的几封邮件进行测试
            int messageCount = folder.getMessageCount();
            int testCount = Math.min(3, messageCount); // 测试最多3封邮件

            if (testCount == 0) {
                log.warn("收件箱中没有邮件");
                return;
            }

//            Message[] messages = folder.getMessages(messageCount - testCount + 1, messageCount);
            Message[] messages = folder.getMessagesByUID(new long[]{4333, 4494});
            log.info("开始测试哈希生成，共测试 {} 封邮件", messages.length);

            for (int i = 0; i < messages.length; i++) {
                Message message = messages[i];

                try {
                    log.info("=== 测试邮件 {} ===", i + 1);
                    log.info("主题: {}", message.getSubject());
                    log.info("发件人: {}", getFromAddress(message));
                    log.info("发送时间: {}", message.getSentDate());

//                    // 测试新的统一接口
//                    String uniqueId = generateUniqueId(message);
//                    log.info("统一唯一ID: {}", uniqueId);

                    // 显示附件信息
                    try {
                        List<AttachmentInfo> attachments = extractAttachmentInfo(message);
                        if (!attachments.isEmpty()) {
                            log.info("附件信息 ({} 个):", attachments.size());
                            for (AttachmentInfo attachment : attachments) {
                                log.info("  - {}", attachment.toString());
                            }
                        } else {
                            log.info("无附件");
                        }
                    } catch (Exception e) {
                        log.error("获取附件信息失败", e);
                    }

                } catch (Exception e) {
                    log.error("处理邮件 {} 时出错", i + 1, e);
                }
            }

            log.info("测试完成！");

        } catch (MessagingException e) {
            log.error("邮箱连接或操作失败", e);
        } catch (Exception e) {
            log.error("测试过程中发生错误", e);
        } finally {
            // 关闭连接
            if (connection != null) {
                connection.close();
                log.info("已关闭邮箱连接");
            }
        }
    }

    /**
     * 安全获取邮件主题
     */
    private static String getMessageSubjectSafely(Message message) {
        try {
            return message.getSubject();
        } catch (Exception e) {
            return "未知主题";
        }
    }

    /**
     * 安全获取邮件文件夹名称
     */
    private static String getMessageFolderSafely(Message message) {
        try {
            return message.getFolder() != null ? message.getFolder().getName() : "未知文件夹";
        } catch (Exception e) {
            return "未知文件夹";
        }
    }

    /**
     * 获取发件人地址
     */
    private static String getFromAddress(Message message) throws MessagingException {
        Address[] fromAddresses = message.getFrom();
        if (fromAddresses != null && fromAddresses.length > 0) {
            if (fromAddresses[0] instanceof InternetAddress internetAddress) {
                return internetAddress.getAddress();
            }
            return fromAddresses[0].toString();
        }
        return "未知发件人";
    }

    /**
     * 测试流式哈希计算方法的正确性
     * 通过对比流式方式和普通方式的哈希结果来验证实现
     */
    public static void testStreamingHashGeneration() {
        log.info("开始测试流式哈希计算方法...");

        MailConnectUtil.MailConnection connection = null;

        try {
            // 使用统一的邮箱连接方法
            connection = MailConnectUtil.createMailConnection("INBOX");
            Folder folder = connection.getFolder();

            log.info("成功打开收件箱，邮件总数: {}", folder.getMessageCount());

            // 获取最近的几封邮件进行测试
            int messageCount = folder.getMessageCount();
            int testCount = Math.min(3, messageCount); // 测试最多3封邮件

            if (testCount == 0) {
                log.warn("收件箱中没有邮件");
                return;
            }

            Message[] testMessages = folder.getMessages(messageCount, messageCount);

            log.info("创建了 {} 封测试邮件", testMessages.length);

            for (int i = 0; i < testMessages.length; i++) {
                Message message = testMessages[i];

                log.info("=== 测试邮件 {} ===", i + 1);
                log.info("主题: {}", message.getSubject());
                log.info("发件人: {}", getFromAddress(message));

                // 测试流式哈希计算
                long startTime = System.nanoTime();
                String streamingHash = generateMessageObjectHashStreaming(message);
                long streamingTime = System.nanoTime() - startTime;

                // 测试普通方式哈希计算（作为对比）
                startTime = System.nanoTime();
                String normalHash = generateNormalMessageHash(message);
                long normalTime = System.nanoTime() - startTime;

                log.info("流式哈希结果: {}", streamingHash);
                log.info("普通哈希结果: {}", normalHash);
                log.info("流式计算耗时: {}ms", String.format("%.2f", streamingTime / 1_000_000.0));
                log.info("普通计算耗时: {}ms", String.format("%.2f", normalTime / 1_000_000.0));

                // 验证结果一致性
                if (streamingHash.equals(normalHash)) {
                    log.info("✓ 哈希结果一致，流式计算正确！");
                } else {
                    log.error("✗ 哈希结果不一致，流式计算可能有问题！");
                    log.error("流式: {}", streamingHash);
                    log.error("普通: {}", normalHash);
                }

                // 性能对比
                double speedRatio = (double) normalTime / streamingTime;
                if (speedRatio > 1.0) {
                    log.info("流式计算比普通方式快 {} 倍", String.format("%.2f", speedRatio));
                } else {
                    log.info("普通方式比流式计算快 {} 倍", String.format("%.2f", 1.0 / speedRatio));
                }

                log.info("");
            }

            log.info("流式哈希计算测试完成！");

        } catch (Exception e) {
            log.error("测试过程中发生错误", e);
        } finally {
            // 关闭连接
            if (connection != null) {
                connection.close();
                log.info("已关闭邮箱连接");
            }
        }
    }

    /**
     * 普通方式计算邮件哈希（用于对比验证）
     * 通过将整个邮件内容读取到内存中再计算哈希
     */
    private static String generateNormalMessageHash(Message message) {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-224");
        } catch (NoSuchAlgorithmException e) {
            log.error("SHA-224 算法不支持，使用 UUID 降级", e);
            return UUID.randomUUID().toString().replace("-", "");
        }

        try {
            // 将邮件内容写入字节数组
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            message.writeTo(baos);
            byte[] messageBytes = baos.toByteArray();

            // 计算哈希
            byte[] hashBytes = digest.digest(messageBytes);
            return bytesToHex(hashBytes);

        } catch (Exception e) {
            log.error("普通哈希计算失败，使用 UUID 降级", e);
            return UUID.randomUUID().toString().replace("-", "");
        }
    }


    /**
     * 附件信息类
     */
    @Getter
    private static class AttachmentInfo {
        private final String fileName;
        private final String contentType;
        private final int size;

        AttachmentInfo(String fileName, String contentType, int size) {
            this.fileName = fileName;
            this.contentType = contentType;
            this.size = size;
        }

        @Override
        public String toString() {
            return "AttachmentInfo{" + "fileName='" + fileName + '\'' + ", contentType='" + contentType + '\'' + ", size=" + size + '}';
        }
    }
}
