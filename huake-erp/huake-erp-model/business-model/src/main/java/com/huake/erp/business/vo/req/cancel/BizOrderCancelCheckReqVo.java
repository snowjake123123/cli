package com.huake.erp.business.vo.req.cancel;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 订单发起作废入参VO
 *
 * @author xiaokang
 * @since 2024-11-11
 */
@Getter
@Setter
public class BizOrderCancelCheckReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6368263909711974390L;

    @ApiModelProperty("源订单ID")
    @NotNull(message = "{NotNull.BizOrderCancelCheckReqVo.sourceOrderId}")
    private Long sourceOrderId;

    @ApiModelProperty("源订单类型")
    @NotNull(message = "{NotNull.BizOrderCancelCheckReqVo.sourceOrderType}")
    private Integer sourceOrderType;

}
