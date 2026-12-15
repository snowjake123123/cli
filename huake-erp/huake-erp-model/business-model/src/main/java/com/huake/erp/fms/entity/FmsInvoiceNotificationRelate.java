package com.huake.erp.fms.entity;


import com.baomidou.mybatisplus.annotation.FieldFill;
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
 * 开票通知单关联订单表(FmsInvoiceNotificationRelate)实体类
 *
 * @author kimi
 * @since 2023-06-10
 */
@Setter
@Getter
@ToString
@TableName(value = "fms_invoice_notification_relate")
@ApiModel(value = "FmsInvoiceNotificationRelate", description = "开票通知单关联订单表-实体类")
public class FmsInvoiceNotificationRelate implements Serializable {

    @Serial
    private static final long serialVersionUID = -40556392822659625L;
    /**
     * 主键
     */
    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 开票通知单id
     */
    @ApiModelProperty("开票通知单id")
    private Long invoiceId;
    /**
     * 关联订单id
     */
    @ApiModelProperty("关联订单id")
    private Long relateOrderId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceOrderCode;
    /**
     * 源单类型
     */
    @ApiModelProperty("源单类型")
    private String sourceOrderType;
    /**
     * 采购类型
     */
    @ApiModelProperty("采购类型：0：出口采购 1：内销采购 2：库存采购 3：其他采购")
    private Integer purchaseType;
    /**
     * 源制单人
     */
    @ApiModelProperty("源制单人")
    private Long sourceCreateBy;
    /**
     * 源制单人名称
     */
    @ApiModelProperty("源制单人名称")
    private String sourceCreateName;
    /**
     * 厂家单号
     */
    @ApiModelProperty("厂家单号")
    private String factoryNum;
    /**
     * 供货商id
     */
    @ApiModelProperty("供货商id")
    private Long supplierId;
    /**
     * 供货商编码
     */
    @ApiModelProperty("供货商编码")
    private String supplierCode;
    /**
     * 供货商名称
     */
    @ApiModelProperty("供货商名称")
    private String supplierName;
    /**
     * 订单金额
     */
    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;
    /**
     * 实付金额
     */
    @ApiModelProperty("实付金额")
    private Double actuallyPaidAmount;
    /**
     * 已收票金额
     */
    @ApiModelProperty("已收票金额")
    private BigDecimal receivedAmount;
    /**
     * 待收票金额
     */
    @ApiModelProperty("待收票金额")
    private BigDecimal waitAmount;
    /**
     * 币别id
     */
    @ApiModelProperty("币别id")
    private Long currencyId;
    /**
     * 币别名称
     */
    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

    @TableField("is_tax")
    @ApiModelProperty("是否含税;0：否，1：是")
    private Boolean isTax;

    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus;

    @TableField("is_cancel")
    @ApiModelProperty("是否作废/关闭，0正常，1已作废，2关闭")
    private Integer isCancel = BizOrderIsCancelEnum.NORMAL.getValue();
}

