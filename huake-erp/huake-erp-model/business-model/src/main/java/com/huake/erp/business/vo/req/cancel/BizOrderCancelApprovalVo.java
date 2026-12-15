package com.huake.erp.business.vo.req.cancel;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 订单作废审批入参
 *
 * @author xiaokang
 * @since 2024-11-11
 */
@Getter
@Setter
public class BizOrderCancelApprovalVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6368263909711974390L;

    @ApiModelProperty("待办ID")
    @NotNull(message = "{NotNull.BizOrderCancelApprovalVo.taskId}")
    private Long taskId;

    @ApiModelProperty("处理结果： 0-未处理 1-同意 2-拒绝")
    @NotNull(message = "{NotNull.BizOrderCancelApprovalVo.approvalResult}")
    private Integer approvalResult;

    @ApiModelProperty("处理意见")
    private String approvalReason;

}
