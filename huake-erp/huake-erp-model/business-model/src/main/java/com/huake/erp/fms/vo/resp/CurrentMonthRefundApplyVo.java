package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

@Getter
@Setter
@ToString
@ApiModel("当前月退款集合实体类")
public class CurrentMonthRefundApplyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -5950459171076894568L;


    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("订单id")
    private Long orderId;

    @ApiModelProperty("制单人")
    private Long preparedBy;

    @ApiModelProperty("本位币")
    private BigDecimal baseCurrencyAmount;


}
