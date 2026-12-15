package com.huake.erp.fms.entity;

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
import java.math.BigDecimal;
import java.util.Date;

/**
 * 付款单作废/关闭扣减采购/物流结算;
 *
 * @author lw
 * @version 1.0
 * @since 2025-01-07
 */
@Getter
@Setter
@ToString
@ApiModel("付款单作废/关闭扣减采购/物流结算")
@TableName("fms_payment_cancel_bill")
public class FmsPaymentCancelBill implements Serializable {
    @Serial
    private static final long serialVersionUID = -2627239164551605878L;

    @ApiModelProperty("主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("付款单id")
    private Long billId;

    @ApiModelProperty("关联订单(采购/物流结算)id")
    private Long orderId;

    @ApiModelProperty("关联订单code")
    private String orderCode;

    @ApiModelProperty("关联订单类型")
    private Integer orderType;

    @ApiModelProperty("扣减总额")
    private BigDecimal deductionAmount;

    @TableField("create_time")
    @ApiModelProperty("创建时间")
    private Date createTime;

    @TableField("tenant_id")
    @ApiModelProperty("租户号")
    private Long tenantId;

}