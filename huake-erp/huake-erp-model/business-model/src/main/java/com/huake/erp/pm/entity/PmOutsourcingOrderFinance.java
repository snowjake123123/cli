package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 委外订单财务信息表
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pm_outsourcing_order_finance")
@ApiModel(value = "PmOutsourcingOrderFinance对象", description = "委外订单财务信息表")
public class PmOutsourcingOrderFinance implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键id
    */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "finance_id", type = IdType.ASSIGN_ID)
    private Long financeId;

    /**
    * 委外订单id
    */
    @ApiModelProperty(value = "委外订单id")
    private Long orderId;

    /**
    * 付款条件;0：按订单付款，1：指定日期付款，2：按账期付款，3：自定义
    */
    @ApiModelProperty(value = "付款条件;0：按订单付款，1：指定日期付款，2：按账期付款，3：自定义")
    private Integer paymentClause;

    @TableField(value = "customize_condition", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("自定义条件")
    private String customizeCondition;

    @TableField(value = "payment_date_day", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("付款日期(天)")
    private Integer paymentDateDay;

    @TableField(value = "payment_date_month", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("付款日期(月 0：上月 1：本月)")
    private Integer paymentDateMonth;

    @TableField(value = "payment_days", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("账期 天数")
    private Integer paymentDays;

    /**
    * 是否含税
    */
    @ApiModelProperty(value = "是否含税")
    private Boolean isTax;


}
