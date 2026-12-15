package com.huake.erp.wms.vo.resp;

import com.huake.erp.print.annotation.NoFormatBigDecimal;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsParcelGroupBack;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 装箱单详情反参
 *
 * @author jiangzc
 * @since 2023-06-02
 */

@Setter
@Getter
@ToString
@ApiModel("装箱单详情反参")
public class WmsBoxingOrderDetailRespGroupBack extends WmsDeclarationDocumentsParcelGroupBack {

    @ApiModelProperty("包装单位")
    private String parcelUnitName;

    @ApiModelProperty("包装单位英文")
    private String parcelUnitNameEn;

    @ApiModelProperty("包装单位符号")
    private String parcelUnitNameSymbol;

    @ApiModelProperty("单位产品净重合计")
    @NoFormatBigDecimal
    private BigDecimal pdNetWeightUnitCollect;

    @ApiModelProperty("汇总产品净重")
    @NoFormatBigDecimal
    private BigDecimal pdNetWeightCollect;

    @ApiModelProperty("汇总包装净重")
    @NoFormatBigDecimal
    private BigDecimal parcelNetWeightCollect;

    @ApiModelProperty("汇总包装毛重")
    @NoFormatBigDecimal
    private BigDecimal parcelGrossWeightCollect;

    @ApiModelProperty("转换后的体积")
    @NoFormatBigDecimal
    private BigDecimal m3Volume;

    @ApiModelProperty("汇总体积")
    @NoFormatBigDecimal
    private BigDecimal m3VolumeCollect;

    @ApiModelProperty(value = "打包总数量")
    @NoFormatBigDecimal
    private BigDecimal totalPackingNum;

    @ApiModelProperty("包装方式")
    private String packageModes;

    @ApiModelProperty(value = "包装单位数量")
    @NoFormatBigDecimal
    private BigDecimal packageCount;
}
