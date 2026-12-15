package com.huake.erp.business.entity;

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

/**
 * 销售报价单费用信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-08
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("销售报价单费用信息实体类")
@TableName("biz_sale_quotation_expense")
public class BizSaleQuotationExpense implements Serializable {
    @Serial
    private static final long serialVersionUID = 2811693498676814300L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private String id;

    @TableField("quotation_id")
    @ApiModelProperty("报价单id")
    private Long quotationId;

    @TableField("expense_id")
    @ApiModelProperty("费用id")
    private Long expenseId;

    @TableField("expense_name")
    @ApiModelProperty("费用名称")
    private String expenseName;

    @TableField(exist = false)
    @ApiModelProperty("费用英文名称")
    private String expenseEnName;

    @TableField("payment_id")
    @ApiModelProperty("付费方式id")
    private Long paymentId;

    @TableField("payment_name")
    @ApiModelProperty("付费方式名称")
    private String paymentName;

    @TableField("payee")
    @ApiModelProperty("收款单位")
    private String payee;

    @TableField("amount")
    @ApiModelProperty("金额")
    private BigDecimal amount;

    @TableField("currency")
    @ApiModelProperty("币别")
    private String currency;

    @TableField(exist = false)
    @ApiModelProperty("币别符号")
    private String currencySymbol;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("租户id")
    private Long tenantId;

}
