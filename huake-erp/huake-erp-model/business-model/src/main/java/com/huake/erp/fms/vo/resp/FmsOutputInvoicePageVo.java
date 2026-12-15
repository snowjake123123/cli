package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 销项发票分页查询反参
 *
 * @author jiangzc
 * @since 2023-06-16
 */
@Setter
@Getter
@ToString
@ApiModel("销项发票分页列表行VO")
public class FmsOutputInvoicePageVo implements Serializable {

    @ApiModelProperty("主键id")
    private Long invoiceId;

    @ApiModelProperty(value = "是否加急：0普通 1加急")
    private Integer isUrgent;

    @ApiModelProperty(value = "异常标识（0 正常 1 异常）")
    private Integer isAbnormal;

    @ApiModelProperty("单据编号（销售订单编号，高亮跳转）")
    private String saleOrderCode;

    @ApiModelProperty("单据日期（销售订单单据日期）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date saleOrderDate;

    @ApiModelProperty("单据类型编码：12内销订单，13出口订单")
    private Integer saleOrderType;

    @ApiModelProperty("单据状态")
    private Integer saleOrderStatus;

    @ApiModelProperty("制单人ID")
    private Long saleOrderCreateBy;

    @ApiModelProperty("制单人名称")
    private String saleOrderCreateName;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("订单金额（销售订单）")
    private BigDecimal orderAmount;

    @ApiModelProperty("订单币别")
    private String orderCurrency;

    @ApiModelProperty("本位币金额（销售订单本位币金额）")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("本位币别")
    private String baseCurrency;

    @ApiModelProperty("收款状态")
    private Integer receiveStatus;

    @ApiModelProperty("开票人")
    private String invoiceName;

    @ApiModelProperty("已收款金额（收款认领单已完成：收汇手续费+收汇金额合计）")
    private BigDecimal receivedAmount;

    @ApiModelProperty("未收款金额 = 订单金额 - 已收款金额")
    private BigDecimal unreceivedAmount;

    @ApiModelProperty("开票状态编码：0未开票 1部分开票 2全部开票")
    private Integer invoiceStatus;

    @ApiModelProperty("已开票金额合计（核销明细正负合计）")
    private BigDecimal invoicedAmount;

    @ApiModelProperty("未开票金额 = 本位币金额 - 已开票金额")
    private BigDecimal unInvoicedAmount;

    @ApiModelProperty("开票申请单号，多个以英文逗号隔开，支持跳转详情")
    private List<ApplicationOrderInfo> invoicingApplicationList;

    @Getter
    @Setter

    public static class ApplicationOrderInfo {

        @ApiModelProperty("开票申请单ID")
        private Long invoicingApplicationId;

        @ApiModelProperty("开票申请单编号")
        private String invoicingApplicationCode;
    }
}
