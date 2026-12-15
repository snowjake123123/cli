package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-29
 */
@Data
@ApiModel(value = "FmsInputInvoiceRelCardEditVo", description = "进项发票-开票内容(编辑)")
public class FmsInputInvoiceRelCardEditVo implements Serializable {

    @ApiModelProperty(value = "主键ID")
    private Long id;

    @ApiModelProperty(value = "进项发票主表ID")
    private Long inputInvoiceId;

    @ApiModelProperty(value = "源单Id（关联订单id）")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单编号（关联订单编号）")
    private String sourceOrderNo;

    @ApiModelProperty(value = "源单类型（采购订单/物流结算单/付款申请单/费用报销单等）")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "关联订单版本")
    private Integer sourceOrderVersion;

    @ApiModelProperty(value = "关联提交时汇率")
    private BigDecimal submitRate;

    @ApiModelProperty("订单金额")
    private BigDecimal relOrderAmount;

    @ApiModelProperty("订单币别")
    private String relOrderCurrency;

    @ApiModelProperty(value = "订单本位币金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty(value = "本位币别")
    private String baseCurrency;

    @ApiModelProperty(value = "未收票金额")
    private BigDecimal unInvoicedAmount;

    @ApiModelProperty(value = "本次收票金额")
    private BigDecimal invoicedAmount;

    @ApiModelProperty(value = "异常标识（0 正常 1 异常）")
    private Integer isAbnormal;

    @ApiModelProperty(value = "逆向标记（0 正常 1 作废 2关闭）")
    private Integer isCancel;

    @ApiModelProperty(value = "源单是否发生版本变更 0否 1是")
    private Integer isSourceChanged;

    @ApiModelProperty(value = "源单是否发生撤回 0否 1是")
    private Integer isSourceRevoke;

    @ApiModelProperty(value = "是否冻结 0否 1是；冻结后该卡片不允许继续收票操作")
    private Integer isFreeze;

    @ApiModelProperty(value = "冻结次数")
    private Integer freezeFrequency;

    @ApiModelProperty(value = "进项发票版本")
    private Integer version;

    @ApiModelProperty(value = "费用并入产品（0‑否 1‑是）")
    private Integer feeMergeProduct;

    @ApiModelProperty(value = "分摊规则（1‑按数量比例 2‑按金额比例）")
    private Integer allocationRule;

    @ApiModelProperty(value = "排序")
    private Integer sort;

    @ApiModelProperty("是否报关 0 否 1 是")
    private Boolean isDeclareCustoms;

    @ApiModelProperty(value = "产品信息列表")
    private List<FmsInputInvoiceProductVo> productItemList = new ArrayList<>();

    @ApiModelProperty(value = "费用信息列表")
    private List<FmsInputInvoiceCostVo> sourceFeeList = new ArrayList<>();

    @ApiModelProperty(value = "开票明细卡片列表，一个卡片下包含多条开票明细细节")
    private List<FmsInputInvoiceInvoiceCardVo> invoiceCardList = new ArrayList<>();

    @ApiModelProperty("付款记录列表")
    private List<FmsInputInvoicePaymentRecordVo> paymentRecordList = new ArrayList<>();
}
