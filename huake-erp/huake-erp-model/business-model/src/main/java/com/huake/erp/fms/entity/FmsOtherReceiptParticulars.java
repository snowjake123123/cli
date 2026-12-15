package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-12-25
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("fms_other_receipt_particulars")
@ApiModel(value = "FmsOtherReceiptParticulars对象", description = "其他收款单收款明细")
public class FmsOtherReceiptParticulars implements Serializable {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("主单ID")
    @NotNull(message = "主单ID不能为空")
    private Long receiptBaseId;

    @ApiModelProperty("费用项目ID")
    @TableField("expense_item_id")
    private Long expenseItemId;

    @ApiModelProperty("费用项目名称")
    @TableField("expense_item_name")
    private String expenseItemName;

    @ApiModelProperty("收款金额")
    @TableField("amount")
    private BigDecimal amount;

    @ApiModelProperty(value = "本位币收款金额")
    @TableField("base_currency_amount")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("源单ID")
    @TableField("source_bill_id")
    private Long sourceBillId;

    @ApiModelProperty("源单编号")
    @TableField("source_bill_code")
    private String sourceBillCode;

    @ApiModelProperty("源制单人ID")
    @TableField("source_creator_id")
    private Long sourceCreatorId;

    @ApiModelProperty("源制单人姓名")
    @TableField("source_creator_name")
    private String sourceCreatorName;

    @ApiModelProperty("备注")
    @TableField("remark")
    private String remark;

    @ApiModelProperty("组织ID")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty("租户ID")
    @TableField("tenant_id")
    private Long tenantId;

    @ApiModelProperty(value = "返回附件")
    @TableField(exist = false)
    private List<BizFileResp> fileResps;

    @ApiModelProperty("保存附件")
    @TableField(exist = false)
    private List<BizFileReq> fileReq;

}
