package com.huake.erp.mail.util;


import cn.hutool.core.io.FileUtil;
import com.huake.erp.common.tools.util.FileNameFormatUtil;

import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * 邮箱EML工具类
 *
 * @author xiaokang
 * @since 2025-09-11
 */
public class MailEmlUtil {


    public static File saveEmailAsEml(Message message) throws MessagingException, IOException {
        MimeMessage msg = new MimeMessage((MimeMessage) message);
        String subject = MailParsingUtil.getSubject(msg);
        // todo 本地文件路径
        String localFilePath = "/usr/local/";
        if (!FileUtil.exist(localFilePath)) {
            FileUtil.mkdir(localFilePath);
        }
        String outputFilePath = localFilePath + FileNameFormatUtil.formatFileName(subject) + ".eml";
        // 获取邮件的原始 MIME 消息
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        message.writeTo(outputStream);

        // 将字节写入到文件中
        try (FileOutputStream fos = new FileOutputStream(outputFilePath)) {
            fos.write(outputStream.toByteArray());
        }
        // 创建文件
        return new File(outputFilePath);
    }

}
