package com.huake.erp.business.vo.req.pd;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2025-07-10
 */
@Getter
@Setter
public class BizProductPackageSnapshotReqVo {

    @ApiModelProperty(value = "主键id")
    private Long pdPackageSnapshotId;

    @ApiModelProperty(value = "产品包装主键id")
    private Long pdPackageId;

    @ApiModelProperty(value = "包装方式")
    private String packageModes;

    @ApiModelProperty(value = "包装数量")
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
    private BigDecimal packageGrossWeight;

    @ApiModelProperty(value = "包装毛重单位")
    private String packageGrossWeightUnit;

    @ApiModelProperty(value = "长")
    private BigDecimal length;

    @ApiModelProperty(value = "宽")
    private BigDecimal width;

    @ApiModelProperty(value = "高")
    private BigDecimal height;

    @ApiModelProperty(value = "体积")
    private BigDecimal volume;

    @ApiModelProperty(value = "长度单位")
    private String lengthUnitName;

    @ApiModelProperty(value = "体积单位")
    private String volumeUnitName;

    @ApiModelProperty
    private Long orderId;

    @ApiModelProperty
    private Integer orderType;

}
