package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 工作报告中心-动态漏斗选项（Mapper 聚合结果）
 *
 * @author 苗朝府
 * @since 2026-11-05
 */
@Setter
@Getter
@ApiModel(value = "CoWrFunnelItemVo", description = "工作报告中心-动态漏斗选项")
public class CoWrFunnelItemVo implements Serializable {

    @ApiModelProperty("选项值：人员ID/部门ID")
    private Long value;

    @ApiModelProperty("选项名称：人员姓名/部门名称")
    private String name;
}
