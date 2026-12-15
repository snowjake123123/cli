package com.huake.erp.business.entity.pd;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2025-07-10
 */
@Getter
@Setter
@EqualsAndHashCode
@TableName(value = "biz_product_pack_snapshot")
@ApiModel(value = "BizProductPackSnapshot", description = "订单产品包装快照表")
public class BizProductPackSnapshot implements Serializable {


    @Serial
    private static final long serialVersionUID = -268611050218287433L;

    @ApiModelProperty(value = "主键id")
    @TableId
    private Long pdPackageSnapshotId;

    @ApiModelProperty("单据id")
    private Long orderId;

    @ApiModelProperty("单据类型")
    private Integer orderType;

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

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

}
