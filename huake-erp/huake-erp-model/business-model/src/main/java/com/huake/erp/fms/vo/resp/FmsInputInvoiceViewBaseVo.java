package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 进项发票-基本信息
 *
 * @author jiangzc
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("进项发票-基本信息")
public class FmsInputInvoiceViewBaseVo implements Serializable {

    @ApiModelProperty("主键id")
    private Long invoiceId;

    @ApiModelProperty("单据编号(预留，暂时不适用)")
    private String invoiceCode;

    @ApiModelProperty("关联订单单据id")
    private Long relOrderId;

    @ApiModelProperty("关联订单单据编号")
    private String relOrderCode;

    @ApiModelProperty("关联订单单据类型 采购订单/委外订单/物流结算单/付款申请单/费用报销单/差旅报销单")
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

    @ApiModelProperty("本位币金额")
    private BigDecimal relBaseCurrencyAmount;

    @ApiModelProperty("本位币别")
    private String relBaseCurrency;

    @ApiModelProperty("未收票金额")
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

    @ApiModelProperty("发票类型 0增值税普通发票 1增值税专用发票")
    private Integer billType;

    @ApiModelProperty("开票名称")
    private String billingName;

    @ApiModelProperty("纳税人识别号")
    private String taxpayerNo;

    @ApiModelProperty("开户行名称")
    private String depositBankName;

    @ApiModelProperty("开户行账号")
    private String depositBankAccount;

    @ApiModelProperty("开票地址")
    private String billingAddress;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("收票邮箱")
    private String receiveEmail;

    @ApiModelProperty("收票电话")
    private String receivePhone;

    @ApiModelProperty("单据来源： 生成/新增")
    private Integer source;

    @ApiModelProperty("异常标识（0 正常 1 异常）")
    private Integer isAbnormal;

    @ApiModelProperty("逆向标记（0 正常 1 作废 2关闭）")
    private Integer isCancel;

    @ApiModelProperty(value = "源单是否发生版本变更 0否 1是")
    private Integer isSourceChanged;

    @ApiModelProperty(value = "源单是否发生撤回 0否 1是")
    private Integer isSourceRevoke;

    @ApiModelProperty("订单冻结状态")
    private Boolean orderFreezeStatus;

    @ApiModelProperty(value = "乐观锁版本号，新增不传，编辑必须回传")
    private Integer version;

    @ApiModelProperty("制单人名称")
    private String createName;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("单据日期(暂无数据来源，预留)")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据状态(暂无数据来源，预留)")
    private Integer billStatus;

    @ApiModelProperty("收票状态：1 未收票 2 部分收票 3 已收票")
    private Integer invoiceStatus;

}
