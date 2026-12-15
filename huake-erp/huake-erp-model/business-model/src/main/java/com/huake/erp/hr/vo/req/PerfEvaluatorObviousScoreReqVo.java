package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 保存/修改增减分项
 *
 * @author heyangyang
 * @since 2024-08-22
 */
@Getter
@Setter
@ApiModel(value = "PerfEvaluatorObviousScoreReqVo", description = "保存/ 修改增减分项")
public class PerfEvaluatorObviousScoreReqVo {

    @ApiModelProperty(value = "绩效评估细则id")
    private Long obviousScoreId;

    @ApiModelProperty(value = "增減分 0 增分 1 减分")
    @NotNull(message = "{NotNull.PerfEvaluatorObviousScoreReqVo.scoreType}")
    @Range(min = 0, max = 1, message = "{Range.PerfEvaluatorObviousScoreReqVo.scoreType}")
    private Integer scoreType;

    @ApiModelProperty(value = "理由")
    @NotBlank(message = "{NotBlank.PerfEvaluatorObviousScoreReqVo.argument}")
    private String argument;

    @ApiModelProperty(value = "分值")
    @NotNull(message = "{NotNull.PerfEvaluatorObviousScoreReqVo.score}")
    private BigDecimal score;

}
