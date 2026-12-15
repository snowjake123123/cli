package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 评委打分请求
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeEvaluationScoreSaveVo", description = "评委打分请求")
public class HrGradeEvaluationScoreSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("评估ID")
    private Long evaluationId;

    @ApiModelProperty("维度ID")
    private Long dimensionId;

    @ApiModelProperty("维度名称")
    private String dimensionName;

    @ApiModelProperty("权重（百分比）")
    private Integer weight;

    @ApiModelProperty("评分")
    private BigDecimal score;

    @ApiModelProperty("评估决策：1-建议晋升，2-维持原级，3-建议降级")
    private Integer decision;

    @ApiModelProperty("评估意见")
    private String comment;
}
