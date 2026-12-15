package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizSaleQuotationProduct;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 销售报价产品信息扩展实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-09-03
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BizSaleQuotationProductDetailRespVo extends BizSaleQuotationProduct {
    @Serial
    private static final long serialVersionUID = 3795197220942356120L;

    @ApiModelProperty(value = "产品包装主键id")
    private Long pdPackageId;

    @ApiModelProperty(value = "包装方式")
    private String packageModes;
    
    @ApiModelProperty(value = "包装方式英文")
    private String packageEnModes;

    @ApiModelProperty(value = "包装数量(内装数量)")
    @NoFormatBigDecimal
    private BigDecimal packageCount;

    @ApiModelProperty(value = "包装单位")
    private String packageUnit;

    @ApiModelProperty(value = "计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "净重")
    private BigDecimal netWeight;

    @ApiModelProperty(value = "净重单位")
    private String netWeightUnit;

    @ApiModelProperty(value = "毛重")
    private BigDecimal grossWeight;

    @ApiModelProperty(value = "毛重单位")
    private String grossWeightUnit;

    @ApiModelProperty(value = "包装净重")
    private BigDecimal packageNetWeight;

    @ApiModelProperty(value = "包装净重单位")
    private String packageNetWeightUnit;

    @ApiModelProperty(value = "包装毛重")
    @NoFormatBigDecimal
    private BigDecimal packageGrossWeight;

    @ApiModelProperty(value = "包装毛重单位")
    private String packageGrossWeightUnit;

    @ApiModelProperty(value = "长")
    @NoFormatBigDecimal
    private BigDecimal length;

    @ApiModelProperty(value = "宽")
    @NoFormatBigDecimal
    private BigDecimal width;

    @ApiModelProperty(value = "高")
    @NoFormatBigDecimal
    private BigDecimal height;

    @ApiModelProperty(value = "体积单位")
    private String volumeUnitName;

    @ApiModelProperty(value = "包装体积", hidden = true)
    private BigDecimal volume;

    @ApiModelProperty(value = "包装件数", hidden = true)
    private Integer packageNum;

    @ApiModelProperty(value = "币别符号")
    private String currencySymbol;
}
