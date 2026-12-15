package com.huake.erp.business.entity;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 出口订单交易信息
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Getter
@Setter
@TableName("biz_export_order_trade")
@EqualsAndHashCode
@ToString
@ApiModel(value = "BizExportOrderTrade对象", description = "出口订单交易信息")
public class BizExportOrderTrade implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 订单id
     */
    @ApiModelProperty(value = "订单id")
    private Long exportOdId;

    /**
     * 贸易术语：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CFR 10:CIF
     */
    @ApiModelProperty(value = "贸易术语：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CFR 10:CIF")
    @Range(min = 0, max = 10, message = "{Range.BizExportOrderTrade.tradeTerm}")
    private Integer tradeTerm;

    /**
     * 交货日期类型： 0:指定日期 1:预付款到帐 2:尾款到账
     */
    @ApiModelProperty(value = "交货日期类型： 0:指定日期 1:预付款到帐 2:尾款到账")
    @Range(min = 0, max = 2, message = "{Range.BizExportOrderTrade.deliveryDateType}")
    private Integer deliveryDateType;

    /**
     * 交货日期
     */
    @ApiModelProperty(value = "交货日期 格式yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @JSONField(format = "yyyy-MM-dd")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date deliveryDate;

    /**
     * 天数
     */
    @ApiModelProperty(value = "天数")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer day;

    /**
     * 装运日期
     */
    @TableField(value = "shipment_date", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "装运日期 格式yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date shipmentDate;


    /**
     * 订单条款id
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "订单条款id")
    private Long clauseId;

    /**
     * 订单条款名称
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "订单条款名称")
    @Size(max = 64, message = "{Size.BizExportOrderTrade.clauseName}")
    private String clauseName;

    /**
     * 条款内容
     */
    @ApiModelProperty(value = "条款内容")
    private String clauseContent;

    /**
     * 补充条款内容
     */
    @ApiModelProperty(value = "补充条款内容")
    private String replenishClauseContent;

    /**
     * 目的国id
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "目的国id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizExportOrderTrade.destinationCountryId}")
    private Long destinationCountryId;

    /**
     * 目的国中文名称
     */
    @ApiModelProperty(value = "目的国中文名称")
    @TableField(value = "destination_country_cn_name", updateStrategy = FieldStrategy.ALWAYS)
    @Size(max = 64, message = "{Size.BizExportOrderTrade.destinationCountryCnName}")
    private String destinationCountryCnName;

    /**
     * 目的国英文名称
     */
    @ApiModelProperty(value = "目的国英文名称")
    @TableField(value = "destination_country_en_name")
    @Size(max = 64, message = "{Size.BizExportOrderTrade.destinationCountryEnName}")
    private String destinationCountryEnName;

    /**
     * 目的港口id
     */
    @ApiModelProperty(value = "目的港口id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long destinationPortId;

    /**
     * 目的港口中文名称
     */
    @TableField(value = "destination_port_cn_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "目的港口中文名称")
    @Size(max = 100, message = "{Size.BizExportOrderTrade.destinationPortCnName}")
    private String destinationPortCnName;

    /**
     * 目的港口中文名称
     */
    @ApiModelProperty(value = "目的港口英文名称")
    @TableField(value = "destination_port_en_name")
    @Size(max = 100, message = "{Size.BizExportOrderTrade.destinationPortEnName}")
    private String destinationPortEnName;

    /**
     * 装运港口id
     */
    @ApiModelProperty(value = "装运港口id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long portShipmentId;

    /**
     * 装运港口中文名称
     */
    @TableField(value = "port_shipment_cn_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "装运港口中文名称")
    @Size(max = 100, message = "{Size.BizExportOrderTrade.portShipmentCnName}")
    private String portShipmentCnName;

    /**
     * 装运港口英文名称
     */
    @TableField(value = "port_shipment_en_name")
    @ApiModelProperty(value = "装运港口英文名称")
    @Size(max = 100, message = "{Size.BizExportOrderTrade.portShipmentEnName}")
    private String portShipmentEnName;


    /**
     * 是否报关 0 否 1 是
     */
    @ApiModelProperty(value = "是否报关 0 否 1 是")
    @TableField(value = "is_declare_customs")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizExportOrderTrade.declareCustoms}")
    private Boolean declareCustoms;

    /**
     * 是否商检 0 否 1 是
     */
    @ApiModelProperty(value = "是否商检 0 否 1 是")
    @TableField(value = "is_commodity_inspection", updateStrategy = FieldStrategy.ALWAYS)
    private Boolean commodityInspection;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    private Long tenantId;

}
