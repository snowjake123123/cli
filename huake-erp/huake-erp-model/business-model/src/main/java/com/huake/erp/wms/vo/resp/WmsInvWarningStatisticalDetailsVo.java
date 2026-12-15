package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 产品库存预警统计明细响应VO
 *
 * @author lwk
 * @since 2026-01-19 16:07:01
 */
@Getter
@Setter
@ApiModel(value = "WmsInvWarningStatisticalDetailsVo", description = "产品库存预警统计明细响应")
public class WmsInvWarningStatisticalDetailsVo extends WmsInvWarningProductChartData implements Serializable {
    @Serial
    private static final long serialVersionUID = -1649201820496865251L;
    
    @ApiModelProperty("规则ID")
    private Long ruleId;

    @ApiModelProperty("规则名称")
    private String ruleName;
}
