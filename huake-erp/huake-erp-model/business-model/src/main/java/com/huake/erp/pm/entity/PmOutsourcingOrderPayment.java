package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 委外订单付款计划信息表
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pm_outsourcing_order_payment")
@ApiModel(value = "PmOutsourcingOrderPayment对象", description = "委外订单付款计划信息表")
public class PmOutsourcingOrderPayment implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键id
    */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "payment_id", type = IdType.ASSIGN_ID)
    private Long paymentId;

    /**
    * 委外订单id
    */
    @ApiModelProperty(value = "委外订单id")
    private Long orderId;

    /**
    * 付款日期
    */
    @ApiModelProperty(value = "付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date paymentDate;

    /**
    * 百分比
    */
    @ApiModelProperty(value = "百分比")
    @BigDecimalCustomize(scale = 3)
    private BigDecimal percentage;

    /**
    * 金额
    */
    @ApiModelProperty(value = "金额")
    private BigDecimal amount;

    /**
    * 付款类型;0：首付款，1：中期款，2：尾款
    */
    @ApiModelProperty(value = "付款类型;0：首付款，1：中期款，2：尾款")
    private Integer paymentType;


}
