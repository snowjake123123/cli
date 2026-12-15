package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-模板预览返回数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrTemplatePreviewRespVo", description = "工作报告中心-模板预览返回数据")
public class CoWrTemplatePreviewRespVo implements Serializable {

    @ApiModelProperty("报告类型")
    private Integer reportType;

    @ApiModelProperty("报告类型名称")
    private String reportTypeName;

    @ApiModelProperty("字段列表")
    private List<CoWrTemplateFieldRespVo> fieldList;
}
