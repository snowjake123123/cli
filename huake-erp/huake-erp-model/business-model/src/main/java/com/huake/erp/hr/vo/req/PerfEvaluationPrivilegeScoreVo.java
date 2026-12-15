package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 特权用户增减分项
 *
 * @author heyangyang
 * @since 2025-03-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "PerfEvaluationPrivilegeScoreVo", description = "特权用户增减分项")
public class PerfEvaluationPrivilegeScoreVo implements Serializable {

    @ApiModelProperty(value = "绩效评估id")
    @NotNull(message = "{NotNull.PerfEvaluationPrivilegeScoreVo.evaluationId}")
    private Long evaluationId;

    @ApiModelProperty(value = "增减分项")
    private List<PerfEvaluatorPrivilegedScoreReqVo> perfEvaluatorPrivilegedScoreList;

}
