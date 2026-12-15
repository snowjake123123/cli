package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-规则命中人员查询参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRuleMembersReqVo", description = "工作报告中心-规则命中人员查询参数")
public class CoWrRuleMembersReqVo implements Serializable {

    @ApiModelProperty("规则ID")
    private Long ruleId;

    @ApiModelProperty("适用范围明细（可为空，为空时按已保存规则取值）")
    private List<CoWrRuleScopeVo> scopeList;
}
