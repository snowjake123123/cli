package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 文件下载vo
 *
 * @author xiaokang
 * @since 2025-11-28
 */
@Getter
@Setter
public class FileDownLoadVo {

    @ApiModelProperty("文件id")
    private Long fileId;

    @ApiModelProperty("源文件名称")
    private String fileRealName;

    @ApiModelProperty("文件来源 OSS：oss上传 MINIO:minio上传")
    private String fileSourceType;

    @ApiModelProperty("文件md5")
    private String md5Code;

    @ApiModelProperty("文件大小")
    private String fileSize;

    @ApiModelProperty("文件字节数")
    private Long fileBytes;

    @ApiModelProperty("文件格式类型")
    private String fileExt;

    @ApiModelProperty("文件访问路径")
    private String filePath;


}
