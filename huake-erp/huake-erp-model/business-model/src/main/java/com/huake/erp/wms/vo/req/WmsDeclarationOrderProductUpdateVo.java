package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;

/**
 * 修改报关单产品信息入参对象
 *
 * @author jiangzc
 * @since 2023-05-29
 */
@Getter
@Setter
@ToString
@ApiModel("修改报关单产品信息入参对象")
public class WmsDeclarationOrderProductUpdateVo {

    @ApiModelProperty("主键id")
    @NotNull(message = "{NotNull.WmsDeclarationOrderProductUpdateVo.id}")
    private Long id;

    /**
     * 订单备注
     */
    @ApiModelProperty("征免方式")
    @NotNull(message = "{NotNull.WmsDeclarationOrderProductUpdateVo.taxExemptionMethod}")
    private String taxExemptionMethod;

    /**
     * 订单备注
     */
    @ApiModelProperty("报关单产品备注")
    private String orderRemark;

    @ApiModelProperty("目的国ID")
    private Long destinationCountryId;

    @ApiModelProperty("目的国")
    private String destinationCountry;

    @ApiModelProperty("品牌类型")
    private Integer brandType;

    @ApiModelProperty("品牌ID")
    private Long brandId;

    @ApiModelProperty("品牌中文名称")
    private String brandName;

    @ApiModelProperty("品牌英文名称")
    private String brandNameEn;

    @ApiModelProperty("出口享惠情况")
    private Boolean isDiscounts;

    @ApiModelProperty("海关编码")
    private String customsCode;

}
