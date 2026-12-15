package com.huake.erp.mail.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 邮件收发件文件夹类型
 *
 * @author xiaokang
 * @since 2023-02-14
 */
@Getter
@AllArgsConstructor
public enum MailSmtpSslEnum {

    SSL("SSL/TLS"),
    STARTTLS("STARTTLS");

    private final String value;


}
