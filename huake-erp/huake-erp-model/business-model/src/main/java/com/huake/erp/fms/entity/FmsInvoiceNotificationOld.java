package com.huake.erp.fms.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 开票通知单基础信息表(FmsInvoiceNotificationOld)实体类
 *
 * @author kimi
 * @since 2023-06-10
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "fms_invoice_notification")
@ApiModel(value = "FmsInvoiceNotificationOld", description = "开票通知单基础信息表-实体类")
public class FmsInvoiceNotificationOld extends BaseModel {

    @Serial
    private static final long serialVersionUID = -20484939104278656L;
    /**
     * 主键
     */
    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long invoiceId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String orderCode;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    private Date orderDate;
    /**
     * 单据状态
     */
    @ApiModelProperty("单据状态")
    private Integer orderStatus;

    @TableField("flow_state")
    @ApiModelProperty("审核状态")
    private Integer flowState;

    @TableField("instance_id")
    @ApiModelProperty("流程实例ID")
    private Long instanceId;
    /**
     * 发票类型
     */
    @ApiModelProperty("发票类型")
    private Integer invoiceType;
    /**
     * 待收票金额
     */
    @ApiModelProperty("待收票金额")
    private BigDecimal waitCollectionInvoiceAmount;
    /**
     * 价税合计
     */
    @ApiModelProperty("价税合计")
    private BigDecimal totalPriceTax;
    /**
     * 开票名称
     */
    @ApiModelProperty("开票名称")
    private String invoiceName;
    /**
     * 银行账户id
     */
    @ApiModelProperty("银行账户id")
    private Long bankAccountId;
    /**
     * 纳税人识别号
     */
    @ApiModelProperty("纳税人识别号")
    private String taxpayerRegistrationNo;
    /**
     * 开票地址
     */
    @ApiModelProperty("开票地址")
    private String invoiceAddress;
    /**
     * 电话
     */
    @ApiModelProperty("电话")
    private String phoneNumber;
    /**
     * 银行账号
     */
    @ApiModelProperty("银行账号")
    private String bankAccountNo;
    /**
     * 开户行
     */
    @ApiModelProperty("开户行")
    private String bankDeposit;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;
    /**
     * 制单人名称
     */
    @ApiModelProperty("制单人名称")
    private String createName;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 供货商id
     */
    @ApiModelProperty("供货商id")
    @TableField(exist = false)
    private Long supplierId;
    /**
     * 供货商编码
     */
    @ApiModelProperty("供货商编码")
    @TableField(exist = false)
    private String supplierCode;
    /**
     * 供货商名称
     */
    @ApiModelProperty("供货商名称")
    @TableField(exist = false)
    private String supplierName;

    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus;
}

