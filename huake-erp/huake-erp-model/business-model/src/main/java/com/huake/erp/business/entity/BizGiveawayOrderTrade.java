package com.huake.erp.business.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 赠品订单交易信息(BizGiveawayOrderTrade)实体类
 *
 * @author jiangzc
 * @since 2023-09-18 15:17:56
 */
@Setter
@Getter
@ToString
@TableName(value = "biz_giveaway_order_trade")
@ApiModel(value = "BizGiveawayOrderTrade", description = "赠品订单交易信息-实体类")
public class BizGiveawayOrderTrade implements Serializable {

    @Serial
    private static final long serialVersionUID = 738734534074901390L;
    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;
    /**
     * 赠品订单id
     */
    @ApiModelProperty("赠品订单id")
    private Long orderId;
    /**
     * 贸易术语：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CFR 10:CIF
     */
    @ApiModelProperty("贸易术语：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CFR 10:CIF")
    private Integer tradeTerm;
    /**
     * 交货日期类型： 0:指定日期 1:预付款到帐 2:尾款到账
     */
    @ApiModelProperty("交货日期类型： 0:指定日期 1:预付款到帐 2:尾款到账")
    private Integer deliveryDateType;
    /**
     * 目的国id
     */
    @ApiModelProperty("目的国id")
    private Long destinationCountryId;
    /**
     * 目的国名称
     */
    @ApiModelProperty("目的国名称")
    private String destinationCountryName;
    /**
     * 目的港口id
     */
    @ApiModelProperty("目的港口id")
    private Long destinationPortId;
    /**
     * 目的港口名称
     */
    @ApiModelProperty("目的港口名称")
    private String destinationPortName;
    /**
     * 装运港口id
     */
    @ApiModelProperty("装运港口id")
    private Long portShipmentId;
    /**
     * 装运港口名称
     */
    @ApiModelProperty("装运港口名称")
    private String portShipmentName;
    /**
     * 是否报关 0 否 1 是
     */
    @ApiModelProperty(value = "是否报关 0 否 1 是")
    @TableField(value = "is_declare_customs")
    private Boolean declareCustoms;

    /**
     * 是否商检 0 否 1 是
     */
    @ApiModelProperty(value = "是否商检 0 否 1 是")
    @TableField(value = "is_commodity_inspection")
    private Boolean commodityInspection;
    /**
     * 交货日期
     */
    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;
    /**
     * 天数
     */
    @ApiModelProperty("天数")
    private Integer day;
    /**
     * 订单条款id
     */
    @ApiModelProperty("订单条款id")
    private Long clauseId;
    /**
     * 订单条款名称
     */
    @ApiModelProperty("订单条款名称")
    private String clauseName;
    /**
     * 条款内容
     */
    @ApiModelProperty("条款内容")
    private String clauseContent;
    /**
     * 补充条款内容
     */
    @ApiModelProperty("补充条款内容")
    private String replenishClauseContent;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

}
