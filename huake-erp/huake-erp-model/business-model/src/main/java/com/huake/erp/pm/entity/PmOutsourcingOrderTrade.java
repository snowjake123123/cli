package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 委外订单交易信息表
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pm_outsourcing_order_trade")
@ApiModel(value = "PmOutsourcingOrderTrade对象", description = "委外订单交易信息表")
public class PmOutsourcingOrderTrade implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键id
    */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "trade_id", type = IdType.ASSIGN_ID)
    private Long tradeId;

    /**
    * 委外订单id
    */
    @ApiModelProperty(value = "委外订单id")
    private Long orderId;

    /**
    * 订单条款id
    */
    @ApiModelProperty(value = "订单条款id")
    private Long clauseId;

    /**
    * 订单条款名称
    */
    @ApiModelProperty(value = "订单条款名称")
    private String clauseName;

    /**
    * 订单条款内容
    */
    @ApiModelProperty(value = "订单条款内容")
    private String clauseContent;

    /**
    * 补充条款内容
    */
    @ApiModelProperty(value = "补充条款内容")
    private String replenishClauseContent;

    /**
    * 交货日期
    */
    @ApiModelProperty(value = "交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;


}
