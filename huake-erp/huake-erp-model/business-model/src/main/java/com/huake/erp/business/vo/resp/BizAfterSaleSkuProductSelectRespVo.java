package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-06-04
 */
@Getter
@Setter
public class BizAfterSaleSkuProductSelectRespVo {

    @ApiModelProperty("skuPdId")
    private Long skuPdId;

    @ApiModelProperty("sku编码")
    private String skuPdCode;

    @ApiModelProperty("出运数量")
    private BigDecimal outSendNum;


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
