package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-模板ID参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrTemplateIdReqVo", description = "工作报告中心-模板ID参数")
public class CoWrTemplateIdReqVo implements Serializable {

    @ApiModelProperty("模板ID集合")
    private List<Long> templateIds;

    @ApiModelProperty("模板ID")
    private Long templateId;
}
