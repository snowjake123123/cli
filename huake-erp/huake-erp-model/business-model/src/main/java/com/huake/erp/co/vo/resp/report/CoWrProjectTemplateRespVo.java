package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-项目方案可选模板
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrProjectTemplateRespVo", description = "工作报告中心-项目方案可选模板")
public class CoWrProjectTemplateRespVo implements Serializable {

    @ApiModelProperty("模板ID")
    private Long templateId;

    @ApiModelProperty("模板名称")
    private String templateName;

    @ApiModelProperty("当前发布版本")
    private Integer currentVersion;
}
