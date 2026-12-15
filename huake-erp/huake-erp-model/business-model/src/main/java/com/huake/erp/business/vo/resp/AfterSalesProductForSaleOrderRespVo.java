package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-07-13
 */
@Data
@ApiModel("售后SPU关联SKU查询VO")

public class AfterSalesProductForSaleOrderRespVo {
    // basops 字段
    @ApiModelProperty("SPU主键ID")
    private Long billProductSpuId;

    @ApiModelProperty("售后单据ID")
    private Long billId;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty("赠送数量")
    private BigDecimal giveawayCount;

    @ApiModelProperty("来源标识")
    private Integer source;

    // basopsku 字段
    @ApiModelProperty("SKU主键ID")
    private Long billProductSkuId;

    @ApiModelProperty("售后类型ID")
    private Long afterSalesTypeId;

    @ApiModelProperty("售后类型名称")
    private String afterSalesType;

    @ApiModelProperty("售后类型编号")
    private String afterSalesCode;

    @ApiModelProperty("退回数量")
    private BigDecimal returnQuantity;

    @ApiModelProperty("补发数量")
    private BigDecimal reissueQuantity;

}
