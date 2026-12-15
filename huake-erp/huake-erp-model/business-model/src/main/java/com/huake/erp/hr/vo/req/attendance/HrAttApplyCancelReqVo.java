package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 考勤申请取消参数。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("考勤申请取消参数")
public class HrAttApplyCancelReqVo {

    @NotNull(message = "{NotNull.HrAttApplyCancelReqVo.id}")
    @ApiModelProperty("申请ID")
    private Long id;

    @ApiModelProperty("取消审批模型ID，必传；必须是当前组织已配置的取消审批流程，否则报错")
    private Long cancelInstanceId;

    @NotBlank(message = "{NotBlank.HrAttApplyCancelReqVo.cancelReason}")
    @Size(max = 500, message = "{Size.HrAttApplyCancelReqVo.cancelReason}")
    @ApiModelProperty("整单取消原因")
    private String cancelReason;
}
