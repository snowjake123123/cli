package com.huake.erp.fms.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 销项发票(FmsOutputInvoice)实体类
 *
 * @author jiangzc
 * @since 2023-06-15
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "fms_output_invoice")
@ApiModel(value = "FmsOutputInvoice", description = "销项发票-基础信息实体类")
public class FmsOutputInvoice extends BaseModel {

    private static final long serialVersionUID = 968893928007728113L;

    @TableId(value = "invoice_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long invoiceId;

    @ApiModelProperty("单据编号")
    private String invoiceCode;

    @ApiModelProperty("开票时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDate;

    @ApiModelProperty(value = "是否加急：0普通 1加急")
    private Integer isUrgent;

    /**
     * ************************
     * 销售订单信息
     *****************************/
    @ApiModelProperty("销售订单单据id")
    private Long saleOrderId;

    @ApiModelProperty("销售订单单据编号")
    private String saleOrderCode;

    @ApiModelProperty("销售订单单据类型 12内销 13出口")
    private Integer saleOrderType;

    @ApiModelProperty(value = "销售订单版本")
    private Integer saleOrderVersion;

    @ApiModelProperty(value = "销售订单日期")
    private Date saleOrderDate;

    @ApiModelProperty(value = "销售订单状态")
    private Integer saleOrderStatus;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty(value = "原币兑组织本位币的提交汇率")
    private BigDecimal saleSubmitDateRate;

    @ApiModelProperty("销售订单制单人id")
    private Long saleOrderCreateBy;

    @ApiModelProperty("销售订单制单人")
    private String saleOrderCreateName;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "订单币别")
    private String orderCurrency;

    @ApiModelProperty(value = "本位币金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty(value = "本位币别")
    private String baseCurrency;

    @ApiModelProperty(value = "未开票金额")
    private BigDecimal unInvoicedAmount;

    @ApiModelProperty(value = "已开票金额")
    private BigDecimal invoicedAmount;


    @ApiModelProperty("发票类型 FmsInvoiceTypeEnum:  1-数电发票，2-数电纸质发票, 3-增值税电子专用发票, 4-增值税电子普通发票, 5-增值税专用发票, 6-增值税普通发票, 7-其他票据")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer billType;

    /**
     * ************************
     * 客户信息
     *****************************/
    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty(value = "客户id")
    private Long originalCustomerId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("客户名称")
    private String customerName;

    /**
     * ************************
     * 开票信息
     *****************************/

    @ApiModelProperty("开票名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String billingName;

    @ApiModelProperty("纳税人识别号")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String taxpayerNo;

    @ApiModelProperty(value = "开户行名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String depositBankName;

    @ApiModelProperty(value = "开户行账号")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String depositBankAccount;

    @ApiModelProperty("开票地址")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String billingAddress;

    @ApiModelProperty(value = "联系电话")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String contactPhone;

    @ApiModelProperty(value = "收票邮箱")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String receiveEmail;

    @ApiModelProperty(value = "收票电话")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String receivePhone;

    @ApiModelProperty("源单id")
    private Long sourceOrderId;

    @ApiModelProperty("源单单号")
    private String sourceOrderCode;

    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("源制单人")
    private String sourceCreateName;

    @ApiModelProperty("备注")
    private String remark;


    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "异常标识（0 正常 1 异常）")
    private Integer isAbnormal;

    @ApiModelProperty(value = "逆向标记（0 正常 1 作废 2关闭）")
    private Integer isCancel;

    @ApiModelProperty(value = "源单是否发生版本变更 0否 1是")
    private Integer isSourceChanged;

    @ApiModelProperty(value = "源单是否发生撤回 0否 1是")
    private Integer isSourceRevoke;

    @ApiModelProperty("订单冻结状态")
    private Boolean orderFreezeStatus;

    @ApiModelProperty(value = "冻结次数")
    private Integer freezeFrequency;

    @ApiModelProperty("开票人id")
    private Long invoiceBy;

    @ApiModelProperty("开票人名称")
    private String invoiceName;

    @ApiModelProperty(value = "乐观锁版本号，新增不传，编辑必须回传")
    @Version
    private Integer version;

}
