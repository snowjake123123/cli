package com.huake.erp.mail.parse;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Objects;

/**
 * 邮件附件模型
 */
@Data
public class Attachment {
    
    @JsonProperty("filename")
    private String filename;
    
    @JsonProperty("content_type")
    private String contentType;
    
    @JsonProperty("payload")
    private String payload; // Base64编码的附件内容，可选字段，支持延迟加载
    
    @JsonProperty("size")
    private int size;
    
    @JsonProperty("attachment_id")
    private String attachmentId; // 附件ID，用于后续获取附件内容
    
    // 默认构造函数
    public Attachment() {}
    
    // 全参构造函数
    public Attachment(String filename, String contentType, String payload, int size, String attachmentId) {
        this.filename = filename;
        this.contentType = contentType;
        this.payload = payload;
        this.size = size;
        this.attachmentId = attachmentId;
    }
    
}