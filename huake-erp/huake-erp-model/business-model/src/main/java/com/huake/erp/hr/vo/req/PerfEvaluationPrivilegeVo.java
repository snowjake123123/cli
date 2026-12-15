package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 特权用户修改总分
 *
 * @author xiaokang
 * @since 2024-10-23
 */

@Getter
@Setter
@ApiModel(value = "PerfEvaluationPrivilegeVo", description = "特权用户修改总分")
public class PerfEvaluationPrivilegeVo {

    @ApiModelProperty(value = "绩效评估id")
    @NotNull(message = "{NotNull.PerfEvaluationPrivilegeVo.evaluationId}")
    private Long evaluationId;

    @ApiModelProperty(value = "考核成绩")
    @NotNull(message = "{NotNull.PerfEvaluationPrivilegeVo.examineScore}")
    private BigDecimal examineScore;

    @ApiModelProperty(value = "评分说明")
    private String remark;

}
