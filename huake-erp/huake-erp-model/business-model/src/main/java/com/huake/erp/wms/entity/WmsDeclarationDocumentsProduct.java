package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2024-12-19
 */
@Data
@ApiModel(description = "报关单证产品信息表")
@TableName("wms_declaration_documents_product")
public class  WmsDeclarationDocumentsProduct {

    @ApiModelProperty(value = "主键id")
    @TableId(value = "id")
    private Long id;

    @ApiModelProperty(value = "合同id")
    @TableField("document_id")
    private Long documentId;

    @ApiModelProperty(name = "产品包装快照id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long packageSnapshotId;

    @ApiModelProperty(value = "产品快照spuId")
    private Long spuSnapshotId;

    @ApiModelProperty(value = "销售订单id")
    @TableField("source_sales_order_id")
    private Long sourceSalesOrderId;

    @ApiModelProperty(value = "销售订单编码")
    @TableField("source_sales_order_code")
    private String sourceSalesOrderCode;

    @ApiModelProperty(value = "产品id")
    @TableField(exist = false)
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    @TableField(exist = false)
    private String pdCode;

    @ApiModelProperty(value = "产品缩略图")
    @TableField(exist = false)
    private String pdMainPath;

    @ApiModelProperty(value = "产品英文名称")
    @TableField(exist = false)
    private String pdEnName;

    @ApiModelProperty(value = "产品中文名称")
    @TableField(exist = false)
    private String pdCnName;

    @ApiModelProperty(value = "产品英文型号")
    @TableField(exist = false)
    private String pdEnModel;

    @ApiModelProperty(value = "产品中文型号")
    @TableField(exist = false)
    private String pdCnModel;

    @ApiModelProperty(value = "产品英文规格")
    @TableField(exist = false)
    private String specsEnName;

    @ApiModelProperty(value = "产品中文规格")
    @TableField(exist = false)
    private String specsCnName;

    @ApiModelProperty(value = "单价")
    @TableField("unit_price")
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "销售订单订单数量")
    @TableField("sale_num")
    @NoFormatBigDecimal
    private BigDecimal saleNum;

    @ApiModelProperty(value = "计量单位")
    @TableField(exist = false)
    private String saleMeterUnitName;

    @ApiModelProperty(value = "订单数量")
    @TableField("order_num")
    @NoFormatBigDecimal
    private BigDecimal orderNum;

    @ApiModelProperty(value = "计量单位")
    @TableField("meter_unit_name")
    private String meterUnitName;

    @ApiModelProperty(value = "币别")
    @TableField("currency_name")
    private String currencyName;

    @ApiModelProperty(value = "金额")
    @TableField("order_amount")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "运费均摊金额")
    @TableField(exist = false)
    private BigDecimal shareEquallyAmount;

    @ApiModelProperty(value = "海关中文名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String customsCnName;

    @ApiModelProperty(value = "海关编码")
    @TableField("customs_code")
    private String customsCode;

    @ApiModelProperty(value = "原产国家id")
    @TableField("origin_country_id")
    private Long originCountryId;

    @ApiModelProperty(value = "原产国家")
    @TableField("origin_country")
    private String originCountry;

    @ApiModelProperty(value = "境内货源地")
    @TableField("goods_source")
    private String goodsSource;

    @ApiModelProperty(value = "备注")
    @TableField("remark")
    private String remark;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

    @ApiModelProperty(value = "包装单位数量")
    @TableField(exist = false)
    private BigDecimal packageCount;

    @ApiModelProperty(value = "包装单位")
    @TableField(exist = false)
    private String packageUnit;
    
    @ApiModelProperty(value = "产品包装主键id")
    @TableField(exist = false)
    private Long pdPackageId;

    @ApiModelProperty(value = "包装方式")
    @TableField(exist = false)
    private String packageModes;
    
    @ApiModelProperty(value = "包装方式英文")
    @TableField(exist = false)
    private String packageEnModes;
    
    @ApiModelProperty(value = "产品合并状态")
    @TableField("product_merged_status")
    private Boolean productMergedStatus;
}
