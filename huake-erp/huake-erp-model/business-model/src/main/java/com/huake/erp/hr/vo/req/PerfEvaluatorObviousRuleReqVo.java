package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 考核细则
 *
 * @author heyangyang
 * @since 2024-08-22
 */
@Getter
@Setter
@ApiModel(value = "PerfEvaluatorObviousRuleReqVo", description = "考核细则")
public class PerfEvaluatorObviousRuleReqVo {

    @ApiModelProperty(value = "绩效评估细则id")
    @NotNull(message = "{NotNull.PerfEvaluatorObviousRuleReqVo.obviousRuleId}")
    private Long obviousRuleId;

    @ApiModelProperty(value = "方案内容信息表Id")
    @NotNull(message = "{NotNull.PerfEvaluatorObviousRuleReqVo.schemeContentId}")
    private Long schemeContentId;

    @ApiModelProperty(value = "完成情况")
    private String completeDescription;

    @ApiModelProperty(value = "评分")
    @NotNull(message = "{NotNull.PerfEvaluatorObviousRuleReqVo.mark}")
    private BigDecimal mark;

    @ApiModelProperty(value = "评分得分", hidden = true)
    private BigDecimal score;

}
