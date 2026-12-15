package com.huake.erp.mail.parse;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 邮件解析响应模型 - 包含mail-parser库的所有字段
 */
@Data
public class EmailResponse {

    // 基本邮件信息
    @JsonProperty("subject")
    private String subject = ""; // 邮件主题

    @JsonProperty("from_")
    private List<String> from = new ArrayList<>(); // 发件人

    @JsonProperty("to")
    private List<String> to = new ArrayList<>(); // 收件人

    @JsonProperty("cc")
    private List<String> cc = new ArrayList<>(); // 抄送

    @JsonProperty("bcc")
    private List<String> bcc = new ArrayList<>(); // 密送

    @JsonProperty("date")
    private LocalDateTime date; // 邮件日期

    @JsonProperty("message_id")
    private String messageId; // 邮件ID

    // 邮件内容
    @JsonProperty("body")
    private String body; // 邮件正文

    @JsonProperty("text_plain")
    private List<String> textPlain = new ArrayList<>(); // 纯文本内容

    @JsonProperty("text_html")
    private List<String> textHtml = new ArrayList<>(); // HTML内容

    @JsonProperty("text_not_managed")
    private List<String> textNotManaged = new ArrayList<>(); // 未管理的文本内容

    // 邮件头和元数据
    @JsonProperty("headers")
    private Map<String, Object> headers = new HashMap<>(); // 邮件头信息

    @JsonProperty("delivered_to")
    private List<String> deliveredTo = new ArrayList<>(); // 投递地址列表

    @JsonProperty("received")
    private List<Map<String, Object>> received = new ArrayList<>(); // 接收路径信息

    @JsonProperty("timezone")
    private String timezone; // 时区信息

    // 域名和服务器信息
    @JsonProperty("to_domains")
    private List<String> toDomains = new ArrayList<>(); // 收件人域名列表

    // 附件和缺陷信息
    @JsonProperty("attachments")
    private List<Attachment> attachments = new ArrayList<>(); // 附件列表

    @JsonProperty("defects")
    private List<String> defects = new ArrayList<>(); // RFC不合规缺陷

    @JsonProperty("defects_categories")
    private List<String> defectsCategories = new ArrayList<>(); // 缺陷分类

    // 原始邮件对象信息
    @JsonProperty("mail_partial")
    private Map<String, Object> mailPartial; // 邮件主要部分

    @JsonProperty("message_as_string")
    private String messageAsString; // 邮件字符串表示


}