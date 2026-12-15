package com.huake.erp.fms.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-27
 */
@Getter
@Setter
public class FmsInputRelCardAddVo {

    /** ========== 页面来源单据头部信息 ========== */
    @ApiModelProperty("关联订单单据id")
    @NotNull(message = "{NotNull.FmsInputRelCardAddVo.relOrderId}")
    private Long relOrderId;

    @ApiModelProperty("关联订单单据类型（BizSourceBillTypeEnum），未传时取开票信息上的单据类型")
    private Integer relOrderType;

    @ApiModelProperty("关联订单单据编号")
    private String relOrderCode;

    @ApiModelProperty("关联订单版本")
    private Integer relOrderVersion;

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

    @ApiModelProperty(value = "费用并入产品（0‑否 1‑是）")
    private Integer feeMergeProduct;

    @ApiModelProperty(value = "分摊规则（1‑按数量比例 2‑按金额比例）")
    private Integer allocationRule;


    /** ========== 产品明细表格 ========== */
    @ApiModelProperty("产品明细列表")
    private List<FmsInputRelCardProductAddVo> productItemList;

    /** ========== 费用明细表格 ========== */
    @ApiModelProperty("费用明细列表")
    private List<FmsInputRelCardCostAddVo> sourceFeeList;

    /** ========== 多个开票明细Tab（原型：开票明细01、开票明细02） ========== */
    @ApiModelProperty("开票卡片Tab集合")
    private List<FmsInputInvoiceCardAddVo> invoiceCardList;


    // --------------------------内部静态VO--------------------------

    /**
     * 卡片产品行VO
     */
    @Getter
    @Setter
    @ApiModel("源单卡片‑产品明细")
    public static class FmsInputRelCardProductAddVo implements Serializable {

        @ApiModelProperty(value = "产品id")
        @TableField("pd_id")
        private Long pdId;

        @ApiModelProperty(value = "产品编码")
        @TableField("pd_code")
        private String pdCode;

        @ApiModelProperty(value = "产品中文名称")
        @TableField("pd_cn_name")
        private String pdCnName;

        @ApiModelProperty(value = "产品英文名称")
        @TableField("pd_en_name")
        private String pdEnName;

        @ApiModelProperty(value = "产品中文规格")
        @TableField("specs_cn_name")
        private String specsCnName;

        @ApiModelProperty(value = "产品英文规格")
        @TableField("specs_en_name")
        private String specsEnName;

        @ApiModelProperty(value = "产品中文型号")
        @TableField("pd_cn_model")
        private String pdCnModel;

        @ApiModelProperty(value = "产品英文型号")
        @TableField("pd_en_model")
        private String pdEnModel;

        @ApiModelProperty(value = "产品单位名称")
        @TableField("meter_unit_name")
        private String meterUnitName;

        @ApiModelProperty(value = "产品单位符号")
        @TableField("meter_unit_symbol")
        private String meterUnitSymbol;

        @ApiModelProperty(value = "标品数量")
        @TableField("standard_count")
        private BigDecimal standardCount;

        @ApiModelProperty(value = "赠品数量")
        @TableField("giveaway_count")
        private BigDecimal giveawayCount;

        @ApiModelProperty(value = "产品单价")
        @TableField("pd_unit_price")
        private BigDecimal pdUnitPrice;

        @ApiModelProperty(value = "产品金额")
        @TableField("pd_amount")
        private BigDecimal pdAmount;

        @ApiModelProperty(value = "产品本位币金额")
        @TableField("pd_base_currency_amount")
        private BigDecimal pdBaseCurrencyAmount;
        @ApiModelProperty(value = "产品本位币单价")
        private BigDecimal pdBaseCurrencyUnitAmount;

        @ApiModelProperty(value = "分摊费用金额")
        @TableField("allocated_fee")
        private BigDecimal allocatedFee;

        @ApiModelProperty(value = "分摊后总金额")
        @TableField("allocated_fee_price_tax")
        private BigDecimal allocatedFeePriceTax;

        @ApiModelProperty(value = "入库数量")
        @TableField("inbound_quantity")
        private BigDecimal inboundQuantity;

        @ApiModelProperty(value = "入库金额")
        @TableField("inbound_amount")
        private BigDecimal inboundAmount;

        @ApiModelProperty(value = "排序")
        @TableField("sort")
        private Integer sort;

    }

    /**
     * 卡片费用行VO
     */
    @Getter
    @Setter
    @ApiModel("源单卡片‑费用明细")
    public static class FmsInputRelCardCostAddVo implements Serializable {

        @ApiModelProperty(value = "费用id")
        @TableField("cost_id")
        private Long costId;

        @ApiModelProperty(value = "费用名称")
        @TableField("cost_name")
        private String costName;

        @ApiModelProperty(value = "费用英文名称")
        @TableField("cost_en_name")
        private String costEnName;

        @ApiModelProperty(value = "费用金额")
        @TableField("cost_amount")
        private BigDecimal costAmount;

        @ApiModelProperty(value = "币种id")
        @TableField("currency_id")
        private Long currencyId;

        @ApiModelProperty(value = "币种名称")
        @TableField("currency_name")
        private String currencyName;

        @ApiModelProperty(value = "费用本位币金额")
        @TableField("cost_base_currency_amount")
        private BigDecimal costBaseCurrencyAmount;

        @ApiModelProperty(value = "排序")
        @TableField("sort")
        private Integer sort;
    }

    /**
     * 开票卡片Tab VO（对应原型：开票明细01 / 02）
     */
    @Getter
    @Setter
    @ApiModel("开票明细卡片Tab")
    public static class FmsInputInvoiceCardAddVo implements Serializable {

        @ApiModelProperty(value = "空行数量")
        private Integer emptySize;

        @ApiModelProperty("金额合计")
        private BigDecimal totalAmount;

        @ApiModelProperty("税额合计")
        private BigDecimal totalTaxAmount;

        @ApiModelProperty("价税合计")
        private BigDecimal totalPriceTaxAmount;

        @ApiModelProperty(value = "排序")
        private Integer sort;

        @ApiModelProperty("开票明细行列表")
        private List<FmsInputInvoiceCardDetailAddVo> invoiceItemDetailList;
    }

    /**
     * 开票明细行VO
     */
    @Getter
    @Setter
    @ApiModel("开票明细行")
    public static class FmsInputInvoiceCardDetailAddVo implements Serializable {

        @ApiModelProperty(value = "开票项目名称")
        private String invoiceItemName;

        @ApiModelProperty(value = "开票单位")
        private String invoiceUnit;

        @ApiModelProperty(value = "开票数量")
        private BigDecimal invoiceCount;

        @ApiModelProperty(value = "开票单价")
        private BigDecimal invoiceUnitPrice;

        @ApiModelProperty("单价是否手动修改")
        private Integer isManualPrice;

        @ApiModelProperty(value = "开票单价")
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
