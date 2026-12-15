package com.huake.erp.marketing.lead.aggregation.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合官网Token重新生成入参
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationRegenerateTokenReqVo", description = "线索聚合官网Token重新生成入参")
public class MarketingLeadAggregationRegenerateTokenReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7905323914585685837L;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;
}
