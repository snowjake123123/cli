package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-模板预览参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrTemplatePreviewReqVo", description = "工作报告中心-模板预览参数")
public class CoWrTemplatePreviewReqVo implements Serializable {

    @ApiModelProperty("模板ID（已保存模板预览时传，优先按模板最新字段渲染）")
    private Long templateId;

    @ApiModelProperty("报告类型 1日报 2周报 3月报 4季度复盘 5年度述职")
    private Integer reportType;

    @ApiModelProperty("字段定义明细")
    private List<CoWrTemplateFieldVo> fieldList;
}
