package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 部门级目标统计返参
 *
 * @author kimi
 * @since 2025-11-24
 **/
@Data
@ToString(callSuper = true)
@ApiModel(value = "SaleQuotaEmpMonthStatisticsRespVo", description = "员工销售目标月度统计返参")
public class SaleQuotaEmpMonthStatisticsRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1613581957221551989L;
    private Long id;
    
    @ApiModelProperty(value = "员工ID")
    private Long userId;

    @ApiModelProperty(value = "员工名称")
    private String userName;
    
    @ApiModelProperty(value = "岗位名称")
    private String postName;
    
    @ApiModelProperty(value = "部门ID")
    private Long deptId;
    
    @ApiModelProperty(value = "部门名称")
    private String deptName;
    
    @ApiModelProperty(value = "1月业绩目标")
    private BigDecimal onePerformanceQuota;
    
    @ApiModelProperty(value = "1月订单金额")
    private BigDecimal oneSaleTotal;
    
    @ApiModelProperty(value = "1月实收金额")
    private BigDecimal oneReceiveTotal;
    
    @ApiModelProperty(value = "2月业绩目标")
    private BigDecimal twoPerformanceQuota;
    
    @ApiModelProperty(value = "2月订单金额")
    private BigDecimal twoSaleTotal;
    
    @ApiModelProperty(value = "2月实收金额")
    private BigDecimal twoReceiveTotal;
    
    @ApiModelProperty(value = "3月业绩目标")
    private BigDecimal threePerformanceQuota;
    
    @ApiModelProperty(value = "3月订单金额")
    private BigDecimal threeSaleTotal;
    
    @ApiModelProperty(value = "3月实收金额")
    private BigDecimal threeReceiveTotal;
    
    @ApiModelProperty(value = "4月业绩目标")
    private BigDecimal fourPerformanceQuota;
    
    @ApiModelProperty(value = "4月订单金额")
    private BigDecimal fourSaleTotal;
    
    @ApiModelProperty(value = "4月实收金额")
    private BigDecimal fourReceiveTotal;
    
    @ApiModelProperty(value = "5月业绩目标")
    private BigDecimal fivePerformanceQuota;
    
    @ApiModelProperty(value = "5月订单金额")
    private BigDecimal fiveSaleTotal;
    
    @ApiModelProperty(value = "5月实收金额")
    private BigDecimal fiveReceiveTotal;
    
    @ApiModelProperty(value = "6月业绩目标")
    private BigDecimal sixPerformanceQuota;
    
    @ApiModelProperty(value = "6月订单金额")
    private BigDecimal sixSaleTotal;
    
    @ApiModelProperty(value = "6月实收金额")
    private BigDecimal sixReceiveTotal;
    
    @ApiModelProperty(value = "7月业绩目标")
    private BigDecimal sevenPerformanceQuota;
    
    @ApiModelProperty(value = "7月订单金额")
    private BigDecimal sevenSaleTotal;
    
    @ApiModelProperty(value = "7月实收金额")
    private BigDecimal sevenReceiveTotal;
    
    @ApiModelProperty(value = "8月业绩目标")
    private BigDecimal eightPerformanceQuota;
    
    @ApiModelProperty(value = "8月订单金额")
    private BigDecimal eightSaleTotal;
    
    @ApiModelProperty(value = "8月实收金额")
    private BigDecimal eightReceiveTotal;
    
    @ApiModelProperty(value = "9月业绩目标")
    private BigDecimal ninePerformanceQuota;
    
    @ApiModelProperty(value = "9月订单金额")
    private BigDecimal nineSaleTotal;
    
    @ApiModelProperty(value = "9月实收金额")
    private BigDecimal nineReceiveTotal;
    
    @ApiModelProperty(value = "10月业绩目标")
    private BigDecimal tenPerformanceQuota;
    
    @ApiModelProperty(value = "10月订单金额")
    private BigDecimal tenSaleTotal;
    
    @ApiModelProperty(value = "10月实收金额")
    private BigDecimal tenReceiveTotal;
    
    @ApiModelProperty(value = "11月业绩目标")
    private BigDecimal elevenPerformanceQuota;
    
    @ApiModelProperty(value = "11月订单金额")
    private BigDecimal elevenSaleTotal;
    
    @ApiModelProperty(value = "11月实收金额")
    private BigDecimal elevenReceiveTotal;
    
    @ApiModelProperty(value = "12月业绩目标")
    private BigDecimal twelvePerformanceQuota;
    
    @ApiModelProperty(value = "12月订单金额")
    private BigDecimal twelveSaleTotal;
    
    @ApiModelProperty(value = "12月实收金额")
    private BigDecimal twelveReceiveTotal;

    @ApiModelProperty(value = "0正常 1已离职 2已调岗")
    private Integer status;

    @ApiModelProperty(value = "保留截止月1-12")
    private Integer disableMonth;
}
