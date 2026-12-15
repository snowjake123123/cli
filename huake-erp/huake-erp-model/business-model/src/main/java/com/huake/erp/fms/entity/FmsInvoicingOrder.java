package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.validation.ProcessSubmitGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 开票申请单关联订单
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("fms_invoicing_order")
@ApiModel(value = "FmsInvoicingOrder对象", description = "开票申请单关联订单")
public class FmsInvoicingOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableField("application_id")
    private Long applicationId;

    /**
     * 内销订单id
     */
    @ApiModelProperty(value = "内销订单id")
    @TableField("order_id")
    @NotNull(message = "{NotNull.FmsInvoicingOrder.orderId}", groups = {ProcessSubmitGroup.class})
    private Long orderId;

    /**
     * 源单编号
     */
    @ApiModelProperty(value = "源单编号")
    @TableField("order_code")
    @NotBlank(message = "{NotBlank.FmsInvoicingOrder.orderCode}", groups = {ProcessSubmitGroup.class})
    private String orderCode;

    /**
     * 开票金额
     */
    @ApiModelProperty(value = "开票金额")
    @TableField("invoicing_amount")
    @NotNull(message = "{NotNull.FmsInvoicingOrder.invoicingAmount}", groups = {ProcessSubmitGroup.class})
    private BigDecimal invoicingAmount;

    /**
     * 是否作废，0未作废，1已作废，2已关闭
     */
    @ApiModelProperty(value = "是否作废，0未作废，1已作废 2已关闭")
    @TableField("is_cancel")
    private Integer isCancel;

    /**
     * 订单冻结状态 0 未冻结 1 已冻结
     */
    @ApiModelProperty(value = "订单冻结状态 0 未冻结 1 已冻结")
    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;


}
