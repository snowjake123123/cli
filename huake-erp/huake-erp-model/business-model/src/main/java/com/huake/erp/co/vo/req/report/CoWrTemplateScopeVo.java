package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-模板适用范围明细参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrTemplateScopeVo", description = "工作报告中心-模板适用范围明细参数")
public class CoWrTemplateScopeVo implements Serializable {

    @ApiModelProperty("范围类型 1部门 2岗位 3角色 4人员")
    private Integer scopeType;

    @ApiModelProperty("范围对象ID")
    private Long targetId;

    @ApiModelProperty("范围对象名称")
    private String targetName;
}
