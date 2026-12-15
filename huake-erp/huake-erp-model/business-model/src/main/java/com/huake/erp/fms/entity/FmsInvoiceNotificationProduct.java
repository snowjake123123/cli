package com.huake.erp.fms.entity;


import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.math.BigDecimal;

/**
 * 开票通知单产品信息表(FmsInvoiceNotificationProduct)实体类
 *
 * @author kimi
 * @since 2023-06-10
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "fms_invoice_notification_product")
@ApiModel(value = "FmsInvoiceNotificationProduct", description = "开票通知单产品信息表-实体类")
public class FmsInvoiceNotificationProduct extends BizCommonSkuSnapshotVo {

    @Serial
    private static final long serialVersionUID = 227072977713392504L;
    /**
     * 产品信息主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("产品信息主键")
    private Long pdInfoId;
    /**
     * 中文名称
     */
    @ApiModelProperty("中文名称 默认使用快照，编辑后使用自己的")
    private String pdCnName;
    /**
     * 单价
     */
    @NotNull(message = "{NotNull.FmsInvoiceNotificationProduct.unitPrice}")
    @ApiModelProperty("单价")
    private BigDecimal unitPrice;
    /**
     * 采购数量
     */
    @NotNull(message = "{NotNull.FmsInvoiceNotificationProduct.purchaseNum}")
    @ApiModelProperty("采购数量")
    @NoFormatBigDecimal
    private BigDecimal purchaseNum;
    /**
     * 开票数量
     */
    @ApiModelProperty("开票数量")
    @NoFormatBigDecimal
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal invoiceNum;
    /**
     * 未开票数量
     */
    @ApiModelProperty("未开票数量")
    @NoFormatBigDecimal
    private BigDecimal unInvoiceNum;
    /**
     * 订单金额
     */
    @ApiModelProperty("金额")
    private BigDecimal orderPrice;
    /**
     * 开票单价
     */
    @ApiModelProperty("开票单价")
    private BigDecimal invoiceUnitPrice;

    @ApiModelProperty("开票计量单位")
    private String invoiceMeterUnitName;
    /**
     * 税率id
     */
    @ApiModelProperty("税率id")
    private Long taxRateId;
    /**
     * 税率
     */
    @ApiModelProperty("税率")
    private BigDecimal taxRate;
    /**
     * 税额
     */
    @ApiModelProperty("税额")
    private BigDecimal taxAmount;
    /**
     * 价税合计
     */
    @NotNull(message = "{NotNull.FmsInvoiceNotificationProduct.priceTax}")
    @ApiModelProperty("价税合计")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal priceTax;
    /**
     * 厂家单号
     */
    @ApiModelProperty("厂家单号")
    private String factoryNum;

    @ApiModelProperty("开票通知单id")
    private Long invoiceId;

    @ApiModelProperty("关联订单条目信息id")
    private Long id;
    /**
     * 关联订单id、
     */
    @ApiModelProperty("关联订单id、")
    private Long relateOrderId;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

    @TableField("is_tax")
    @ApiModelProperty("是否含税")
    private Boolean isTax;
    /**
     * 订单编号
     */
    @ApiModelProperty("订单编号")
    private String orderCode;
}

