package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-04-21
 */
@Data
@ApiModel(value = "BizSalesReconciliationStatisticsRespVo", description = "销售对账统计返回参数")
public class BizSalesReconciliationStatisticsRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8989314098261245676L;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty(value = "单据id")
    private Long orderId;

    @ApiModelProperty(value = "单据编号")
    private String orderCode;

    @ApiModelProperty(value = "单据类型")
    private Integer orderType;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "单据状态", notes = "1未完成 2执行中 3已完成 4已关闭 5已作废")
    private Integer orderStatus;

    @ApiModelProperty(value = "币别")
    private String currencyType;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty(value = "订单本位币金额")
    private BigDecimal baseCurrencyTotalOrderAmount;

    @ApiModelProperty(value = "制单人名称")
    private String preparedName;

    @ApiModelProperty(value = "销售部门")
    private String saleDepartment;

    @ApiModelProperty(value = "收款状态: 0 未收款 1 部分收款 2 已收款")
    private Integer receiptStatus;

    @ApiModelProperty(value = "出运状态 0 未出运 1 部分出运  2 已出运")
    private Integer shipmentStatus;

    @ApiModelProperty(value = "开票状态  0 未开票 1 部分开票 2 已开票")
    private Integer invoicedStatus;

    @ApiModelProperty(value = "已收款金额")
    private BigDecimal receivedAmount;

    @ApiModelProperty(value = "已收款金额币别")
    private String receivedAmountCurrencyType;

    @ApiModelProperty(value = "待收款金额")
    private BigDecimal unReceivedAmount;

    @ApiModelProperty(value = "待收款金额币别")
    private String unReceivedAmountCurrencyType;

    @ApiModelProperty(value = "出库销售金额")
    private BigDecimal outboundTotalAmount;

    @ApiModelProperty(value = "出库销售金额币别")
    private String outboundTotalAmountCurrencyType;

    @ApiModelProperty(value = "已开票金额")
    private BigDecimal writtenOffAmount;

    @ApiModelProperty(value = "已开票金额币别")
    private String writtenOffAmountCurrencyType;

    @ApiModelProperty(value = "待开票金额")
    private BigDecimal unWrittenOffAmount;

    @ApiModelProperty(value = "待开票金额币别")
    private String unWrittenOffAmountCurrencyType;

    @ApiModelProperty(value = "销售订单提交日期")
    private Date submitDate;

}
