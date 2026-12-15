package com.huake.erp.business.vo.req.inq;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdPriceSku;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * APP采购询价保存专用契约，服务器身份不从请求实体复制。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "APP采购询价保存资料")
public class InqPurInquiryAppProductQuotationSaveVo {

    /**
     * 主键id。
     */
    @ApiModelProperty(value = "主键id")
    private Long id;

    /**
     * 采购询价单id。
     */
    @JsonIgnore
    private Long inquiryId;

    /**
     * 询价/推荐产品id。
     */
    @JsonIgnore
    private Long pdInfoId;

    /**
     * 报价产品类型（0：询价产品，1：推荐产品）。
     */
    @JsonIgnore
    private Integer spuPdType;

    /**
     * 是否报价（0：未报价，1：已报价）。
     */
    @JsonIgnore
    private Integer isQuoted;

    /**
     * 组织id。
     */
    @JsonIgnore
    private Long orgId;

    /**
     * 租户id。
     */
    @JsonIgnore
    private Long tenantId;

    /**
     * 采购报价人ID。
     */
    @JsonIgnore
    private Long purchaseQuoterId;

    /**
     * 采购报价人名称。
     */
    @JsonIgnore
    private String purchaseQuoterName;

    /**
     * 供货商id。
     */
    @ApiModelProperty(value = "供货商id")
    private Long supplierId;

    /**
     * 供货商编码。
     */
    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    /**
     * 供货商名称。
     */
    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    /**
     * sku产品id。
     */
    @ApiModelProperty(value = "sku产品id")
    private Long skuPdId;

    /**
     * SKU编码。
     */
    @ApiModelProperty(value = "SKU编码")
    private String skuPdCode;

    /**
     * 产品数量。
     */
    @ApiModelProperty(value = "产品数量")
    private BigDecimal pdNumber;

    /**
     * 计量单位名称。
     */
    @ApiModelProperty(value = "计量单位名称")
    private String meterUnitName;

    /**
     * 销售指导价。
     */
    @ApiModelProperty(value = "销售指导价")
    private BigDecimal saleGuidancePrice;

    /**
     * 采购指导价。
     */
    @ApiModelProperty(value = "采购指导价")
    private BigDecimal purchaseGuidancePrice;

    /**
     * 报价有效期。
     */
    @ApiModelProperty(value = "报价有效期")
    private Date quotationValidity;

    /**
     * 交货周期(天)。
     */
    @ApiModelProperty(value = "交货周期(天)")
    private Integer deliveryCycle;

    /**
     * 工厂货号。
     */
    @ApiModelProperty(value = "工厂货号")
    private String factoryProductNo;

    /**
     * 采购备注。
     */
    @ApiModelProperty(value = "采购备注")
    private String purchaseRemark;

    /**
     * 毛利率。
     */
    @ApiModelProperty(value = "毛利率")
    private BigDecimal grossMargin;

    /**
     * 阶梯价格。
     */
    @ApiModelProperty(value = "阶梯价格")
    private List<PdPriceSku> ladderList;

    /**
     * 包装资料。
     */
    @ApiModelProperty(value = "包装资料")
    private List<PdPackage> packageList;

    /**
     * 本报价行附件增量，归属由服务端报价身份确定。
     */
    @ApiModelProperty("本报价行附件增量")
    private List<BizFileReq> fileReq;
}
