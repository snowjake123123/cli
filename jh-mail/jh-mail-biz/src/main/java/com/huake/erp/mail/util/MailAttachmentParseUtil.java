package com.huake.erp.mail.util;

import cn.hutool.core.lang.Tuple;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.util.FileNameFormatUtil;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;

import javax.mail.BodyPart;
import javax.mail.MessagingException;
import javax.mail.Part;
import javax.mail.internet.ContentType;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMultipart;
import javax.mail.internet.ParseException;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author xiaokang
 * @since 2024-05-08
 */
@Slf4j
public class MailAttachmentParseUtil {

    private static final String CONTENT_ID = "Content-ID";
    private static final String CONTENT_DISPOSITION = "Content-Disposition";

    public static void saveAttachment(Part part, String subject, AtomicInteger attachmentCount, Long mailId, List<Tuple> tuples) {
//        if (!(part instanceof Multipart)) {
//            return;
//        }
        Integer objType = FileObjTypeEnum.MAIL_ATTACHMENT.getObjType();
        try {
            if (part.isMimeType("multipart/*")) {
                MimeMultipart mp = (MimeMultipart) part.getContent();
                if (mp == null) {
                    return;
                }

                for (int i = 0; i < mp.getCount(); ++i) {
                    BodyPart bodyPart = mp.getBodyPart(i);
                    if (bodyPart != null) {
                        String contentID = getContentID(bodyPart);
                        String disposition = getDisposition(bodyPart);
                        String contentType = bodyPart.getContentType();
                        // 是否包含附件标识
                        boolean containsAttachment = disposition.toLowerCase().contains("attachment");
                        // 是否包含内嵌图片
                        boolean containsInline = disposition.toLowerCase().contains("inline");
                        // 是否包含附件名称
                        boolean containsFileName = disposition.toLowerCase().contains("filename");
                        if (CharSequenceUtil.isNotBlank(disposition) && (containsAttachment || containsFileName)) {
                            boolean isAttachment = isAttachment(containsInline, containsFileName, bodyPart, contentID);

                            if (isAttachment) {
                                String fileName;
                                try {
                                    fileName = bodyPart.getFileName();
                                } catch (Exception var12) {
                                    fileName = MailParsingAttachmentUtil.findFileNameByDisposition(bodyPart);
                                }

                                if (fileName == null) {
                                    fileName = subject + "-" + attachmentCount.get() + ".eml";
                                    attachmentCount.getAndIncrement();
                                }

                                fileName = MailParsingUtil.decodeText(fileName);
                                if (!fileName.contains(".")) {
                                    contentType = bodyPart.getContentType();
                                    if (contentType.contains("text/html")) {
                                        fileName = fileName + ".html";
                                    }

                                    if (contentType.contains("message/rfc822")) {
                                        fileName = fileName + ".eml";
                                    }
                                }
                                try (InputStream is = bodyPart.getInputStream()) {
                                    MailParsingUtil.storeAttachment(is, contentType, mailId, objType, fileName, tuples);
                                } catch (IOException e) {
                                    log.debug("Error storing attachment: {}", e.getMessage(), e);
                                }
                            }
                        }
                        if (bodyPart.isMimeType("multipart/*") || bodyPart.isMimeType("message/rfc822")) {
                            saveAttachment(bodyPart, subject, attachmentCount, mailId, tuples);
                        }
                    }
                }
            } else if (part.isMimeType("message/rfc822")) {
                MimeBodyPart mbp = new MimeBodyPart(part.getInputStream());
                String contentType = mbp.getContentType();
                if (CharSequenceUtil.isNotBlank(subject)) {
                    String strFileName = FileNameFormatUtil.formatFileName(MailParsingUtil.decodeText(subject));
                    MailParsingUtil.storeAttachment(mbp.getInputStream(), contentType, mailId, objType, strFileName, tuples);
                }
            }
        } catch (Exception e) {
            log.error("Error processing MIME part: {}", e.getMessage(), e);
        }

    }

    private static boolean isAttachment(boolean containsInline, boolean containsFileName, BodyPart bodyPart, String contentID) throws MessagingException {
        boolean isAttament = true;
        // 判断内嵌图片等是否要解析为附件
        if (containsInline && containsFileName) {
            String[] xAttachmentIds = bodyPart.getHeader("X-Attachment-Id");
            if (xAttachmentIds == null) {
                if (CharSequenceUtil.isNotBlank(contentID)) {
                    isAttament = false;
                }
            } else {
                String xAttachmentId = xAttachmentIds[0];
                if (CharSequenceUtil.isEmpty(xAttachmentId)) {
                    isAttament = false;
                } else {
                    if (CharSequenceUtil.isNotBlank(contentID)) {
                        String xAttachmentId1 = "<" + xAttachmentId + ">";
                        isAttament = !xAttachmentId.equals(contentID) && !xAttachmentId1.equals(contentID);
                    }
                }
            }
        }
        return isAttament;
    }


    @NotNull
    private static String getDisposition(BodyPart bodyPart) throws MessagingException {
        String disposition = "";
        String[] dispositionHeader = bodyPart.getHeader(CONTENT_DISPOSITION);
        if (dispositionHeader != null && dispositionHeader.length > 0) {
            disposition = dispositionHeader[0];
        }

        // 若已有disposition，直接返回
        if (CharSequenceUtil.isNotBlank(disposition)) {
            return disposition;
        }

        // 处理无disposition的情况
        String contentTypeStr = bodyPart.getContentType();
        if (CharSequenceUtil.isBlank(contentTypeStr)) {
            return "";
        }

        try {
            ContentType contentType = new ContentType(contentTypeStr);
            // 判断主类型是否为application，且包含name参数（文件名）
            if ("application".equalsIgnoreCase(contentType.getPrimaryType())
                    && CharSequenceUtil.isNotBlank(contentType.getParameter("name"))) {
                return "attachment";
            }
        } catch (ParseException e) {
            log.warn("Failed to parse Content-Type: {}", contentTypeStr, e);
        }

        // 保留原有的PDF特殊处理（作为兜底）
        if (contentTypeStr.toLowerCase().startsWith("application/pdf")) {
            return "attachment";
        }
        return "";
    }

    private static String getContentID(BodyPart bodyPart) throws MessagingException {
        String contentID = "";
        String[] bodyPartHeader = bodyPart.getHeader(CONTENT_ID);
        if (bodyPartHeader != null && bodyPartHeader.length > 0) {
            contentID = bodyPartHeader[0];
        }
        return contentID;
    }


}
