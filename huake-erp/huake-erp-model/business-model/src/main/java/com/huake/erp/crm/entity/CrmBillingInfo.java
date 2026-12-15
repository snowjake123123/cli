package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 客户开票信息表(crm_billing_info)实体类
 *
 * @author code-y
 * @version 1.0
 * @since 2022-11-28
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@TableName(value = "crm_billing_info")
@ApiModel(value = "crmBillingInfo", description = "客户开票信息实体类")
public class CrmBillingInfo extends BaseModel {

    private static final long serialVersionUID = 132510547202478513L;
    /**
     * 开票信息id
     */
    @ApiModelProperty("开票信息id")
    @TableId(value = "billing_id", type = IdType.ASSIGN_ID)
    private Long billingId;

    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @TableField("customer_id")
    private Long customerId;

    /**
     * 开票名称
     */
    @ApiModelProperty("开票名称")
    @TableField("billing_name")
    private String billingName;

    /**
     * 纳税人识别号
     */
    @ApiModelProperty("纳税人识别号")
    @TableField("taxpayer_no")
    private String taxpayerNo;

    /**
     * 开票地址
     */
    @ApiModelProperty("开票地址")
    @TableField("billing_address")
    private String billingAddress;

    /**
     * 电话
     */
    @ApiModelProperty("电话")
    @TableField("telephone")
    private String telephone;

    /**
     * 开户行名称
     */
    @ApiModelProperty("开户行名称")
    @TableField("bank_name")
    private String bankName;

    /**
     * 银行账号
     */
    @ApiModelProperty("银行账号")
    @TableField("bank_account")
    private String bankAccount;

    /**
     * 禁用标志 0启用 1禁用
     */
    @ApiModelProperty("禁用标志 0启用 1禁用")
    @TableField("billing_status")
    private Integer billingStatus;

    /**
     * 开票邮箱
     */
    @ApiModelProperty("开票邮箱")
    @TableField("invoicing_email")
    private String invoicingEmail;


    /**
     * 是否默认 0默认1不默认
     */
    @ApiModelProperty("是否默认 0默认1不默认")
    @TableField("is_default")
    private Integer defaultStatus;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    @TableField("remarks")
    private String remarks;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    @TableField(exist = false)
    private String createName;

    /**
     * 更新人姓名
     */
    @ApiModelProperty("更新人姓名")
    @TableField(exist = false)
    private String updateName;


}
