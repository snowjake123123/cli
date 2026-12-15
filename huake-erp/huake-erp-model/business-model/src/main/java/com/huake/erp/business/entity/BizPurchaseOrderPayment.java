package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 采购订单相关付款计划信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-13
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("采购订单相关付款计划信息实体类")
@TableName("biz_purchase_order_payment")
public class BizPurchaseOrderPayment implements Serializable {
    @Serial
    private static final long serialVersionUID = 8317597618505665634L;


    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("purchase_id")
    @ApiModelProperty("采购订单id")
    private Long purchaseId;

    @TableField("payment_date")
    @ApiModelProperty("付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date paymentDate;

    @TableField("percentage")
    @ApiModelProperty("比例（%）")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal percentage;

    @TableField("amount")
    @ApiModelProperty("金额")
    private BigDecimal amount;

    @TableField("payment_type")
    @ApiModelProperty("付款类型")
    private Integer paymentType;

    @TableField("tenant_id")
    @ApiModelProperty("租户号")
    private Long tenantId;

}
