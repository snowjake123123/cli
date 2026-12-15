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
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 开票信息
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("fms_invoicing_info")
@ApiModel(value = "FmsInvoicingInfo对象", description = "开票信息")
public class FmsInvoicingInfo implements Serializable {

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
     * 开票名称
     */
    @ApiModelProperty(value = "开票名称")
    @TableField("billing_name")
    @Size(max = 100, message = "{Size.FmsInvoicingInfo.billingName}")
    @NotBlank(message = "{NotBlank.FmsInvoicingInfo.billingName}", groups = {ProcessSubmitGroup.class})
    private String billingName;

    /**
     * 纳税人识别号
     */
    @ApiModelProperty(value = "纳税人识别号")
    @TableField("taxpayer_no")
    @Size(max = 50, message = "{Size.FmsInvoicingInfo.taxpayerNo}")
    @NotBlank(message = "{NotBlank.FmsInvoicingInfo.taxpayerNo}", groups = {ProcessSubmitGroup.class})
    private String taxpayerNo;

    /**
     * 开票地址
     */
    @ApiModelProperty(value = "开票地址")
    @TableField("billing_address")
    @Size(max = 250, message = "{Size.FmsInvoicingInfo.billingAddress}")
    private String billingAddress;

    /**
     * 电话
     */
    @ApiModelProperty(value = "电话")
    @Size(max = 30, message = "{Size.FmsInvoicingInfo.telephone}")
    @TableField("telephone")
    private String telephone;

    /**
     * 开户行名称
     */
    @ApiModelProperty(value = "开户行名称")
    @TableField("bank_name")
    @Size(max = 50, message = "{Size.FmsInvoicingInfo.bankName}")
    @NotBlank(message = "{NotBlank.FmsInvoicingInfo.bankName}", groups = {ProcessSubmitGroup.class})
    private String bankName;

    /**
     * 银行账号
     */
    @ApiModelProperty(value = "银行账号")
    @TableField("bank_account")
    @Size(max = 50, message = "{Size.FmsInvoicingInfo.bankAccount}")
    @NotBlank(message = "{NotBlank.FmsInvoicingInfo.bankAccount}", groups = {ProcessSubmitGroup.class})
    private String bankAccount;

    /**
     * 邮箱
     */
    @ApiModelProperty(value = "邮箱")
    @TableField("invoicing_email")
    @Size(max = 32, message = "{Size.FmsInvoicingInfo.invoicingEmail}")
    private String invoicingEmail;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;


}
