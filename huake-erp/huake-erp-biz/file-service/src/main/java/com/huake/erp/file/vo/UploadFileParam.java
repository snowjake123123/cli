package com.huake.erp.file.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.constraints.NotBlank;

/**
 * 上传文件需要用的基本参数(包含分片数据)
 *
 * @author xiaokang
 * @since 2023-03-03
 */
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
@ApiModel(value = "上传文件需要用的基本参数")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UploadFileParam {

    @ApiModelProperty(value = "任务ID", required = true)
    private String id;

    @ApiModelProperty(value = "总分片数量", example = "0", required = true)
    private int chunks;

    @ApiModelProperty(value = "当前为第几块分片(第一个块是 0，注意不是从 1 开始的)", example = "0", required = true)
    private int chunk;

    @ApiModelProperty(value = "每个分片大小", example = "0", required = true)
    private long chunkSize;

    @ApiModelProperty(value = "文件总大小", example = "0", required = true)
    private long fileTotalSize;

    @ApiModelProperty(value = "当前文件名称", required = true)
    @NotBlank(message = "{NotBlank.UploadFileParam.name}")
    private String name;

    @ApiModelProperty(value = "文件上传路径")
    private String path;

    @ApiModelProperty(value = "当前文件的分片对象", required = true)
    private MultipartFile file;

    @ApiModelProperty(value = "当前文件的MD5,不是分片的", required = true)
    @NotBlank(message = "{NotBlank.UploadFileParam.md5}")
    private String md5;

    @ApiModelProperty("使用对象类型 枚举维护")
    private Integer objType;

    @ApiModelProperty("使用对象id")
    private Long objId;

}
