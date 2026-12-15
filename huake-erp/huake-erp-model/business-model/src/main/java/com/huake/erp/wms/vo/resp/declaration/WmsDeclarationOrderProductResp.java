package com.huake.erp.wms.vo.resp.declaration;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 报关合同制单信息返参
 *
 * @author jiangzc
 * @since 2023-05-28
 */
@Getter
@Setter
@ToString
@ApiModel("报关合同制单信息返参")
public class WmsDeclarationOrderProductResp extends WmsDeclarationProductBase {

    @Serial
    private static final long serialVersionUID = 926085074073378198L;

    /**
     * 海关编码
     */
    @ApiModelProperty("海关编码")
    private String customsCode;

    /**
     * 产品中文名称
     */
    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;
    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    private String specsCnName;
    /**
     * 产品中文型号
     */
    @ApiModelProperty("征免方式")
    private String taxExemptionMethod;
    /**
     * 原产国家id
     */
    @ApiModelProperty("原产国家id")
    private Long originCountryId;
    /**
     * 原产国家
     */
    @ApiModelProperty("原产国家")
    private String originCountry;
    /**
     * 境内货源地
     */
    @ApiModelProperty("境内货源地")
    private String goodsSource;
    /**
     * 报关单备注
     */
    @ApiModelProperty("报关单备注")
    private String orderRemark;

    @ApiModelProperty("目的国")
    private String destinationCountry;

    @ApiModelProperty("目的国id")
    private Long destinationCountryId;

    @ApiModelProperty("品牌类型")
    private Integer brandType;

    @ApiModelProperty("品牌ID")
    private String brandId;

    @ApiModelProperty("品牌中文名称")
    private String brandName;

    @ApiModelProperty("品牌英文名称")
    private String brandNameEn;

    @ApiModelProperty("出口享惠情况")
    private Boolean isDiscounts;


}
