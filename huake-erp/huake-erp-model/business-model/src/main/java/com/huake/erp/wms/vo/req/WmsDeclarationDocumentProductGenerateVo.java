package com.huake.erp.wms.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2024-12-23
 */
@Getter
@Setter
@ToString
@ApiModel("生成报关单证产品信息入参对象")
public class WmsDeclarationDocumentProductGenerateVo {

    @ApiModelProperty(value = "产品报关关联id")
    private Long packingProductPrimaryId;

    @ApiModelProperty(value = "产品对应的销售订单id")
    private Long sourceSalesOrderId;

    @ApiModelProperty(value = "产品对应的销售订单编码")
    private String sourceSalesOrderCode;

    @ApiModelProperty(name = "产品包装快照id")
    private Long packageSnapshotId;

    @ApiModelProperty(value = "产品快照spuId")
    private Long spuSnapshotId;

    @ApiModelProperty(value = "产品id")
    private Long pdId;

    @ApiModelProperty(value = "单价")
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "订单数量(发货数量)")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "币别")
    private String currencyName;

    @ApiModelProperty(value = "金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "海关中文名称")
    private String customsCnName;

    @ApiModelProperty(value = "海关编码")
    @TableField("customs_code")
    private String customsCode;
    
    @ApiModelProperty(value = "原产国家id")
    private Long originCountryId;

    @ApiModelProperty(value = "原产国家")
    private String originCountry;

    @ApiModelProperty(value = "境内货源地")
    private String goodsSource;
}
