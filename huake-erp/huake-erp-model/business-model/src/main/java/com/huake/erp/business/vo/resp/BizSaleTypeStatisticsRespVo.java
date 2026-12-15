package com.huake.erp.business.vo.resp;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2023-12-20
 */

@Setter
@Getter
@ToString
@ApiModel("销售订单类型分析报表统计响应VO")
public class BizSaleTypeStatisticsRespVo {

    @ApiModelProperty(value =  "所属部门id")
    @ExcelIgnore
    private Long deptId;

    @ApiModelProperty(value =  "所属部门")
    @ExcelProperty(value = "所属部门", index = 0)
    private String deptName;

    @ApiModelProperty(value =  "制单人id")
    @ExcelIgnore
    private Long userId;

    @ApiModelProperty(value =  "制单人")
    @ExcelProperty(value = "制单人", index = 1)
    private String userName;

    @ApiModelProperty(value =  "单据类型")
    @ExcelIgnore
    private Integer orderType;

    @ApiModelProperty(value =  "单据类型")
    @ExcelProperty(value = "单据类型", index = 2)
    private String orderTypeName;

    @ApiModelProperty(value =  "销售类型")
    @ExcelIgnore
    private Integer saleType;

    @ApiModelProperty(value =  "本位币金额")
    @ExcelIgnore
    private BigDecimal baseCurrencyTotalOrderAmount;

    @ApiModelProperty(value =  "客户数")
    @ExcelProperty(value = "客户数", index = 3)
    private Integer customerNum;

    @ApiModelProperty(value =  "新签订单数量")
    @ExcelProperty(value = "新签订单数量", index = 4)
    private Integer newOrderNum = 0;

    @ApiModelProperty(value =  "新签订单金额")
    @ExcelProperty(value = "新签订单金额", index = 5)
    private BigDecimal newOrderAmount = BigDecimal.ZERO;

    @ApiModelProperty(value =  "新签率")
    @ExcelIgnore
    private BigDecimal newOrderRate = BigDecimal.ZERO;

    @ApiModelProperty(value =  "新签率")
    @ExcelProperty(value = "新签率", index = 6)
    private String newOrderRateStr;

    @ApiModelProperty(value =  "复购订单数量")
    @ExcelProperty(value = "复购订单数量", index = 7)
    private Integer reorderNum  = 0;

    @ApiModelProperty(value =  "复购订单金额")
    @ExcelProperty(value = "复购订单金额", index = 8)
    private BigDecimal reorderAmount = BigDecimal.ZERO;

    @ApiModelProperty(value =  "复购率")
    @ExcelIgnore
    private BigDecimal reorderRate = BigDecimal.ZERO;

    @ApiModelProperty(value =  "新签率")
    @ExcelProperty(value = "新签率", index = 9)
    private String reorderRateStr;


    @ApiModelProperty(value =  "纯赠品单数")
    @ExcelProperty(value = "纯赠品单数", index = 10)
    private Integer pureGiveawayOrder;

    @ApiModelProperty(value =  "含赠品单数")
    @ExcelProperty(value = "含赠品单数", index = 11)
    private Integer includingGiveawayOrder;

    @ApiModelProperty(value =  "纯标准品单数, 预留数据")
    @ExcelIgnore
    private Integer pureStandardOrder;


}
