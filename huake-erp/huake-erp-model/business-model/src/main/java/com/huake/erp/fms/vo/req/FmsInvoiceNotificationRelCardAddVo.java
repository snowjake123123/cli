package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 开票通知单-开票内容块保存入参（对应原型每个"开票内容"卡片：关联单据+源单卡片+产品/费用+开票明细）
 *
 * @author jiangzc
 * @since 2026-08-30
 */
@Getter
@Setter
@ApiModel("开票通知单-开票内容块保存入参")
public class FmsInvoiceNotificationRelCardAddVo {

    /** ========== 页面来源单据头部信息 ========== */

    @ApiModelProperty("源单id")
    @NotNull(message = "{NotNull.FmsInvoiceNotificationRelCardAddVo.sourceOrderId}")
    private Long sourceOrderId;

    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("采购订单类型")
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

    @ApiModelProperty("订单本位币金额")
    private BigDecimal totalOrderBaseCurrencyAmount;

    @ApiModelProperty("订单币别")
    private String currencyType;

    @ApiModelProperty("本位币别")
    private String baseCurrency;

    @ApiModelProperty("申请开票金额")
    private BigDecimal applyInvoiceAmount;

    @ApiModelProperty("费用并入产品（0-否 1-是）")
    private Integer feeMergeProduct;

    @ApiModelProperty("分摊规则（1-按数量比例 2-按金额比例）")
    private Integer allocationRule;

    @ApiModelProperty("是否作废/关闭（0正常，1已作废，2关闭）")
    private Integer isCancel = 0;

    @ApiModelProperty(value = "源单是否发生版本变更 0否 1是")
    private Integer isSourceChanged = 0;

    @ApiModelProperty(value = "源单是否发生撤回 0否 1是")
    private Integer isSourceRevoke = 0;

    /** ========== 产品明细表格 ========== */
    @ApiModelProperty("产品明细列表")
    private List<RelCardProductAddVo> productAddVos;

    /** ========== 费用明细表格 ========== */
    @ApiModelProperty("费用明细列表")
    private List<RelCardCostAddVo> costAddVos;

    /** ========== 多个开票明细Tab（原型：开票明细01、开票明细02） ========== */
    @ApiModelProperty("开票明细卡片集合")
    private List<InvoiceCardAddVo> invoiceCardAddVos;


    // --------------------------内部静态VO--------------------------

    /**
     * 卡片产品行VO
     */
    @Getter
    @Setter
    @ApiModel("开票通知单-卡片产品明细行")
    public static class RelCardProductAddVo implements Serializable {

        @ApiModelProperty(value = "产品id")
        private Long productId;

        @ApiModelProperty(value = "产品编码")
        private String pdCode;

        @ApiModelProperty(value = "产品中文名称")
        private String pdCnName;

        @ApiModelProperty(value = "产品英文名称")
        private String pdEnName;

        @ApiModelProperty(value = "产品中文规格")
        private String specsCnName;

        @ApiModelProperty(value = "产品英文规格")
        private String specsEnName;

        @ApiModelProperty(value = "产品中文型号")
        private String pdCnModel;

        @ApiModelProperty(value = "产品英文型号")
        private String pdEnModel;

        @ApiModelProperty(value = "产品单位名称")
        private String meterUnitName;

        @ApiModelProperty(value = "产品单位符号")
        private String meterUnitSymbol;

        @ApiModelProperty(value = "标品数量")
        private BigDecimal standardCount;

        @ApiModelProperty(value = "赠品数量")
        private BigDecimal giveawayCount;

        @ApiModelProperty(value = "产品单价")
        private BigDecimal pdUnitPrice;

        @ApiModelProperty(value = "产品金额")
        private BigDecimal pdAmount;

        @ApiModelProperty(value = "产品本位币金额")
        private BigDecimal pdBaseCurrencyAmount;

        @ApiModelProperty(value = "产品本位币单价")
        private BigDecimal pdBaseCurrencyUnitAmount;

        @ApiModelProperty(value = "分摊费用金额")
        private BigDecimal allocatedFee;

        @ApiModelProperty(value = "分摊后总金额")
        private BigDecimal allocatedFeePriceTax;

        @ApiModelProperty(value = "入库数量")
        private BigDecimal inboundQuantity;

        @ApiModelProperty(value = "入库金额")
        private BigDecimal inboundAmount;

        @ApiModelProperty(value = "排序")
        private Integer sort;
    }

    /**
     * 卡片费用行VO
     */
    @Getter
    @Setter
    @ApiModel("开票通知单-卡片费用明细行")
    public static class RelCardCostAddVo implements Serializable {

        @ApiModelProperty(value = "费用id")
        private Long costId;

        @ApiModelProperty(value = "费用名称")
        private String costName;

        @ApiModelProperty(value = "费用英文名称")
        private String costEnName;

        @ApiModelProperty(value = "费用金额")
        private BigDecimal costAmount;

        @ApiModelProperty(value = "币种id")
        private Long currencyId;

        @ApiModelProperty(value = "币种名称")
        private String currencyName;

        @ApiModelProperty(value = "费用本位币金额")
        private BigDecimal costBaseCurrencyAmount;

        @ApiModelProperty(value = "排序")
        private Integer sort;
    }

    /**
     * 开票明细卡片VO（开票明细01/02）
     */
    @Getter
    @Setter
    @ApiModel("开票通知单-开票明细卡片")
    public static class InvoiceCardAddVo implements Serializable {

        @ApiModelProperty(value = "空行数量")
        private Integer emptySize;

        @ApiModelProperty(value = "金额合计")
        private BigDecimal totalAmount;

        @ApiModelProperty(value = "税额合计")
        private BigDecimal totalTaxAmount;

        @ApiModelProperty(value = "价税合计")
        private BigDecimal totalPriceTaxAmount;

        @ApiModelProperty(value = "排序")
        private Integer sort;

        @ApiModelProperty(value = "开票明细行集合")
        private List<InvoiceCardDetailAddVo> detailAddVos;
    }

    /**
     * 开票明细行VO（项目名称/单位/数量/单价/税率/税额/金额）
     */
    @Getter
    @Setter
    @ApiModel("开票通知单-开票明细行")
    public static class InvoiceCardDetailAddVo implements Serializable {

        @ApiModelProperty(value = "开票项目名称")
        private String invoiceItemName;

        @ApiModelProperty(value = "开票单位")
        private String invoiceUnit;

        @ApiModelProperty(value = "开票数量")
        private BigDecimal invoiceCount;

        @ApiModelProperty(value = "开票单价")
        private BigDecimal invoiceUnitPrice;

        @ApiModelProperty(value = "单价是否手动修改")
        private Integer isManualPrice;

        @ApiModelProperty(value = "开票单价（第二口径）")
        private BigDecimal invoiceUnitPricePointTwo;

        @ApiModelProperty(value = "税率id")
        private Long baseDataId;

        @ApiModelProperty(value = "税率")
        private BigDecimal taxRate;

        @ApiModelProperty(value = "税率名称")
        private String taxRateCnName;

        @ApiModelProperty(value = "税额")
        private BigDecimal taxAmount;

        @ApiModelProperty(value = "价税合计")
        private BigDecimal totalPriceTax;

        @ApiModelProperty(value = "不含税金额")
        private BigDecimal totalAmount;

        @ApiModelProperty(value = "排序")
        private Integer sort;
    }
}
