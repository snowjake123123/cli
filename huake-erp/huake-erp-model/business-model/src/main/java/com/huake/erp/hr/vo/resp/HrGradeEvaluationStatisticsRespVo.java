package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 职级评估统计响应
 *
 * @author lwk
 * @since 2026-07-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeEvaluationStatisticsRespVo", description = "职级评估统计响应")
public class HrGradeEvaluationStatisticsRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("全部数量")
    private Long totalAll;

    @ApiModelProperty("待我处理数量（我是负责人且状态为未评估/评估中/审批中）")
    private Long pendingMe;

    @ApiModelProperty("我参与的数量（我是负责人或委员）")
    private Long myParticipated;

    @ApiModelProperty("未评估数量")
    private Long notEvaluated;

    @ApiModelProperty("评估中数量")
    private Long evaluating;

    @ApiModelProperty("审批中数量")
    private Long pendingApproval;

    @ApiModelProperty("已通过数量")
    private Long passed;

    @ApiModelProperty("未通过数量")
    private Long failed;

    @ApiModelProperty("已关闭数量")
    private Long closed;
}
