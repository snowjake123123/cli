package com.huake.erp.co.vo.resp.report;

import com.huake.erp.co.vo.req.report.CoWrRuleScopeVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-模板详情返回数据
 *
 * @author 苗朝府
 * @since 2026-10-21
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrTemplateDetailRespVo", description = "工作报告中心-模板详情返回数据")
public class CoWrTemplateDetailRespVo implements Serializable {

    @ApiModelProperty("模板ID")
    private Long templateId;

    @ApiModelProperty("模板名称")
    private String templateName;

    @ApiModelProperty("报告类型 1日报 2周报 3月报 4季度复盘 5年度述职")
    private Integer reportType;

    @ApiModelProperty("状态 0停用 1启用")
    private Integer status;

    @ApiModelProperty("当前发布版本号")
    private Integer currentVersion;

    @ApiModelProperty("适用范围明细")
    private List<CoWrRuleScopeVo> scopeList;

    @ApiModelProperty("字段定义明细")
    private List<CoWrTemplateFieldRespVo> fieldList;
}
