package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-导出文件响应
 *
 * @author 苗朝府
 * @since 2026-11-05
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrExportFileRespVo", description = "工作报告中心-导出文件响应")
public class CoWrExportFileRespVo implements Serializable {

    @ApiModelProperty("文件类型 1普通文件 2预览链接")
    private Integer fileType;

    @ApiModelProperty("文件下载/预览链接")
    private String fileUrl;

    @ApiModelProperty("文件名称")
    private String fileName;
}
