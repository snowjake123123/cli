package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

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
@ApiModel(value = "SaleQuotaDeptStatisticsRespVo", description = "部门级目标统计返参")
public class SaleQuotaDeptStatisticsRespVo extends SaleQuotaStatisticsBaseRespVo implements Serializable {
    private static final long serialVersionUID = -1L;
    
    @ApiModelProperty(value = "部门ID")
    private Long deptId;
    
    @ApiModelProperty(value = "部门名称")
    private String deptName;
    
    @ApiModelProperty(value = "负责人id")
    private Long leaderId;
    
    @ApiModelProperty(value = "负责人名称")
    private String leaderName;
    
    @ApiModelProperty(value = "未分配目标")
    private BigDecimal unassignedQuota;
    
    @ApiModelProperty(value = "Q1业绩目标")
    private BigDecimal q1PerformanceQuota;
    
    @ApiModelProperty(value = "Q1实收金额")
    private BigDecimal q1ReceiveTotal;
    
    @ApiModelProperty(value = "Q2业绩目标")
    private BigDecimal q2PerformanceQuota;
    
    @ApiModelProperty(value = "Q2实收金额")
    private BigDecimal q2ReceiveTotal;
    
    @ApiModelProperty(value = "Q3业绩目标")
    private BigDecimal q3PerformanceQuota;
    
    @ApiModelProperty(value = "Q3实收金额")
    private BigDecimal q3ReceiveTotal;
    
    @ApiModelProperty(value = "Q4业绩目标")
    private BigDecimal q4PerformanceQuota;
    
    @ApiModelProperty(value = "Q4实收金额")
    private BigDecimal q4ReceiveTotal;
    private Boolean isJump;
}
