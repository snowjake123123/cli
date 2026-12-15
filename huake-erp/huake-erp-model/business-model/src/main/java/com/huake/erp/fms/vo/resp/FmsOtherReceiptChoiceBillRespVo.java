package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2025-12-29
 */
@Getter
@Setter
@ApiModel("其他收款单 选单分页反餐")
public class FmsOtherReceiptChoiceBillRespVo implements Serializable {

    @ApiModelProperty("订单id")
    private Long orderId;

    @ApiModelProperty("单据编号")
    private String orderCode;

    @ApiModelProperty("单据类型")
    private Integer orderType;

    @ApiModelProperty("制单人")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    private String preparedName;

    @ApiModelProperty("协作人")
    private Long cooperationBy;

    @ApiModelProperty("协作人名称")
    private String cooperationName;

    @ApiModelProperty("客户id,供货商id,部门id")
    private Long commonId;

    @ApiModelProperty("客户名称,供货商名称,部门名称")
    private String commonName;

    @ApiModelProperty("订单金额")
    private BigDecimal amount;

    @ApiModelProperty("币种名称")
    private String currencyName;
}
