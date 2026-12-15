package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 评估决策
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeEvaluationDecisionVo", description = "评估决策信息")
public class HrGradeEvaluationDecisionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("评估决策：1-建议晋升，2-维持原级，3-建议降级")
    @NotNull(message = "{NotNull.HrGradeEvaluationDecisionVo.decision}")
    private Integer decision;

    @ApiModelProperty("评估意见")
    @Size(max = 200, message = "{Size.HrGradeEvaluationDecisionVo.comment}")
    private String comment;
}
