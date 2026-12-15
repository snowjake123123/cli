package com.huake.erp.business.vo.resp;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售订单统计响应列表VO
 *
 * @author kimi
 * @since 2023-12-06
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "BizSaleStatisticsPageVo", description = "销售订单统计响应PageVO")
public class BizSaleStatisticsPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7960330439321718745L;

    @ApiModelProperty("制单人名称")
    @ExcelProperty(value = "制单人", index = 1)
    private String createName;

    @ApiModelProperty("制单人id")
    @ExcelIgnore
    private Long createBy;

    @ApiModelProperty("所属部门")
    @ExcelProperty(value = "所属部门", index = 0)
    private String deptName;

    @ApiModelProperty("所属部门id")
    @ExcelIgnore
    private Long deptId;

    @ApiModelProperty("报价总数")
    @ExcelProperty(value = "报价总数", index = 2)
    private Long quoteCount = NumberConstants.LONG_ZERO;

    @ApiModelProperty("报价总额")
    @ExcelProperty(value = "报价总额", index = 3)
    private BigDecimal quoteAmount = BigDecimal.ZERO;

    @ApiModelProperty("报价转化率")
    @ExcelProperty(value = "报价转化率", index = 9)
    private BigDecimal quoteConversionRate = BigDecimal.ZERO;

    @ApiModelProperty("出口总数")
    @ExcelProperty(value = "出口总数", index = 4)
    private Long exportCount = NumberConstants.LONG_ZERO;

    @ApiModelProperty("出口总额")
    @ExcelProperty(value = "出口总额", index = 5)
    private BigDecimal exportAmount = BigDecimal.ZERO;

    @ApiModelProperty("内销总数")
    @ExcelProperty(value = "内销总数", index = 6)
    private Long domesticCount = NumberConstants.LONG_ZERO;

    @ApiModelProperty("内销总额")
    @ExcelProperty(value = "内销总额", index = 7)
    private BigDecimal domesticAmount = BigDecimal.ZERO;

    @ApiModelProperty("出口单占比")
    @ExcelProperty(value = "出口单占比", index = 11)
    private BigDecimal exportRate = BigDecimal.ZERO;

    @ApiModelProperty("内销单占比")
    @ExcelProperty(value = "内销单占比", index = 12)
    private BigDecimal domesticRate = BigDecimal.ZERO;

    @ApiModelProperty("订单总数")
    @ExcelProperty(value = "订单总数", index = 10)
    private Long orderCount = NumberConstants.LONG_ZERO;

    @ApiModelProperty("销售总额")
    @ExcelProperty(value = "销售总额", index = 13)
    private BigDecimal saleAmount = BigDecimal.ZERO;

    @ApiModelProperty("收款总额")
    private BigDecimal receivedAmount = BigDecimal.ZERO;

    @ApiModelProperty("本位币")
    @ExcelProperty(value = "本位币", index = 8)
    private String currencyName;

    @ApiModelProperty("出口额占比")
    @ExcelProperty(value = "出口额占比", index = 14)
    private BigDecimal exportAmountRate = BigDecimal.ZERO;

    @ApiModelProperty("内销额占比")
    @ExcelProperty(value = "内销额占比", index = 15)
    private BigDecimal domesticAmountRate = BigDecimal.ZERO;

    @ApiModelProperty("成交客户数")
    @ExcelIgnore
    private Integer customerCount = NumberConstants.INTEGER_ZERO;

    @ApiModelProperty("成交转化率")
    @ExcelProperty(value = "成交转化率", index = 16)
    private BigDecimal customerConversionRate = BigDecimal.ZERO;
}
