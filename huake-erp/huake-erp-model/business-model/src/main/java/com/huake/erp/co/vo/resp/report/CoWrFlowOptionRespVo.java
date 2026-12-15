package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-已部署审批流程下拉项
 *
 * @author 苗朝府
 * @since 2026-11-04
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrFlowOptionRespVo", description = "工作报告中心-已部署审批流程下拉项")
public class CoWrFlowOptionRespVo implements Serializable {

    @ApiModelProperty("流程模型ID")
    private Long id;

    @ApiModelProperty("流程名称")
    private String name;
}
