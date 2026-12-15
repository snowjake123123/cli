package com.huake.erp.business.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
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
@ApiModel(value = "SaleQuotaEmpStatisticsRespVo", description = "部门级目标统计返参")
public class SaleQuotaEmpStatisticsRespVo extends SaleQuotaStatisticsBaseRespVo implements Serializable {
    private static final long serialVersionUID = -1L;
    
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
    
    @ApiModelProperty(value = "负责人id")
    private Long leaderId;
    
    @ApiModelProperty(value = "负责人名称")
    private String leaderName;
    
    @ApiModelProperty(value = "成本目标")
    private BigDecimal costQuota;
    
    @ApiModelProperty(value = "挑战完成率")
    @BigDecimalCustomize(scale = 4)
    private BigDecimal challengeCompleteRate;

    @ApiModelProperty(value = "0正常 1已离职 2已调岗")
    private Integer status;
}
