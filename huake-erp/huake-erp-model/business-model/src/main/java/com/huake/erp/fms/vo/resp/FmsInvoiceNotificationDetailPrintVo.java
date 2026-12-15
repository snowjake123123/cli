package com.huake.erp.fms.vo.resp;

import com.huake.erp.model.base.model.PrintModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 开票通知单打印
 * <p>打印字段与既有打印模板占位符保持一致：
 * 基础信息使用 base（bankDeposit=开户行、bankAccountNo=开户行账号、totalPriceTax=价税合计），
 * 明细使用 productList（orderCode=采购订单号、factoryNum=厂家单号、pdCnName=开票品名、
 * specsCnName=规格、pdCnModel=型号、unitPrice=开票单价、invoiceNum=开票数量、meterUnitName=开票单位、priceTax=价税合计）。
 *
 * @author jiangzc
 * @since 2026-09-05
 */
@Data
@ApiModel("开票通知单打印")
public class FmsInvoiceNotificationDetailPrintVo extends PrintModel {

    @ApiModelProperty("开票抬头-基础信息")
    private InvoiceNoticeBaseVo base;

    @ApiModelProperty("开票明细列表")
    private List<InvoiceNoticeItemVo> invoiceItemList;

    @ApiModelProperty("产品信息列表")
    private List<InvoiceNoticeProductVo> productList;

    @Getter
    @Setter
    public static class InvoiceNoticeBaseVo {
        @ApiModelProperty("开票名称")
        private String companyName;

        @ApiModelProperty("纳税人识别号")
        private String taxNo;

        @ApiModelProperty("开户行")
        private String bankDeposit;

        @ApiModelProperty("银行账号")
        private String bankAccountNo;

        @ApiModelProperty("开票地址")
        private String address;

        @ApiModelProperty("电话")
        private String phone;

        @ApiModelProperty("价税合计")
        private BigDecimal totalPriceTax;

        @ApiModelProperty("备注")
        private String remark;
    }

    @Getter
    @Setter
    public static class InvoiceNoticeItemVo {

        @ApiModelProperty("采购订单号")
        private String orderCode;

        @ApiModelProperty("厂家单号")
        private String factoryNum;

        @ApiModelProperty("开票品名")
        private String invoiceItemName;

        @ApiModelProperty("产品规格")
        private String specsCnName;

        @ApiModelProperty("产品型号")
        private String pdCnModel;

        @ApiModelProperty("开票单价")
        private BigDecimal invoiceUnitPrice;

        @ApiModelProperty("开票数量")
        private BigDecimal invoiceNum;

        @ApiModelProperty("开票单位")
        private String meterUnitName;

        @ApiModelProperty("税率名称（如 13%）")
        private String taxRateCnName;

        @ApiModelProperty("税额")
        private BigDecimal taxAmount;

        @ApiModelProperty("金额（不含税）")
        private BigDecimal totalPriceTax;

        @ApiModelProperty("价税合计 = 不含税金额 + 税额")
        private BigDecimal priceTax;

    }

    @Getter
    @Setter
    public static class InvoiceNoticeProductVo {

        @ApiModelProperty(value = "源单据编号（销售订单号），冗余自所属开票内容卡片，供打印模板逐行展示")
        private String sourceOrderNo;

        @ApiModelProperty(value = "源单据本位币金额，冗余自所属开票内容卡片，供打印模板逐行展示")
        private BigDecimal sourceOrderBaseAmount;

        @ApiModelProperty(value = "源单据申请开票金额，冗余自所属开票内容卡片，供打印模板逐行展示")
        private BigDecimal sourceOrderApplyAmount;

        @ApiModelProperty(value = "产品编号")
        private String pdCode;

        @ApiModelProperty(value = "产品名称")
        private String pdCnName;

        @ApiModelProperty(value = "产品名称")
        private String pdEnName;

        @ApiModelProperty(value = "产品型号")
        private String pdCnModel;

        @ApiModelProperty(value = "产品型号")
        private String pdEnModel;

        @ApiModelProperty(value = "产品规格")
        private String specsCnName;

        @ApiModelProperty(value = "产品规格")
        private String specsEnName;

        @ApiModelProperty(value = "单位名称")
        private String meterUnitName;

        @ApiModelProperty(value = "单位符号")
        private String meterUnitSymbol;

        @ApiModelProperty(value = "标品数量")
        private BigDecimal standardCount;

        @ApiModelProperty(value = "赠品数量")
        private BigDecimal giveawayCount;

        @ApiModelProperty(value = "产品数量")
        private BigDecimal pdCount;

        @ApiModelProperty(value = "产品单价")
        private BigDecimal pdUnitPrice;

        @ApiModelProperty(value = "产品金额")
        private BigDecimal pdAmount;

        @ApiModelProperty(value = "本位币金额")
        private BigDecimal pdBaseCurrencyAmount;
    }
}
