package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

@Setter
@Getter
@ToString
@ApiModel(value = "PdSkuPageVo", description = "产品供货商关联表-详情类")
public class PdSkuRespVo implements Serializable {
    /**
     * 可用库存
     */
    @ApiModelProperty(value = "可用库存")
    private BigDecimal availableStock;
    /**
     * 主供货商
     */
    @ApiModelProperty(value = "供货商")
    private String supplierName;

    @ApiModelProperty(value = "供货商")
    private String supplierCode;

    @ApiModelProperty(value = "供货商类型 0 :采购单位 1：生产单位 2:委外单位")
    private Integer supplierType;

    @ApiModelProperty(value = "供货商类型名称")
    private String supplierTypeName;
    /**
     * 主供货商id
     */
    @ApiModelProperty(value = "供货商id")
    private Long supplierId;

    @ApiModelProperty("sku_pd_id")
    private Long skuPdId;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("skuCode")
    private String skuPdCode;
    /**
     * 厂家货号
     */
    @ApiModelProperty("厂家货号")
    private String manufacturerNo;
    /**
     * 生产周期
     */
    @ApiModelProperty("生产周期")
    private String productionCycle;

    @ApiModelProperty("补充规格")
    private String replenishSpecs;
    private Date createTime;
}
