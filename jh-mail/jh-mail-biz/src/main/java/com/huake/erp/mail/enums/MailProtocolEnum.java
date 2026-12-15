package com.huake.erp.mail.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 邮箱协议
 *
 * @author xiaokang
 * @since 2023-02-02
 */
@Getter
@AllArgsConstructor
public enum MailProtocolEnum {

    /**
     * 常见的邮箱协议
     *
     * QQ邮箱 POP3：pop.qq.com SMTP：smtp.qq.com IMAP：imap.qq.com 端口：143
     * Foxmail POP3：pop.foxmail.com SMTP：smtp.foxmail.com
     * 移动139邮箱 POP3：pop.139.com SMTP：smtp.139.com
     * 天翼189邮箱 POP3：pop.189.cn SMTP：smtp.189.cn
     * 163邮箱 POP3：pop.163.com SMTP：smtp.163.com
     * 163Vip邮箱 POP3：pop.vip.163.com SMTP：smtp.vip.163.com
     * 126邮箱 POP3：pop3.126.com SMTP：smtp.126.com
     * Gmail POP3：pop.gmail.com SMTP：smtp.gmail.com IMAP：imap.gmail.com 端口：995 465 993
     * Yahoo邮箱 POP3：pop.mail.yahoo.com SMTP：smtp.mail.yahoo.com
     * Hotmail POP3：pop3.live.com SMTP：smtp.live.com 端口：995
     * Sogou邮箱 POP3：pop3.mail.sogou.com SMTP：smtp.mail.sogou.com
     */

    /**
     * POP3/SMTP协议
     * 接收邮件服务器：pop.exmail.qq.com ，使用SSL，端口号995
     * 发送邮件服务器：smtp.exmail.qq.com ，使用SSL，端口号465
     * 海外用户可使用以下服务器
     * 接收邮件服务器：hwpop.exmail.qq.com ，使用SSL，端口号995
     * 发送邮件服务器：hwsmtp.exmail.qq.com ，使用SSL，端口号465
     * IMAP协议
     * 接收邮件服务器：imap.exmail.qq.com  ，使用SSL，端口号993
     * 发送邮件服务器：smtp.exmail.qq.com ，使用SSL，端口号465
     * 海外用户可使用以下服务器
     * 接收邮件服务器：hwimap.exmail.qq.com ，使用SSL，端口号993
     * 发送邮件服务器：hwsmtp.exmail.qq.com ，使用SSL，端口号465
     */


    /*
     * 全称为 Post Office Protocol，
     * 是TCP/IP协议族中的一员（默认端口是110），
     * 它定义了邮件客户端软件和POP3邮件服务器的通信规则，
     * 主要用于支持使用客户端远程管理在服务器上的电子邮件
     */
    POP3("POP3", "邮局协议版本3", 110),


    /**
     * 全称为 Internet Message Access Protocol,Internet消息访问协议，
     * 是一个应用层协议（端口是143），它是对POP3协议的一种扩展，
     * 也是定义了邮件客户端软件和IMAP邮件服务器的通信规则，
     * 主要用来从本地邮件客户端（Outlook Express、Foxmail、Mozilla Thunderbird等）访问远程服务器上的邮件
     */
    IMAP4("IMAP4", "禁用", 143),

    /*
     *全称为 Simple Mail Transfer Protocol，简单邮件传输协议，属于 TCP/IP 协议簇（默认端口25）。
     * 它定义了邮件客户端软件和SMTP邮件服务器之间，以及两台SMTP邮件服务器之间的通信规则。
     * SMTP是一个“推”的协议，它不允许根据需要从远程服务器上“拉”来消息
     */
    SMTP("SMTP", "全称Simple Mail Transfer Protocol，简单邮件传输协议", 25),


    MIME("MIME", "全称Simple Mail Transfer Protocol，简单邮件传输协议", 25);

    private final String value;

    private final String description;

    private final int port;


    private static final List<String> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailProtocolEnum.values()).map(MailProtocolEnum::getValue).toList();

    /**
     * 检查枚举合法性
     *
     * @return true or false
     */
    public static Boolean checkValue(String value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }


}
