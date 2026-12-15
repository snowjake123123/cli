package com.huake.erp.business.vo.resp.report;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-01-21
 */

@Getter
@Setter
@ToString
@ApiModel("销售订单利润报表统计导出对象")
public class BizSaleProfitStatisticExportVo {

    @ApiModelProperty(value = "销售订单号")
    @ExcelProperty(value = "销售订单号", index = 0)
    private String saleOrderCode;

    @ApiModelProperty(value = "订单类型")
    @ExcelIgnore
    private Integer orderType;

    @ApiModelProperty(value = "订单类型")
    @ExcelProperty(value = "订单类型", index = 1)
    private String orderTypeStr;

    @ApiModelProperty(value = "产品金额(元)")
    @ExcelIgnore
    private BigDecimal productAmount;

    @ApiModelProperty(value = "产品金额(元)")
    @ExcelProperty(value = "产品金额(元)", index = 2)
    private String productAmountStr;

    @ApiModelProperty(value = "费用金额")
    @ExcelIgnore
    private BigDecimal feeAmount;

    @ApiModelProperty(value = "费用金额")
    @ExcelProperty(value = "费用金额(元)", index = 3)
    private String feeAmountStr;

    @ApiModelProperty(value = "销售额")
    @ExcelIgnore
    private BigDecimal salesVolume;

    @ApiModelProperty(value = "销售额")
    @ExcelProperty(value = "销售额(元)", index = 4)
    private String salesVolumeStr;

    @ApiModelProperty(value = "所属部门")
    @ExcelProperty(value = "所属部门", index = 5)
    private String department;

    @ApiModelProperty(value = "销售制单人")
    @ExcelProperty(value = "制单人", index = 6)
    private String salesCreatorName;

    @ApiModelProperty("出运状态  0 未出运 1 部分出运  2 已出运")
    @ExcelIgnore
    private Integer shipmentStatus;

    @ApiModelProperty("出运状态")
    @ExcelProperty(value = "出运状态", index = 7)
    private String shipmentStatusStr;

    @ApiModelProperty("收款状态  0 未收款 1 部分收款 2 已收款")
    @ExcelIgnore
    private Integer receiptStatus;

    @ApiModelProperty("收款状态")
    @ExcelProperty(value = "收款状态", index = 8)
    private String receiptStatusStr;

    @ApiModelProperty("付款状态  0 未付款 1 部分付款 2 已付款")
    @ExcelIgnore
    private Integer paymentStatus;

    @ApiModelProperty("付款状态")
    @ExcelProperty(value = "付款状态", index = 9)
    private String paymentStatusStr;

    @ApiModelProperty(value = "供货订单号")
    @ExcelProperty(value = "供货订单号", index = 10)
    private String supplyOrderCode;

    @ApiModelProperty(value = "供货金额")
    @ExcelIgnore
    private BigDecimal supplyAmount;

    @ApiModelProperty(value = "供货金额")
    @ExcelProperty(value = "供货金额", index = 11)
    private String supplyAmountStr;

    @ApiModelProperty(value = "单据类型")
    @ExcelProperty(value = "单据类型", index = 12)
    private String supplyDocumentType;

    @ApiModelProperty(value = "供货制单人")
    @ExcelProperty(value = "供货制单人", index = 13)
    private String supplyCreator;

    @ApiModelProperty(value = "初级毛利润")
    @ExcelIgnore
    private BigDecimal primaryGrossProfit;

    @ApiModelProperty(value = "初级毛利润")
    @ExcelProperty(value = "初级毛利润", index = 14)
    private String primaryGrossProfitStr;

    @ApiModelProperty(value = "利润占比")
    @ExcelIgnore
    @BigDecimalCustomize(scale = 2)
    private BigDecimal profitRatio;

    @ApiModelProperty(value = "利润占比")
    @ExcelProperty(value = "利润占比", index = 15)
    private String profitRatioStr;

    @ApiModelProperty(value = "运输费用")
    @ExcelIgnore
    private BigDecimal transportCost = BigDecimal.ZERO;

    @ApiModelProperty(value = "运输费用")
    @ExcelProperty(value = "运输费用", index = 16)
    private String transportCostStr;

    @ApiModelProperty(value = "售后费用")
    @ExcelIgnore
    private BigDecimal afterSalesCost;

    @ApiModelProperty(value = "售后费用")
    @ExcelProperty(value = "售后费用", index = 17)
    private String afterSalesCostStr;

    @ApiModelProperty(value = "其他费用：销售订单关联的付款申请单（已完成）申请金额之和 + 关联的费用报销单（已完成）报销金额之和")
    @ExcelIgnore
    private BigDecimal otherCost = BigDecimal.ZERO;

    @ApiModelProperty(value = "其他费用：销售订单关联的付款申请单（已完成）申请金额之和 + 关联的费用报销单（已完成）报销金额之和")
    @ExcelProperty(value = "其他费用", index = 18)
    private String otherCostStr;

    @ApiModelProperty(value = "银行手续费")
    @ExcelIgnore
    private BigDecimal bankHandlingFee;

    @ApiModelProperty(value = "银行手续费")
    @ExcelProperty(value = "银行手续费", index = 19)
    private String bankHandlingFeeStr;

    @ApiModelProperty(value = "毛利润")
    @ExcelIgnore
    private BigDecimal grossProfit;

    @ApiModelProperty(value = "毛利润")
    @ExcelProperty(value = "毛利润", index = 20)
    private String grossProfitStr;

    @ApiModelProperty(value = "毛利占比")
    @BigDecimalCustomize(scale = 2)
    @ExcelIgnore
    private BigDecimal grossProfitRatio;

    @ApiModelProperty(value = "毛利占比")
    @ExcelProperty(value = "毛利占比", index = 21)
    @BigDecimalCustomize(scale = 2)
    private String grossProfitRatioStr;

    @ApiModelProperty(value = "实收总额")
    @ExcelIgnore
    private BigDecimal actualReceiptTotal;

    @ApiModelProperty(value = "实收总额")
    @ExcelProperty(value = "实收总额", index = 22)
    private String actualReceiptTotalStr;

}
