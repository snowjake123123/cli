package com.huake.erp.fms.entity;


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
 * 销项发票关联单据费用信息(FmsOutputInvoiceRelationOrderCost)实体类
 *
 * @author jiangzc
 * @since 2023-06-15
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "fms_output_invoice_relation_order_cost")
@ApiModel(value = "FmsOutputInvoiceRelationOrderCost", description = "销项发票关联单据费用信息-实体类")
public class FmsOutputInvoiceRelationOrderCost {

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;
    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    private Long orderId;
    /**
     * 源单编号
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

    /**
     * 费用Id
     */
    @ApiModelProperty("费用Id")
    private Long costPrimaryId;
    /**
     * 费用名称
     */
    @ApiModelProperty("费用名称")
    private String costName;

    /**
     * 数量
     */
    @ApiModelProperty("数量")
    private Integer count = 1;

    /**
     * 计量单位名称
     */
    @ApiModelProperty("计量单位名称")
    private String meterUnitName;
    /**
     * 单价
     */
    @ApiModelProperty("单价")
    private BigDecimal unitPrice;
    /**
     * 费用金额
     */
    @ApiModelProperty("金额")
    private BigDecimal costAmount;

    @ApiModelProperty("税率展示名称")
    private String taxRateCnName;
    /**
     * 税率
     */
    @ApiModelProperty("税率")
    @BigDecimalCustomize(scale = 2)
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
    private BigDecimal totalPriceTax;
    /**
     * 本位币费用金额
     */
    @ApiModelProperty("本位币费用金额")
    private BigDecimal baseCurrencyCostAmount;
    /**
     * 币别名称
     */
    @ApiModelProperty("币别名称")
    private String currencyName;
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
