package com.huake.erp.fms.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 销项发票关联单据产品信息(FmsOutputInvoiceRelationOrderProduct)实体类
 *
 * @author jiangzc
 * @since 2023-06-15
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "fms_output_invoice_relation_order_product")
@ApiModel(value = "FmsOutputInvoiceRelationOrderProduct", description = "销项发票关联单据产品信息-实体类")
@Deprecated
public class FmsOutputInvoiceRelationOrderProduct {
    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;
    /**
     * 订单id
     */
    @ApiModelProperty("源单id")
    private Long orderId;

    /**
     * 订单编号
     */
    @ApiModelProperty("源单编号")
    private String orderCode;
    /**
     * 销项发票id
     */
    @ApiModelProperty("销项发票id")
    private Long invoiceId;
    /**
     * 关联发票类型 50 进项, 49销项
     */
    @ApiModelProperty("关联发票类型 50 进项, 49销项")
    private Integer invoiceSource;

    @ApiModelProperty(value = "spu快照ID")
    private Long spuSnapshotId;

    @ApiModelProperty(value = "sku快照ID")
    private Long skuSnapshotId;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    @TableField(exist = false)
    private Long pdId;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    @TableField(exist = false)
    private String pdCode;
    /**
     * 产品id
     */
    @ApiModelProperty("产品skuid")
    @TableField(exist = false)
    private Long skuPdId;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品skucode")
    @TableField(exist = false)
    private String skuPdCode;
    /**
     * 产品中文名称，销项发票可以自定义修改
     */
    @ApiModelProperty("产品中文名称")
    private String pdCnName;
    /**
     * 产品英文名称
     */
    @ApiModelProperty(name = "产品英文名称")
    @TableField(exist = false)
    private String pdEnName;
    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    @TableField(exist = false)
    private String pdCnModel;
    /**
     * 产品英文型号
     */
    @ApiModelProperty(value = "产品英文型号")
    @TableField(exist = false)
    private String pdEnModel;
    /**
     * 中文规格
     */
    @ApiModelProperty("中文规格")
    @TableField(exist = false)
    private String specsCnName;
    /**
     * 产品英文规格
     */
    @ApiModelProperty(value = "产品英文规格")
    @TableField(exist = false)
    private String specsEnName;
    /**
     * 单价
     */
    @ApiModelProperty("单价")
    private BigDecimal unitPrice;


    @ApiModelProperty("赠品单价")
    private BigDecimal giveawayUnitPrice;
    /**
     * 数量
     */
    @ApiModelProperty("数量")
    private BigDecimal count;

    @ApiModelProperty("赠品数量")
    private BigDecimal giveawayCount;


    @ApiModelProperty(value = "未开票数量")
    private BigDecimal unvoicedNum;

    @ApiModelProperty(value = "赠品未开票数量")
    private BigDecimal giveawayUnvoicedNum;

    /**
     * 计量单位名称， 销项发票可以自定义修改
     */
    @ApiModelProperty("计量单位名称")
    private String meterUnitName;
    /**
     * 订单金额
     */
    @ApiModelProperty("订单金额")
    private BigDecimal amount;

    @ApiModelProperty(value = "开票数量")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal invoicingNum;

    @ApiModelProperty(value = "赠品开票数量")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal giveawayInvoicingNum;
    /**
     * 开票单价
     */
    @ApiModelProperty("开票单价")
    private BigDecimal billingAmount;

    @ApiModelProperty(value = "赠品开票单价")
    private BigDecimal giveawayBillingAmount;

    @ApiModelProperty("税率展示名称")
    private String taxRateCnName;
    /**
     * 税率
     */
    @ApiModelProperty("税率")
    @BigDecimalCustomize(scale = 2)
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal taxRate;
    /**
     * 税额
     */
    @ApiModelProperty("税额")
    private BigDecimal taxAmount;
    /**
     * 价税合计
     */
    @ApiModelProperty("价税合计")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal totalPriceTax;

    /**
     * 是否关联
     */
    @ApiModelProperty("是否关联")
    @TableField(value = "is_relation")
    private Boolean relation;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

}
