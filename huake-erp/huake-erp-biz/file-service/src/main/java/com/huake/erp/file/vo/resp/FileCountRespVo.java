package com.huake.erp.file.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 文件管理个数返回数据
 *
 * @author zhangfan
 * @since 2024-05-22
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FileCountRespVo", description = "文件管理个数返回数据")
public class FileCountRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6909145050787236834L;

    /**
     * 所有文件个数
     */
    @ApiModelProperty("所有文件个数")
    private Integer allFileCount;

    /**
     * 文件个数
     */
    @ApiModelProperty("文件个数")
    private Integer fileCount;

    /**
     * 附件个数
     */
    @ApiModelProperty("附件个数")
    private Integer attachmentCount;

    /**
     * 垃圾文件个数
     */
    @ApiModelProperty("垃圾文件个数")
    private Integer garbageFileCount;

    /**
     * 已删除文件个数
     */
    @ApiModelProperty("已删除文件个数")
    private Integer deleteFileCount;

}
