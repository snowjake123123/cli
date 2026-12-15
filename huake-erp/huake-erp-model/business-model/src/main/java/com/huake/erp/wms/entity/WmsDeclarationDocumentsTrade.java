package com.huake.erp.wms.entity;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2024-12-19
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(description = "报关单证交易信息表")
@TableName("wms_declaration_documents_trade")
public class WmsDeclarationDocumentsTrade {

    @ApiModelProperty(value = "主键id")
    @TableId(value = "id")
    private Long id;

    @ApiModelProperty(value = "单证id")
    @TableField("document_id")
    private Long documentId;

    @ApiModelProperty(value = "订单条款id")
    @TableField("clause_id")
    private Long clauseId;

    @ApiModelProperty(value = "订单条款名称")
    @TableField("clause_name")
    private String clauseName;

    @ApiModelProperty(value = "贸易术语：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CRF 10:DIF")
    @TableField("trade_term")
    private Integer tradeTerm;

    @ApiModelProperty(value = "贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易")
    @TableField("form_commerce")
    private Integer formCommerce;

    @ApiModelProperty(value = "贸易性质 0:自营出口 1:代理出口")
    @TableField("nature_trade")
    private Integer natureTrade;

    @ApiModelProperty(value = "运输方式id")
    @TableField("transport_id")
    private Long transportId;

    @ApiModelProperty(value = "运输方式名称")
    @TableField("transport_name")
    private String transportName;

    @ApiModelProperty(value = "原产国家id")
    @TableField(value = "origin_country_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long originCountryId;

    @ApiModelProperty(value = "原产国家")
    @TableField(value = "origin_country", updateStrategy = FieldStrategy.ALWAYS)
    private String originCountry;

    @ApiModelProperty(value = "原产地")
    @TableField("origin_place")
    private String originPlace;

    @ApiModelProperty(value = "境内货源地")
    @TableField("goods_source")
    private String goodsSource;

    @ApiModelProperty(value = "出运国家id")
    @TableField(value = "shipment_country_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long shipmentCountryId;

    @ApiModelProperty(value = "出运国家")
    @TableField("shipment_country")
    private String shipmentCountry;

    @ApiModelProperty(value = "装运港口id")
    @TableField(value = "shipment_port_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long shipmentPortId;

    @ApiModelProperty(value = "装运港口")
    @TableField("shipment_port")
    private String shipmentPort;

    @ApiModelProperty(value = "目的国家id")
    @TableField(value = "destination_country_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long destinationCountryId;

    @ApiModelProperty(value = "目的国家")
    @TableField("destination_country")
    private String destinationCountry;

    @ApiModelProperty(value = "目的港口id")
    @TableField(value = "destination_port_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long destinationPortId;

    @ApiModelProperty(value = "目的港口")
    @TableField("destination_port")
    private String destinationPort;

    @ApiModelProperty(value = "保费")
    @TableField(value = "premium", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal premium;

    @ApiModelProperty(value = "运费")
    @TableField(value = "freight", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal freight;

    @ApiModelProperty(value = "杂费")
    @TableField(value = "incidentals", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal incidentals;

    @ApiModelProperty(value = "交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(value = "delivery_date", updateStrategy = FieldStrategy.ALWAYS)
    @JSONField(format = "yyyy-MM-dd")
    private Date deliveryDate;

    @ApiModelProperty(value = "信用证号")
    @TableField("credit_code")
    private String creditCode;

    @ApiModelProperty(value = "信证日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(value = "credit_date", updateStrategy = FieldStrategy.ALWAYS)
    private Date creditDate;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;
}
