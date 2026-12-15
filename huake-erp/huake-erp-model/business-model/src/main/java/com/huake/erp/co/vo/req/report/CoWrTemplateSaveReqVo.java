package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-模板保存参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrTemplateSaveReqVo", description = "工作报告中心-模板保存参数")
public class CoWrTemplateSaveReqVo implements Serializable {

    @ApiModelProperty("模板ID（编辑时必填）")
    private Long templateId;

    @ApiModelProperty("模板名称（≤50；同报告类型内不重名）")
    private String templateName;

    @ApiModelProperty("报告类型 1日报 2周报 3月报 4季度复盘 5年度述职")
    private Integer reportType;

    @ApiModelProperty("适用范围明细")
    private List<CoWrTemplateScopeVo> scopeList;

    @ApiModelProperty("字段定义明细")
    private List<CoWrTemplateFieldVo> fieldList;
}
