package com.huake.erp.marketing.lead.aggregation.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合官网嵌入JS入参
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationEmbedJsReqVo", description = "线索聚合官网嵌入JS入参")
public class MarketingLeadAggregationEmbedJsReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4633668046961472784L;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;
}
