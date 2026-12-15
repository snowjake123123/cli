package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 付款单关联订单信息表;
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-29
 */
@Getter
@Setter
@ToString
@ApiModel("付款单关联订单信息表")
@TableName("fms_payment_relation_bill")
public class FmsPaymentRelationBill implements Serializable {
    @Serial
    private static final long serialVersionUID = -2627239164551605874L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("bill_id")
    @ApiModelProperty("付款单id")
    private Long billId;

    @TableField("relation_id")
    @ApiModelProperty("关联订单id（上游订单id）")
    private Long relationId;

    @TableField("relation_code")
    @ApiModelProperty("关联订单编号（上游订单编号）")
    private String relationCode;

    @TableField("relation_by")
    @ApiModelProperty("关联订单制单人（上游订单制单人）")
    private Long relationBy;

    @TableField("relation_by_name")
    @ApiModelProperty("关联订单制单人姓名（上游订单制单人）")
    private String relationByName;

    @TableField("relation_amount")
    @ApiModelProperty("关联订单金额（上游订单金额）")
    private BigDecimal relationAmount;

    @TableField("relation_base_currency_amount")
    @ApiModelProperty("关联订单金额（上游订单金额）")
    private BigDecimal relationBaseCurrencyAmount;

    @TableField("is_tax")
    @ApiModelProperty("是否含税;0：否，1：是")
    private Boolean tax;

    @TableField("is_cancel")
    @ApiModelProperty("是否作废/关闭，0正常，1已作废，2关闭")
    private Integer isCancel = BizOrderIsCancelEnum.NORMAL.getValue();

    @ApiModelProperty(value = "订单冻结状态 0 未冻结1 已冻结")
    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus = Boolean.FALSE;

    @TableField("tenant_id")
    @ApiModelProperty("租户号")
    private Long tenantId;

}