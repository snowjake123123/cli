package com.huake.erp.fms.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 进项发票关联单据(FmsInputInvoiceRelationOrder)实体类
 *
 * @author jiangzc
 * @since 2023-06-19
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "fms_input_invoice_relation_order")
@ApiModel(value = "FmsInputInvoiceRelationOrder", description = "进项发票关联单据-实体类")
public class FmsInputInvoiceRelationOrder {
    /**
     * 关联id
     */
    @ApiModelProperty("关联id")
    private Long id;
    /**
     * 进项发票id
     */
    @ApiModelProperty("进项发票id")
    private Long invoiceId;
    /**
     * 源订单id
     */
    @ApiModelProperty("源订单id")
    private Long sourceOrderId;
    /**
     * 订单编码
     */
    @ApiModelProperty("源订单编码")
    private String sourceOrderCode;
    /**
     * 订单类型
     */
    @ApiModelProperty("源订单类型")
    private Integer sourceOrderType;
    /**
     * 采购订单类型
     */
    @ApiModelProperty("源订单类型")
    private String purchaseTypeName;
    /**
     * 源制单人
     */
    @ApiModelProperty("源制单人Id")
    private Long sourceCreateBy;

    /**
     * 源制单人
     */
    @ApiModelProperty("源制单人")
    private String sourceCreateName;
    /**
     * 厂家单号
     */
    @ApiModelProperty("厂家单号")
    private String manufacturerNum;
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

    @ApiModelProperty("供货商名称")
    private String supplierName;
    /**
     * 订单金额
     */
    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("订单本位币金额（采购订单使用）")
    private BigDecimal totalOrderBaseCurrencyAmount;

    @ApiModelProperty("销售单据id")
    private Long saleOrderId;

    @ApiModelProperty("销售单据编号")
    private String saleOrderCode;

    @ApiModelProperty("销售单单据编号")
    private Integer saleOrderType;

    @ApiModelProperty(value = "是否报关 0 否 1 是")
    private Boolean declareCustoms;

    /**
     * 币别
     */
    @ApiModelProperty("币别")
    private String currencyType;
    /**
     * 报销金额
     */
    @ApiModelProperty("报销金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal reimbursementAmount;
    /**
     * 实付金额
     */
    @ApiModelProperty("实付金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal actualAmount;
    /**
     * 已收票金额
     */
    @ApiModelProperty("已收票金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal receivedAmount;
    /**
     * 待收票金额
     */
    @ApiModelProperty("待收票金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal pendingAmount;
    /**
     * 承运商
     */
    @ApiModelProperty("承运商")
    private String carrier;
    /**
     * 所属部门
     */
    @ApiModelProperty("所属部门")
    private String deptName;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

    @TableField("is_cancel")
    @ApiModelProperty("是否作废/关闭，0正常，1已作废，2关闭")
    private Integer isCancel = BizOrderIsCancelEnum.NORMAL.getValue();

    @ApiModelProperty("是否已被红冲")
    @TableField("is_redReverse")
    private Boolean isRedReverse = Boolean.FALSE;

    public BigDecimal convertTotalAmount() {
        if (this.totalOrderAmount != null) {
            return this.totalOrderAmount;
        }
        if (this.reimbursementAmount != null) {
            return this.reimbursementAmount;
        }
        return this.actualAmount;
    }
}
