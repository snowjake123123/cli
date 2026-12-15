package com.huake.erp.file.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 批量上传到 OSS 的请求 DTO
 *
 * @author 杨海生
 * @since 2026-01-21
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(description = "批量上传OSS请求项")
public class OssUploadItem implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("OSS存储路径")
    private String ossPath;

    @ApiModelProperty("文件内容(Base64编码)")
    private String contentBase64;

    @ApiModelProperty("内容类型")
    private String contentType;

    @ApiModelProperty("关联业务ID")
    private Long objId;

    @ApiModelProperty("关联业务类型")
    private Integer objType;
}
