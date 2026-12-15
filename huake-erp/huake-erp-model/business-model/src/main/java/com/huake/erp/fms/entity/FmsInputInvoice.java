package com.huake.erp.fms.entity;

import java.util.Date;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-08-27
 */

@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "fms_input_invoice")
@ApiModel(value = "FmsInputInvoice", description = "进项发票-实体类")
public class FmsInputInvoice extends BaseModel {


    @TableId(value = "invoice_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long invoiceId;

    @ApiModelProperty("单据编号(预留，暂时不适用)")
    private String invoiceCode;

    /**
     * ************************
     * 关联订单信息
     *****************************/

    @ApiModelProperty("关联订单单据id")
    private Long relOrderId;

    @ApiModelProperty("关联订单单据编号")
    private String relOrderCode;

    @ApiModelProperty("关联订单单据类型 采购订单/物流结算单/付款申请单/费用报销单/差旅报销单")
    private Integer relOrderType;

    @ApiModelProperty("关联订单版本")
    private Integer relOrderVersion;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty("原币兑组织本位币的提交汇率")
    private BigDecimal relSubmitDateRate;

    @ApiModelProperty("关联订单制单人id")
    private Long relOrderCreateBy;

    @ApiModelProperty("关联订单制单人")
    private String relOrderCreateName;

    @ApiModelProperty("订单金额")
    private BigDecimal relOrderAmount;

    @ApiModelProperty("订单币别")
    private String relOrderCurrency;

    @ApiModelProperty(value = "本位币金额")
    private BigDecimal relBaseCurrencyAmount;

    @ApiModelProperty(value = "本位币别")
    private String relBaseCurrency;

    @ApiModelProperty("未开票金额")
    private BigDecimal unInvoicedAmount;

    @ApiModelProperty("已收票金额")
    private BigDecimal invoicedAmount;


    @ApiModelProperty("业务伙伴(伙伴ID)")
    private Long businessPartnerId;

    @ApiModelProperty("业务伙伴(伙伴名称)")
    private String businessPartnerName;

    @ApiModelProperty("业务伙伴(伙伴编码)")
    private String businessPartnerCode;

    @ApiModelProperty("业务伙伴类型：FmsInvoiceBusinessPartnerEnum：1 供货商，2 承运商，3 收款账户名，4 制单人，5 无")
    private Integer businessPartnerType;

    @ApiModelProperty("单据通用备注")
    private String remark;

    /**
     * ************************
     * 开票信息
     *****************************/


    @ApiModelProperty("发票类型 FmsInvoiceTypeEnum:  1-数电发票，2-数电纸质发票, 3-增值税电子专用发票, 4-增值税电子普通发票, 5-增值税专用发票, 6-增值税普通发票, 7-其他票据")
    private Integer billType;

    @ApiModelProperty("开票名称")
    private String billingName;

    @ApiModelProperty("纳税人识别号")
    private String taxpayerNo;

    @ApiModelProperty(value = "开户行名称")
    private String depositBankName;

    @ApiModelProperty(value = "开户行账号")
    private String depositBankAccount;

    @ApiModelProperty("开票地址")
    private String billingAddress;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("收票邮箱")
    private String receiveEmail;

    @ApiModelProperty("收票电话")
    private String receivePhone;

    @ApiModelProperty("单据来源： 0 新增 1 生成")
    private Integer source;

    @ApiModelProperty("单据日期")
    private Date billDate;

    @ApiModelProperty("单据状态: 1 未完成 2 执行中 3 已完成")
    private Integer billStatus;

    @ApiModelProperty(value = "生成来源源单id")
    private Long sourceOrderId;

    @ApiModelProperty(value = "生成来源源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "生成来源源单编号")
    private String sourceOrderCode;

    @ApiModelProperty("制单人名称")
    private String createName;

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

    @ApiModelProperty("收票人id")
    private Long receiverId;

    @ApiModelProperty("收票人")
    private String receiverName;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "乐观锁版本号，新增不传，编辑必须回传")
    @Version
    private Integer version;



}
