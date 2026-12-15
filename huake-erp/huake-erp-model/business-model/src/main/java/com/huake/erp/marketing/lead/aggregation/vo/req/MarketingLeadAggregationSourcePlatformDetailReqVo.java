package com.huake.erp.marketing.lead.aggregation.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合来源平台配置详情入参
 *
 * @author 杨海生
 * @since 2026-06-15
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationSourcePlatformDetailReqVo", description = "线索聚合来源平台配置详情入参")
public class MarketingLeadAggregationSourcePlatformDetailReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1400641902989112359L;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;
}
