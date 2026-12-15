package com.huake.erp.mail.util;

import cn.hutool.core.text.CharSequenceUtil;
import com.sun.mail.util.MimeUtil;
import lombok.extern.slf4j.Slf4j;

import javax.mail.BodyPart;
import javax.mail.MessagingException;
import javax.mail.internet.ContentType;
import javax.mail.internet.MimePart;

/**
 * 邮箱附件解析工具类
 *
 * @author xiaokang
 * @since 2024-03-22
 */
@Slf4j
public final class MailParsingAttachmentUtil {

    private MailParsingAttachmentUtil() {
    }


    public static String findFileNameByDisposition(BodyPart mpart) {
        String filename = "";
        try {
            String disposition = mpart.getHeader("Content-Disposition")[0];
            if (CharSequenceUtil.isNotEmpty(disposition) && disposition.toLowerCase().contains("filename=")) {
                filename = disposition.substring(disposition.toLowerCase().indexOf("filename=") + 9);
                filename = filename.replace("\"", "").trim();
            }

            if (CharSequenceUtil.isNotEmpty(filename)) {
                return filename;
            }

            String contentType = mpart.getHeader("Content-Type")[0];
            contentType = MimeUtil.cleanContentType((MimePart) mpart, contentType);
            ContentType ct = new ContentType(contentType);
            filename = ct.getParameter("name");
        } catch (MessagingException e) {
            log.error("findFileNameByDisposition {}", e.getMessage(), e);
        }
        return filename;
    }


}
