package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 工作报告中心-关联项附件响应
 *
 * @author 苗朝府
 * @since 2026-11-05
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecordAttachmentRespVo", description = "工作报告中心-关联项附件响应")
public class CoWrRecordAttachmentRespVo implements Serializable {

    @ApiModelProperty("文件ID")
    private Long fileId;

    @ApiModelProperty("文件名称")
    private String fileRealName;

    @ApiModelProperty("文件大小")
    private String fileSize;

    @ApiModelProperty("文件后缀")
    private String fileExt;

    @ApiModelProperty("文件访问路径")
    private String filePath;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("创建时间")
    private Date createTime;
}
