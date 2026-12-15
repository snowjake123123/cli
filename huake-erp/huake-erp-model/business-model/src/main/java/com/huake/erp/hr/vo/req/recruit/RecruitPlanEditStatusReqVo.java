package com.huake.erp.hr.vo.req.recruit;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-30
 */
@Getter
@Setter
@ToString
@ApiModel("修改状态参数")
public class RecruitPlanEditStatusReqVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 6442965381000083514L;

    @NotNull(message = "{NotNull.RecruitPlanEditStatusReqVo.id}")
    @ApiModelProperty("计划id")
    private Long id;

    @ApiModelProperty("审核流程id")
    private Long instanceId;

    @NotNull(message = "{NotNull.RecruitPlanEditStatusReqVo.oldStatus}")
    @ApiModelProperty("旧计划状态")
    private Integer oldStatus;

    @NotNull(message = "{NotNull.RecruitPlanEditStatusReqVo.newStatus}")
    @ApiModelProperty("新计划状态")
    private Integer newStatus;

}
