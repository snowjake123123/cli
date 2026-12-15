package com.huake.erp.business.vo.req.cancel;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 订单制单人公用类
 *
 * @author xiaokang
 * @since 2024-11-11
 */
@Getter
@Setter
public class BizOrderCreatorVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6368263909711974390L;

    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "订单类型，内销订单/出口订单/采购订单... 以BizSourceBillTypeEnum为准")
    private Integer orderType;

    @ApiModelProperty(value = "订单编号")
    private String orderCode;

    @ApiModelProperty(value = "制单人id")
    private Long createBy;

    @ApiModelProperty(value = "制单人名称")
    private String createName;

    /**
     * 只有当销售订单下游生成出库单且出库单已出库时，需要给发起作废用户的上级主管也发送待办
     */
    @ApiModelProperty("是否上级 默认否")
    private Boolean isSuperiors = false;

}
