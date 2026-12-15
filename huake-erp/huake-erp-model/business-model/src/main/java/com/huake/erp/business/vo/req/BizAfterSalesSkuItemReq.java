package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-06-05
 */
@Getter
@Setter
@ApiModel("售后SKU明细行参数")
public class BizAfterSalesSkuItemReq {

    @ApiModelProperty
    private Long id;

    @ApiModelProperty(value = "SKU产品pdId", required = true)
    @NotNull(message = "{NotNull.BizAfterSales.skuPdId}")
    private Long skuPdId;

    @ApiModelProperty(value = "SKU编码")
    private String skuPdCode;

    @ApiModelProperty(value = "该SKU原出库数量")
    private BigDecimal outSendNum;

    @ApiModelProperty(value = "待收款金额")
    private BigDecimal waitReceiveAmount;

    @ApiModelProperty(value = "售后类型 - 基础资料ID")
    @NotNull(message = "{NotNull.BizAfterSales.afterSalesTypeId}")
    private Long afterSalesTypeId;

    @ApiModelProperty(value = "售后类型")
    private String afterSalesType;

    @ApiModelProperty(value = "售后类型唯一标识: 见BizAfterSaleTypeEnum")
    private String afterSalesCode;

    @ApiModelProperty(value = "售后原因 - 基础资料ID")
    @NotNull(message = "{NotNull.BizAfterSales.afterSalesReasonId}")
    private Long afterSalesReasonId;

    @ApiModelProperty(value = "售后原因")
    private String afterSalesReason;

    @ApiModelProperty(value = "退货数量（退货类售后必填：4/5/6）")
    private BigDecimal returnQuantity;

    @ApiModelProperty(value = "补发数量（补寄/换货必填：1/5）")
    private BigDecimal reissueQuantity;


    @ApiModelProperty(value = "供货商ID")
    private Long supplierId;

    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @ApiModelProperty(value = "供货商类型 0 :采购单位 1：生产单位 2:委外单位")
    private Integer supplierType;

    @ApiModelProperty(value = "供货等级")
    private Integer supplyGrade;

    @ApiModelProperty(value = "补充规格")
    private String replenishSpecs;

    @ApiModelProperty("厂家货号")
    private String manufacturerNo;

    @ApiModelProperty("生产周期")
    private String productionCycle;

}
