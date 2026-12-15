package com.huake.erp.wms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2025-07-17
 */
@Getter
@Setter
public class WmsDeclarationDocumentsCreateProduct implements Serializable {

    @ApiModelProperty("报关单证产品主键id")
    private Long id;

    @ApiModelProperty(name = "产品包装快照id")
    private Long packageSnapshotId;

    @ApiModelProperty(value = "产品快照spuId")
    private Long spuSnapshotId;

    @ApiModelProperty(value = "销售订单id")
    private Long sourceSalesOrderId;

    @ApiModelProperty(value = "销售订单编码")
    private String sourceSalesOrderCode;

    @ApiModelProperty(value = "产品id")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "产品缩略图")
    private String pdMainPath;

    @ApiModelProperty(value = "产品英文名称")
    private String pdEnName;

    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品英文型号")
    private String pdEnModel;

    @ApiModelProperty(value = "产品中文型号")
    private String pdCnModel;

    @ApiModelProperty(value = "产品英文规格")
    private String specsEnName;

    @ApiModelProperty(value = "产品中文规格")
    private String specsCnName;

    @ApiModelProperty(value = "单价")
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "销售订单订单数量")
    @NoFormatBigDecimal
    private BigDecimal saleNum;

    @ApiModelProperty(value = "订单数量")
    @NoFormatBigDecimal
    private BigDecimal orderNum;

    @ApiModelProperty(value = "计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位")
    private String saleMeterUnitName;

    @ApiModelProperty(value = "币别")
    private String currencyName;

    @ApiModelProperty(value = "金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "海关中文名称")
    private String customsCnName;

    @ApiModelProperty(value = "海关编码")
    private String customsCode;

    @ApiModelProperty(value = "原产国家id")
    private Long originCountryId;

    @ApiModelProperty(value = "原产国家")
    private String originCountry;

    @ApiModelProperty(value = "原产地")
    private String goodsSource;

    @ApiModelProperty(value = "包装单位数量")
    private BigDecimal packageCount;

    @ApiModelProperty(value = "包装单位")
    private String packageUnit;

    @ApiModelProperty(value = "产品包装主键id")
    private Long pdPackageId;

    @ApiModelProperty(value = "包装方式")
    @TableField(exist = false)
    private String packageModes;


}
