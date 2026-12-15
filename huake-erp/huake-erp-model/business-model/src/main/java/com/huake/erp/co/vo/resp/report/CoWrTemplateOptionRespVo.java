package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 工作报告中心-报告可选模板项
 *
 * @author 苗朝府
 * @since 2026-11-25
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrTemplateOptionRespVo", description = "报告可选模板项")
public class CoWrTemplateOptionRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("模板ID")
    private Long templateId;

    @ApiModelProperty("模板名称")
    private String templateName;

    @ApiModelProperty("当前版本")
    private Integer currentVersion;
}
