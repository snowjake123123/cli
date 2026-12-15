package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 职级评估委员会成员请求
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeEvaluationMemberReqVo", description = "职级评估委员会成员请求")
public class HrGradeEvaluationMemberReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("成员用户ID")
    private Long userId;

    @ApiModelProperty("类型：1-评估负责人，2-评估委员")
    private Integer type;
}
