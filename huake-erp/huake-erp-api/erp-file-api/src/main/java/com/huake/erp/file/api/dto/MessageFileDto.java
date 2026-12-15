package com.huake.erp.file.api.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 消息文件数据传输对象
 *
 * @author xiaokang
 * @since 2025-10-21
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageFileDto {

    @ApiModelProperty
    private Long messageId;

    @ApiModelProperty(value = "文件MD5码（用于文件去重）", example = "KPlBoFr/R/Fut7hSgp7gGX3f1+PBAKrJ2EhtcldOi1A=")
    private String md5Code;

    @ApiModelProperty(value = "媒体文件 MIME 类型", example = "image/jpeg")
    private String mimeType;

    @ApiModelProperty(value = "文件名（原始文件名）", example = "image.jpg")
    private String fileName;

    @ApiModelProperty(value = "文件大小（字节）", example = "102400")
    private Long fileBytes;

    @ApiModelProperty(value = "文件大小（字节）", example = "102400")
    private String fileSize;

    @ApiModelProperty(value = "久火文件路径（存储在文件系统中的路径）", example = "/uploads/whatsapp/8617788065657@c.us_1698452367890.jpg")
    private String jhFilePath;

    @ApiModelProperty(value = "久火系统存储类型", example = "OSS、MINIO")
    private String jhFileType;
}
