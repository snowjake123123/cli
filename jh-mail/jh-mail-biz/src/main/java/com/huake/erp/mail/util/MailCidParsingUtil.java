package com.huake.erp.mail.util;

import cn.hutool.core.lang.Tuple;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.util.FileNameFormatUtil;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.sun.mail.util.FolderClosedIOException;
import lombok.extern.slf4j.Slf4j;

import javax.mail.BodyPart;
import javax.mail.FolderClosedException;
import javax.mail.MessagingException;
import javax.mail.Multipart;
import javax.mail.Part;
import javax.mail.internet.MimeUtility;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 解析邮箱服务器返回的邮件
 *
 * @author xiaokang
 * @since 2023-02-02
 */
@Slf4j
public final class MailCidParsingUtil {


    private static final String CONTENT_ID = "Content-ID";


    public static void parseCidAttachment(Part part, AtomicInteger intSeqNo, Long mailId, List<Tuple> tuples, Map<String, String> innerImg) {
//        if (!(part instanceof Multipart)) {
//            return;
//        }
        try {
            if (part.isMimeType("multipart/*")) {
                Multipart multipart = (Multipart) part.getContent();
                int counts = multipart.getCount();

                String disposition;
                String strContentID;
                String strFileName;
                for (int i = 0; i < counts; ++i) {
                    BodyPart bodyPart = multipart.getBodyPart(i);
                    String contentType = bodyPart.getContentType() == null ? "" : bodyPart.getContentType();
                    String[] bodyPartHeader = bodyPart.getHeader(CONTENT_ID);
                    if (bodyPartHeader != null && bodyPartHeader.length > 0) {
                        for (int j = 0; j < bodyPartHeader.length; ++j) {
                            try {
                                disposition = bodyPart.getDisposition() == null ? "" : bodyPart.getDisposition();
                                if (disposition.indexOf("attachment") == -1 || contentType.toLowerCase().indexOf("image/") != -1) {
                                    strContentID = bodyPartHeader[j];
                                    if (strContentID != null && !strContentID.trim().equals("") && strContentID.indexOf("*") == -1
                                            && strContentID.indexOf("?") == -1 && strContentID.indexOf("+") == -1) {
                                        strFileName = bodyPart.getFileName();
                                        if (strFileName == null) {
                                            if (contentType.indexOf("image/jpeg") != -1 || contentType.indexOf("image/jpg") != -1) {
                                                strFileName = "unknown_name(" + intSeqNo.get() + ").jpg";
                                                intSeqNo.getAndIncrement();
                                            } else if (contentType.indexOf("image/gif") != -1) {
                                                strFileName = "unknown_name(" + intSeqNo.get() + ").gif";
                                                intSeqNo.getAndIncrement();
                                            } else {
                                                if (contentType.indexOf("image/png") == -1) {
                                                    continue;
                                                }
                                                strFileName = "unknown_name(" + intSeqNo.get() + ").png";
                                                intSeqNo.getAndIncrement();
                                            }
                                        }

                                        if (strFileName.indexOf("\\") != -1) {
                                            strFileName = strFileName.substring(strFileName.lastIndexOf("\\") + 1);
                                        }

                                        if (strFileName.toLowerCase().indexOf("gb") != -1) {
                                            strFileName = MimeUtility.decodeText(strFileName);
                                        } else if (strFileName.startsWith("=?") && strFileName.endsWith("?=")) {
                                            strFileName = MimeUtility.decodeText(strFileName);
                                        }

                                        saveImgFile(strContentID, strFileName, bodyPart.getInputStream(), mailId, contentType, tuples, innerImg);
                                    }
                                }
                            } catch (Exception e) {
                                strContentID = bodyPartHeader[j];
                                if (strContentID != null && !strContentID.trim().equals("")) {
                                    if (strContentID.indexOf("*") != -1 || strContentID.indexOf("?") != -1 || strContentID.indexOf("+") != -1) {
                                        continue;
                                    }

                                    if (contentType.indexOf("image/jpeg") != -1 || contentType.indexOf("image/jpg") != -1) {
                                        strFileName = "unknown_name(" + intSeqNo.get() + ").jpg";
                                        intSeqNo.getAndIncrement();
                                    } else if (contentType.indexOf("image/gif") != -1) {
                                        strFileName = "unknown_name(" + intSeqNo.get() + ").gif";
                                        intSeqNo.getAndIncrement();
                                    } else {
                                        if (contentType.indexOf("image/png") == -1) {
                                            continue;
                                        }
                                        strFileName = "unknown_name(" + intSeqNo.get() + ").png";
                                        intSeqNo.getAndIncrement();
                                    }

                                    if (strFileName.indexOf("\\") != -1) {
                                        strFileName = strFileName.substring(strFileName.lastIndexOf("\\") + 1);
                                    }

                                    if (strFileName.toLowerCase().indexOf("gb") != -1) {
                                        strFileName = MimeUtility.decodeText(strFileName);
                                    } else if (strFileName.startsWith("=?") && strFileName.endsWith("?=")) {
                                        strFileName = MimeUtility.decodeText(strFileName);
                                    }
                                    saveImgFile(strContentID, strFileName, bodyPart.getInputStream(), mailId, contentType, tuples, innerImg);
                                }
                                log.error(e.getMessage(), e);
                            }
                        }
                    } else {
                        parseCidAttachment(multipart.getBodyPart(i), intSeqNo, mailId, tuples, innerImg);
                    }
                }
            }
        } catch (MessagingException | IOException e) {
            if (e instanceof FolderClosedException || e instanceof FolderClosedIOException ioCloseException) {
                log.debug("parseCidAttachment folder closed ");
            } else {
                log.error(e.getMessage(), e);
            }
        }
    }


    private static void saveImgFile(String strContentID, String strFileName, InputStream in, Long mailId, String contentType, List<Tuple> tuples, Map<String, String> innerImg) throws IOException {
        // 检查内容是否为内嵌图片
        String contentID = MailParsingUtil.decodeText(strContentID);
        String regex = ".*<(.*)>";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(contentID);
        if (matcher.find()) {
            contentID = matcher.group(1);
        }
//        contentID = FileNameFormatUtil.formatFileName(contentID);
        try {
            String fileName;
            if (Objects.equals(contentID, strFileName)) {
                fileName = MailParsingUtil.decodeText(contentID);
            } else {
                if (contentID.contains(strFileName)) {
                    fileName = MailParsingUtil.decodeText(contentID);
                } else {
                    fileName = MailParsingUtil.decodeText(contentID + "_" + strFileName);
                }
            }
            if (CharSequenceUtil.isBlank(fileName)) {
                fileName = contentID + ".jpg";
            }
            fileName = FileNameFormatUtil.formatFileName(fileName);
            Integer objType = FileObjTypeEnum.MAIL_CONTENT_ATTACHMENT.getObjType();
            MailParsingUtil.storeAttachment(in, contentType, mailId, objType, fileName, tuples);
            if (CharSequenceUtil.isNotBlank(contentID)) {
                innerImg.put(contentID, fileName);
            }
        } finally {
            if (in != null) {
                in.close();
            }
        }
    }


    private MailCidParsingUtil() {
    }
}
