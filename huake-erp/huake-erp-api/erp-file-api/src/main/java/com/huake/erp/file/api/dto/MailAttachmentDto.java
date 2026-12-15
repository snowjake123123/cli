package com.huake.erp.file.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 邮件附件数据传输对象
 *
 * @author 杨海生
 * @since 2025-8-7
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MailAttachmentDto {

    /**
     * 文件内容（Base64编码）
     */
    private String fileContent;

    /**
     * 邮件ID
     */
    private Long mailId;

    /**
     * 对象类型
     */
    private Integer objType;

    /**
     * 文件名称
     */
    private String fileName;

    /**
     * 文件MD5码
     */
    private String md5Code;

    /**
     * 内容类型
     */
    private String contentType;
}
