package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 产品条码分页响应。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("PdBarcodePageRespVo")
public class PdBarcodePageRespVo {

    @ApiModelProperty(value = "条码ID")
    private Long barcodeId;

    @ApiModelProperty(value = "条码编号")
    private String barcode;

    @ApiModelProperty(value = "条码码制：1 EAN-13，2 ITF-14，3 CODE128")
    private Integer symbology;

    @ApiModelProperty(value = "码制名称")
    private String symbologyName;

    @ApiModelProperty(value = "绑定SKU编码")
    private String skuCode;

    @ApiModelProperty(value = "绑定包装规格ID")
    private Long packageId;

    @ApiModelProperty(value = "绑定包装规格名称")
    private String packageModes;

    @ApiModelProperty(value = "包装单位名称")
    private String packageUnitName;

    @ApiModelProperty(value = "换算率：包装规格对应的基本单位数量")
    private BigDecimal conversionRate;

    @ApiModelProperty(value = "基本计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "条码来源：1 厂家条码，2 系统生成")
    private Integer sourceType;

    @ApiModelProperty(value = "来源名称")
    private String sourceTypeName;

    @ApiModelProperty(value = "是否主条码")
    private Boolean primaryFlag;

    @ApiModelProperty(value = "状态：0 启用，1 停用")
    private Integer status;

    @ApiModelProperty(value = "备注")
    private String remark;
}
