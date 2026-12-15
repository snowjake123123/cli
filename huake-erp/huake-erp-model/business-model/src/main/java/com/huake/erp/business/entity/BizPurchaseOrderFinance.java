package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 采购订单相关财务信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-13
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("采购订单相关财务信息实体类")
@TableName("biz_purchase_order_finance")
public class BizPurchaseOrderFinance implements Serializable {
    @Serial
    private static final long serialVersionUID = -7066422084970913551L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("purchase_id")
    @ApiModelProperty("采购订单id")
    private Long purchaseId;

    @TableField("payment_clause")
    @ApiModelProperty("付款条件")
    private Integer paymentClause;

    @TableField(exist = false)
    @ApiModelProperty("付款条件名称")
    private String paymentClauseName;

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

    @TableField(exist = false, updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("付款日期（打印模板需要）")
    private String paymentDate;

    @TableField("is_tax")
    @ApiModelProperty("是否含税")
    private Boolean tax;

    @TableField("tenant_id")
    @ApiModelProperty("租户号")
    private Long tenantId;
}
