package com.huake.erp.hr.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 评分明细
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeEvaluationScoreVo", description = "评分明细信息")
public class HrGradeEvaluationScoreVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("维度ID")
    private Long dimensionId;

    @ApiModelProperty("维度名称")
    private String dimensionName;

    @ApiModelProperty("权重")
    private Integer weight;

    @ApiModelProperty("评分")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal score;

    @ApiModelProperty("加权得分")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal weightedScore;
}
