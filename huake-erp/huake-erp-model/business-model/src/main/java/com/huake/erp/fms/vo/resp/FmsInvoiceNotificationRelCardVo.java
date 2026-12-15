package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 开票通知单-开票内容
 *
 * @author jiangzc
 * @since 2026-09-05
 */
@Data
@ApiModel(value = "FmsInvoiceNotificationRelCardVo", description = "开票通知单-开票内容")
public class FmsInvoiceNotificationRelCardVo implements Serializable {

    private static final long serialVersionUID = -20484939104278656L;

    @ApiModelProperty("开票通知单开票内容卡片id")
    private Long id;

    @ApiModelProperty("开票通知单id")
    private Long invoiceNotificationId;

    @ApiModelProperty("源单id（关联订单id）")
    private Long sourceOrderId;

    @ApiModelProperty("源单编号（关联订单编号）")
    private String sourceOrderCode;

    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("采购类型名称")
    private String purchaseTypeName;

    @ApiModelProperty("源制单人id")
    private Long sourceCreateBy;

    @ApiModelProperty("源制单人")
    private String sourceCreateName;

    @ApiModelProperty("厂家单号")
    private String manufacturerNum;

    @ApiModelProperty("供货商id")
    private Long supplierId;

    @ApiModelProperty("供货商编码")
    private String supplierCode;

    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("订单币别")
    private String currencyType;

    @ApiModelProperty("订单本位币金额")
    private BigDecimal totalOrderBaseCurrencyAmount;

    @ApiModelProperty("本位币别")
    private String baseCurrency;

    @ApiModelProperty("申请开票金额")
    private BigDecimal applyInvoiceAmount;

    @ApiModelProperty("是否作废/关闭，0正常，1已作废，2关闭")
    private Integer isCancel;

    @ApiModelProperty(value = "源单是否发生版本变更 0否 1是")
    private Integer isSourceChanged;

    @ApiModelProperty(value = "源单是否发生撤回 0否 1是")
    private Integer isSourceRevoke;

    @ApiModelProperty("费用并入产品（0‑否 1‑是）")
    private Integer feeMergeProduct;

    @ApiModelProperty("分摊规则（1‑按数量比例 2‑按金额比例）")
    private Integer allocationRule;

    @ApiModelProperty("是否报关 0 否 1 是")
    private Boolean isDeclareCustoms;

    @ApiModelProperty("产品信息列表")
    private List<FmsInvoiceNotificationProductVo> productList = new ArrayList<>();

    @ApiModelProperty("费用信息列表")
    private List<FmsInvoiceNotificationCostVo> costList = new ArrayList<>();

    @ApiModelProperty("开票明细卡片列表，一个卡片下包含多条开票明细细节")
    private List<FmsInvoiceNotificationInvoiceCardVo> invoiceCardList = new ArrayList<>();
}
