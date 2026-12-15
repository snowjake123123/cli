package com.huake.erp.follower.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 变更跟单员-销售订单项
 * 每个销售订单携带自己的原跟单员，用于批量更新时按订单配对匹配原跟单员
 *
 * @author system
 * @since 2026-05-06
 */
@Getter
@Setter
@ApiModel(value = "SaleOrderFollowerItem", description = "变更跟单员-销售订单项")
public class SaleOrderFollowerItem implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "销售订单ID", required = true)
    @NotNull(message = "销售订单ID不能为空")
    private Long saleOrderId;

    @ApiModelProperty(value = "原跟单员ID（为空时不校验与原跟单员一致，下游单据也不匹配原跟单员）")
    private Long originalFollowerId;
}
