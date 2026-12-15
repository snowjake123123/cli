package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2024-12-23
 */
@Getter
@Setter
@ToString
@ApiModel("生成报关单证产品信息入参对象")
public class WmsDeclarationDocumentProductUpdateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1085848747608904646L;

    @ApiModelProperty("主键id")
    @NotNull(message = "{NotNull.WmsDeclarationDocumentProductUpdateVo.id}")
    private Long id;

    @ApiModelProperty("报关单证id")
    private Long documentId;

    @ApiModelProperty(value = "单价")
    private BigDecimal unitPrice;

    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "币别")
    private String currencyName;

    @ApiModelProperty(value = "金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "海关编码中文名称")
    private String customsCnName;

    @ApiModelProperty(value = "海关编码")
    private String customsCode;

    @ApiModelProperty(value = "原产国家id")
    private String originCountryId;

    @ApiModelProperty(value = "原产国家")
    private String originCountry;

    @ApiModelProperty(value = "境内货源地")
    private String goodsSource;

    @ApiModelProperty(value = "备注")
    private String remark;
}
