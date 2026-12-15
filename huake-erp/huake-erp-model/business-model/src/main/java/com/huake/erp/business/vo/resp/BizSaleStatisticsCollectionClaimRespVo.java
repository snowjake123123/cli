package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2025-06-12
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizSaleStatisticsCollectionClaimRespVo", description = "销售订单统计表收款认领单信息")
public class BizSaleStatisticsCollectionClaimRespVo implements Serializable {
    
    @ApiModelProperty("认领人ID")
    private Long claimantId;

    @ApiModelProperty("认领人姓名")
    private String claimantName;

    @ApiModelProperty("结汇金额")
    private BigDecimal exchangeSettlementAmount;

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;
}
