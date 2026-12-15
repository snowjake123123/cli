package com.huake.erp.hr.vo.req;

import com.huake.erp.hr.vo.resp.HrGradeEvaluationDecisionVo;
import com.huake.erp.hr.vo.resp.HrGradeEvaluationScoreVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 职级评估保存请求
 *
 * @author lwk
 * @since 2026-07-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeEvaluationSaveVo", description = "职级评估保存请求")
public class HrGradeEvaluationSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("评估ID")
    private Long evaluationId;

    @ApiModelProperty("委员会成员列表")
    private List<HrGradeEvaluationMemberReqVo> members;

    @ApiModelProperty("评分明细（当前用户的评分）")
    private List<HrGradeEvaluationScoreVo> scores;

    @ApiModelProperty("决策（当前用户的决策）")
    private HrGradeEvaluationDecisionVo decision;
}
