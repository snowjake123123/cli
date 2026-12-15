package com.huake.erp.business.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2024-10-30
 */

@Getter
@Setter
@ToString
@ApiModel("销售订单利润报表统计列表反参")
public class BizSaleProfitStatisticSaleInfoResp {

    @ApiModelProperty(value = "销售订单号")
    private Long salesOrderId;

    @ApiModelProperty(value = "销售订单号")
    private String salesOrderCode;

    @ApiModelProperty(value = "销售订单单据日期")
    private Date salesOrderDate;

    @ApiModelProperty(value = "订单类型")
    private Integer orderType;

    @ApiModelProperty(value = "币别")
    private String currencyType;

    @ApiModelProperty(value = "产品金额")
    private BigDecimal productAmount;

    @ApiModelProperty(value = "费用金额")
    private BigDecimal feeAmount;

    @ApiModelProperty(value = "销售额")
    private BigDecimal salesVolume;

    @ApiModelProperty(value = "销售订单提交日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    @ApiModelProperty(value = "所属部门")
    private String department;

    @ApiModelProperty(value = "销售制单人Id")
    private Long salesCreatorId;

    @ApiModelProperty(value = "销售制单人")
    private String salesCreatorName;

    @ApiModelProperty(value = "销售对应本位币金额")
    private BigDecimal actualProductCurrencyAmount;

    @ApiModelProperty(value = "销售对应本位币金额")
    private BigDecimal actualFeeCurrencyAmount;

    @ApiModelProperty(value = "销售对应本位币金额")
    private BigDecimal actualStandardCurrencyAmount;

    @ApiModelProperty("出运状态  0 未出运 1 部分出运  2 已出运")
    private Integer shipmentStatus;

    @ApiModelProperty("收款状态  0 未收款 1 部分收款 2 已收款")
    private Integer receiptStatus;

    @ApiModelProperty("付款状态  0 未付款 1 部分付款 2 已付款")
    private Integer paymentStatus;


}
