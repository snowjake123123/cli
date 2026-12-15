package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 生成报关合同产品信息入参对象
 *
 * @author jiangzc
 * @since 2023-05-26
 */

@Getter
@Setter
@ToString
@ApiModel("生成报关合同产品信息入参对象")
public class WmsDeclarationContractProductGenerateVo {
    @ApiModelProperty("销售订单id")
    private Long sourceSalesOrderId;

    @ApiModelProperty("销售订单编码")
    private String sourceSalesOrderCode;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("id，主键，新增必填修改不填")
    private Long skuPdId;

    @ApiModelProperty("产品sku编码")
    private String skuPdCode;

    @ApiModelProperty("产品缩略图")
    private String filePath;

    @ApiModelProperty("产品英文名称")
    private String pdEnName;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("产品英文型号")
    private String pdEnModel;

    @ApiModelProperty("产品中文型号")
    private String pdCnModel;

    @ApiModelProperty("产品英文规格")
    private String specsEnName;

    @ApiModelProperty("产品中文规格")
    private String specsCnName;

    @ApiModelProperty("单价")
    private BigDecimal unitPrice;

    @ApiModelProperty("订单数量")
    private BigDecimal quantity;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "币别名称")
    private String currencyName;

    @ApiModelProperty("金额")
    private BigDecimal orderAmount;

    @ApiModelProperty("原产国家id")
    private Long originCountryId;

    @ApiModelProperty("原产国家")
    private String originCountry;

    @ApiModelProperty("境内货源地")
    private String goodsSource;

    @ApiModelProperty("海关编码")
    private String customsCode;

    @ApiModelProperty("品牌id")
    private Long brandId;

    @ApiModelProperty("品牌名称")
    private String brandName;

    @ApiModelProperty("目的国")
    private String destinationCountry;

    @ApiModelProperty("目的国id")
    private Long destinationCountryId;

}
