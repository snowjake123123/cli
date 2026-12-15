package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 开票申请单
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fms_invoicing_application")
@ApiModel(value = "FmsInvoicingApplication对象", description = "开票申请单")
public class FmsInvoicingApplication extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "application_id", type = IdType.ASSIGN_ID)
    @NotNull(message = "{NotNull.FmsInvoicingApplication.applicationId}", groups = {UpdateGroup.class})
    private Long applicationId;

    @ApiModelProperty(value = "单据编号")
    @TableField("code")
    private String code;

    @ApiModelProperty(value = "单据日期")
    @TableField("document_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDate;

    @ApiModelProperty(value = "流程id")
    @TableField("instance_id")
    private Long instanceId;

    @ApiModelProperty(value = "审核状态： 0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
    @TableField("flow_state")
    private Integer flowState;

    @ApiModelProperty(value = "订单冻结状态 0 未冻结1 已冻结")
    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus;

    @ApiModelProperty(value = "客户id")
    @TableField("customer_id")
    @NotNull(message = "{NotNull.FmsInvoicingApplication.customerId}")
    private Long customerId;
    /**
     * 客户原始id
     */
    @ApiModelProperty(value = "客户原始id")
    @TableField("original_customer_id")
    private Long originalCustomerId;


    @ApiModelProperty(value = "客户编码")
    @TableField("customer_code")
    private String customerCode;


    @ApiModelProperty(value = "客户名称")
    @TableField("customer_name")
    @NotBlank(message = "{FmsInvoicingApplication.customerName.NotBlank}")
    private String customerName;


    @ApiModelProperty(value = "申请部门id")
    @TableField("dept_id")
    private Long deptId;

    @ApiModelProperty(value = "申请部门名称")
    @TableField("dept_name")
    private String deptName;

    @ApiModelProperty(value = "申请开票总额（各订单卡片申请开票金额之和）")
    @TableField("total_invoice_amount")
    private BigDecimal totalInvoiceAmount;

    /**
     * 关联销售订单收款状态：0未收款 1部分收款 2已收款
     * 仅用于审批流路由变量（提交审批时填充），不落库
     */
    @ApiModelProperty(value = "关联销售订单收款状态：0未收款 1部分收款 2已收款")
    @TableField(exist = false)
    private Integer receiptStatus;


    @ApiModelProperty(value = "发票类型 FmsInvoiceTypeEnum :")
    @TableField("invoice_type")
    private Integer invoiceType;

    @ApiModelProperty(value = "开票名称")
    @TableField("billing_name")
    @NotBlank(message = "{FmsInvoicingApplication.invoiceTitle.NotBlank}")
    private String billingName;

    @ApiModelProperty(value = "纳税人识别号")
    @TableField("taxpayer_no")
    @NotBlank(message = "{FmsInvoicingApplication.taxId.NotBlank}")
    private String taxpayerNo;

    @ApiModelProperty(value = "开户行名称")
    @TableField("deposit_bank_name")
    @NotBlank(message = "{FmsInvoicingApplication.bankName.NotBlank}")
    private String depositBankName;

    @ApiModelProperty(value = "开户行账号")
    @TableField("deposit_bank_account")
    @NotBlank(message = "{FmsInvoicingApplication.bankAccount.NotBlank}")
    private String depositBankAccount;

    @ApiModelProperty(value = "开票地址")
    @TableField("billing_address")
    @NotBlank(message = "{FmsInvoicingApplication.invoiceAddress.NotBlank}")
    private String billingAddress;

    @ApiModelProperty(value = "联系电话")
    @TableField("contact_phone")
    private String contactPhone;

    @ApiModelProperty(value = "收票邮箱")
    @TableField("receive_email")
    private String receiveEmail;

    @ApiModelProperty(value = "收票电话")
    @TableField("receive_phone")
    private String receivePhone;

    @ApiModelProperty(value = "申请备注")
    @TableField("remark")
    @Size(max = 100, message = "{Size.FmsInvoicingApplication.remark}")
    private String remark;

    @ApiModelProperty(value = "创建人名称")
    @TableField("create_name")
    private String createName;

    @ApiModelProperty(value = "更新人名称")
    @TableField("update_name")
    private String updateName;

    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty(value = "乐观锁版本号，新增不传，编辑必须回传")
    @NotNull(message = "{NotNull.FmsInvoicingApplication.version}", groups = UpdateGroup.class)
    @Version
    private Integer version;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableField(exist = false)
    private Integer deleteFlag;

}
