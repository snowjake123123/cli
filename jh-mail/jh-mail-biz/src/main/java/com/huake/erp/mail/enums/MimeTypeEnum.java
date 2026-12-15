package com.huake.erp.mail.enums;

import lombok.AllArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.util.Locale;

@AllArgsConstructor
public enum MimeTypeEnum {
    TEXT("txt", "text/plain"),
    HTML("html", "text/html"),
    HTM("htm", "text/html"),
    CSS("css", "text/css"),
    JS("js", "application/javascript"),
    PNG("png", "image/png"),
    JPG("jpg", "image/jpeg"),
    JPEG("jpeg", "image/jpeg"),
    GIF("gif", "image/gif"),
    DOC("doc", "application/msword"),
    DOCX("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    XLS("xls", "application/vnd.ms-excel"),
    PPT("ppt", "application/vnd.ms-powerpoint"),
    PPTX("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
    ZIP("zip", "application/zip"),
    RAR("rar", "application/x-rar-compressed");


    private final String key;
    private final String value;


    public static String loadMimeTypeByExt(String ext) {
        if (StringUtils.isEmpty(ext)) {
            return "";
        }
        MimeTypeEnum[] array = MimeTypeEnum.values();
        for (MimeTypeEnum mimeType : array) {
            if (StringUtils.equals(mimeType.key, ext.toLowerCase(Locale.ROOT))) {
                return mimeType.value;
            }
        }
        return "";
    }


}
