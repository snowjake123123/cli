package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 绩效评估保存及提交参数
 *
 * @author heyangyang
 * @since 2024-08-22
 */

@Getter
@Setter
@ApiModel(value = "PerfEvaluationAddVo", description = "绩效评估保存及提交参数")
public class PerfEvaluationAddVo {

    @ApiModelProperty(value = "绩效评估id")
    @NotNull(message = "{NotNull.PerfEvaluationAddVo.evaluationId}")
    private Long evaluationId;

    @ApiModelProperty("考核详情")
    private List<PerfEvaluatorObviousRuleReqVo> evaluatorObviousRuleList;

    @ApiModelProperty("增减分项")
    private List<PerfEvaluatorObviousScoreReqVo> evaluatorObviousScoreList;

    @ApiModelProperty(value = "点评内容")
    @Size(max = 1028, message = "{Size.PerfEvaluationAddVo.commentContent}")
    private String commentContent;

}
