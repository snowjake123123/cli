package com.huake.erp.business.vo.req.cancel;

import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 订单发起作废入参VO
 *
 * @author xiaokang
 * @since 2024-11-11
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class BizOrderCancelReqVo extends BizOrderCancelCheckReqVo {

    @Serial
    private static final long serialVersionUID = 6368263909711974390L;

    @ApiModelProperty("业务类型0-作废 1-关闭 2-撤回作废 3-撤回关闭")
    @NotNull(message = "{NotNull.BizOrderCancelReqVo.flowType}")
    private Integer flowType;

    @ApiModelProperty("作废类型 0-内部原因 1-外部原因 2-其他原因")
    @NotNull(message = "{NotNull.BizOrderCancelReqVo.cancelType}")
    private Integer cancelType;

    @ApiModelProperty("作废理由")
    @NotBlank(message = "{NotBlank.BizOrderCancelReqVo.cancelReason}")
    private String cancelReason;

}
