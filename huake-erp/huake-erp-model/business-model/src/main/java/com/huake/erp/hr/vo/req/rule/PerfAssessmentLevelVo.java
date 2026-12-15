package com.huake.erp.hr.vo.req.rule;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 绩效设置-考核等级
 *
 * @author heyangyang
 * @since 2024-08-05
 */
@Setter
@Getter
@ToString
public class PerfAssessmentLevelVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4483380919786840263L;

    @ApiModelProperty(value = "得分区间小")
    @NotNull(message = "{NotNull.PerfAssessmentLevelVo.scoreRangeSmall}")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal scoreRangeSmall;

    @ApiModelProperty(value = "得分区间大")
    @NotNull(message = "{NotNull.PerfAssessmentLevelVo.scoreRangeBig}")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal scoreRangeBig;

    @ApiModelProperty(value = "考核等级名称")
    @NotNull(message = "{NotNull.PerfAssessmentLevelVo.assessmentLevelName}")
    private String assessmentLevelName;

    @ApiModelProperty(value = "考核系数")
    @NotNull(message = "{NotNull.PerfAssessmentLevelVo.assessmentCoefficient}")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal assessmentCoefficient;

}
