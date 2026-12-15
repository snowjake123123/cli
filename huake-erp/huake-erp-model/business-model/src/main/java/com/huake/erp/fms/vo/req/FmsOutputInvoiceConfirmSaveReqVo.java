package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-14
 */
@Data
@ApiModel("确认开票信息请求参数")
public class FmsOutputInvoiceConfirmSaveReqVo implements Serializable {

    @ApiModelProperty("开票信息")
    private FmsOutputInvoiceConfirmInfoDTO base;

    @ApiModelProperty("开票内容：订单卡片列表（页面多个卡片）")
    private List<FmsOutputInvoiceConfirmCardDTO> cardList;

    @ApiModelProperty("发票存根信息")
    private FmsOutputInvoiceConfirmStubDTO invoiceStub;

    @Data
    @ApiModel("确认发票-开票信息")
    public static class FmsOutputInvoiceConfirmInfoDTO {
        @ApiModelProperty("发票类型 0普票 1专票")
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

        @ApiModelProperty("开票时间 yyyy‑MM‑dd")
        private String invoiceDate;
    }

    // ---------------- 内部DTO：开票内容-订单卡片 ----------------
    @Data
    @ApiModel("确认发票-开票内容卡片")
    public static class FmsOutputInvoiceConfirmCardDTO {
        @ApiModelProperty("源销售订单id")
        private Long sourceOrderId;

        @ApiModelProperty("源单编号")
        private String sourceOrderNo;

        @ApiModelProperty("源单类型 12内销 13出口")
        private Integer sourceOrderType;

        @ApiModelProperty("产品明细列表")
        private List<FmsOutputInvoiceConfirmProductDTO> productList;

        @ApiModelProperty("费用明细列表")
        private List<FmsOutputInvoiceConfirmCostDTO> costList;

        @ApiModelProperty("开票明细（右侧开票明细01）")
        private List<FmsOutputInvoiceConfirmItemDTO> invoiceItemList;
    }

    @Data
    @ApiModel("确认发票‑产品明细")
    public static class FmsOutputInvoiceConfirmProductDTO {
        @ApiModelProperty("产品id")
        private Long productId;
        @ApiModelProperty("产品名称")
        private String productName;
        @ApiModelProperty("产品型号")
        private String productModel;
        @ApiModelProperty("规格")
        private String productSpec;
        @ApiModelProperty("单位")
        private String unit;
        @ApiModelProperty("数量")
        private BigDecimal quantity;
        @ApiModelProperty("单价")
        private BigDecimal unitPrice;
        @ApiModelProperty("金额")
        private BigDecimal amount;
    }

    @Data
    @ApiModel("确认发票‑费用明细")
    public static class FmsOutputInvoiceConfirmCostDTO {
        @ApiModelProperty("行号")
        private Integer rowNo;
        @ApiModelProperty("费用名称")
        private String costName;
        @ApiModelProperty("费用金额")
        private BigDecimal costAmount;
    }

    @Data
    @ApiModel("确认发票‑开票明细（右侧表格）")
    public static class FmsOutputInvoiceConfirmItemDTO {
        @ApiModelProperty("项目名称")
        private String itemName;
        @ApiModelProperty("单位")
        private String unit;
        @ApiModelProperty("数量")
        private BigDecimal quantity;
        @ApiModelProperty("单价")
        private BigDecimal unitPrice;
        @ApiModelProperty("税率")
        private BigDecimal taxRate;
        @ApiModelProperty("税额")
        private BigDecimal taxAmount;
        @ApiModelProperty("金额")
        private BigDecimal itemAmount;
    }

    @Data
    @ApiModel("确认发票‑发票存根")
    public static class FmsOutputInvoiceConfirmStubDTO {
        @ApiModelProperty("发票存根id")
        private Long invoiceStubId;

        @ApiModelProperty("本次核销金额")
        private BigDecimal writeOffAmount;

        @ApiModelProperty("备注")
        private String remarks;
    }

}
