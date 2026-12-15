package com.huake.erp.co.vo.resp;


import com.fasterxml.jackson.annotation.JsonProperty;
import com.huake.erp.co.entity.CoPublicDocument;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 公共文档表(CoPublicDocument)实体类
 *
 * @author kimi
 * @since 2023-11-21
 */
@Setter
@Getter
@ToString
public class CoPublicDocumentPageVo extends CoPublicDocument {

    @Serial
    private static final long serialVersionUID = 296193539798269936L;

    /**
     * 文件大小
     */
    @ApiModelProperty("文件名称")
    @JsonProperty("fileRealName")
    private String fileName;

    /**
     * 文件大小
     */
    @ApiModelProperty("文件大小")
    private String fileSize;

    @ApiModelProperty("文件id")
    private Long fileId;

    /**
     * 业务外部名称
     */
    @ApiModelProperty("业务外部名称")
    private String objFileName;


    /**
     * 文件路径
     */
    @ApiModelProperty("文件路径")
    private String filePath;

    /**
     * 文件扩展名
     */
    @ApiModelProperty("文件扩展名")
    private String fileExt;

    private String categoryCnName;

    @ApiModelProperty("授权用户")
    private String authUserName;

    @ApiModelProperty("授权部门")
    private String authDeptName;

}

