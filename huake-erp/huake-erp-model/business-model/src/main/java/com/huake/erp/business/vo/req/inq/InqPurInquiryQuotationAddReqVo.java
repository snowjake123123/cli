package com.huake.erp.business.vo.req.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 采购询价单新增报价行（带报价信息）请求参数
 *
 * @author heyangyang
 * @since 2026-11-11
 */
@Setter
@Getter
@ToString
@ApiModel("采购询价单新增报价行请求参数")
public class InqPurInquiryQuotationAddReqVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "采购询价单ID", required = true)
    @NotNull(message = "{NotNull.InqPurInquiryQuotationAddReqVo.inquiryId}")
    private Long inquiryId;

    @ApiModelProperty(value = "询价/推荐产品ID", required = true)
    @NotNull(message = "{NotNull.InqPurInquiryQuotationAddReqVo.pdInfoId}")
    private Long pdInfoId;

    @ApiModelProperty("原报价行id（fork新增时传原行id，新行排在原行之前；不传则排末尾）")
    private Long quotationId;

    @ApiModelProperty(value = "报价产品类型（0：询价产品，1：推荐产品），默认0")
    private Integer spuPdType = 0;

    @ApiModelProperty(value = "产品数量")
    private BigDecimal pdNumber;

    @ApiModelProperty(value = "计量单位名称")
    private String meterUnitName;

    @ApiModelProperty(value = "供货商id")
    private Long supplierId;

    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @ApiModelProperty(value = "sku产品id")
    private Long skuPdId;

    @ApiModelProperty(value = "SKU编码")
    private String skuPdCode;

    @ApiModelProperty(value = "销售指导价")
    private BigDecimal saleGuidancePrice;

    @ApiModelProperty(value = "采购指导价")
    private BigDecimal purchaseGuidancePrice;

    @ApiModelProperty(value = "单价")
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "报价有效期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date quotationValidity;

    @ApiModelProperty(value = "交货周期(天)")
    private Integer deliveryCycle;

    @ApiModelProperty(value = "工厂货号")
    private String factoryProductNo;

    @ApiModelProperty(value = "采购备注")
    private String purchaseRemark;

    @ApiModelProperty(value = "毛利率")
    private BigDecimal grossMargin;

    @ApiModelProperty(value = "打印所需的包裹id，如果没有值，则取产品档案中的第一条")
    private Long printPackageId;
}
