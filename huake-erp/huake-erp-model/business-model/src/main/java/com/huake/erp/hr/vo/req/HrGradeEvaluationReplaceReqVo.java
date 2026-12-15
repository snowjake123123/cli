package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 替换评估委员会成员请求
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeEvaluationReplaceReqVo", description = "替换评估委员会成员请求")
public class HrGradeEvaluationReplaceReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("评估ID")
    private Long evaluationId;

    @ApiModelProperty("委员会成员列表")
    private List<HrGradeEvaluationMemberReqVo> members;
}
