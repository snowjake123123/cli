package com.huake.erp.marketing.lead.aggregation.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合来源名称校验入参
 *
 * @author 杨海生
 * @since 2026-07-24
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationSourceNameCheckReqVo", description = "线索聚合来源名称校验入参")
public class MarketingLeadAggregationSourceNameCheckReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4904980849178508487L;

    @ApiModelProperty("来源配置ID，编辑时传入")
    private Long sourceId;

    @ApiModelProperty("来源名称")
    private String sourceName;
}
