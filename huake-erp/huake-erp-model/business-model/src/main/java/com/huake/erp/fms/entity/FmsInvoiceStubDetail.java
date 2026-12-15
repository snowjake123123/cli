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

import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 发票存根内容明细表(FmsInvoiceStubDetail)实体类
 *
 * @author kimi
 * @since 2026-06-11
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "fms_invoice_stub_detail")
@ApiModel(value = "FmsInvoiceStubDetail", description = "发票存根内容明细表-实体类")
public class FmsInvoiceStubDetail implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 发票内容明细ID
     */
    @TableId(value = "detail_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("发票内容明细ID")
    private Long detailId;

    /**
     * 发票存根ID
     */
    @ApiModelProperty("发票存根ID")
    private Long invoiceStubId;

    /**
     * 项目名称
     */
    @ApiModelProperty("项目名称")
    @Size(max = 50, message = "{Size.FmsInvoiceStubDetail.itemName}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String itemName;

    /**
     * 规格型号
     */
    @ApiModelProperty("规格型号")
    @Size(max = 50, message = "{Size.FmsInvoiceStubDetail.specModel}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String specModel;

    /**
     * 计量单位
     */
    @ApiModelProperty("计量单位")
    @Size(max = 20, message = "{Size.FmsInvoiceStubDetail.unitName}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String unitName;

    /**
     * 数量
     */
    @ApiModelProperty("数量")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @BigDecimalCustomize(scale = 12)
    private BigDecimal quantity;

    /**
     * 单价不含税
     */
    @ApiModelProperty("单价不含税")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @BigDecimalCustomize(scale = 12)
    private BigDecimal unitPriceWithoutTax;

    /**
     * 金额不含税
     */
    @ApiModelProperty("金额不含税")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @BigDecimalCustomize(scale = 12)
    private BigDecimal amountWithoutTax;

    @ApiModelProperty("税率展示名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String taxRateCnName;
    /**
     * 税率
     */
    @ApiModelProperty("税率")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal taxRate;

    /**
     * 税额
     */
    @ApiModelProperty("税额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @BigDecimalCustomize(scale = 12)
    private BigDecimal taxAmount;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
