package com.huake.erp.marketing.lead.aggregation.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合原始数据查询入参
 *
 * @author 杨海生
 * @since 2026-07-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationReceiveLeadRawPayloadReqVo", description = "线索聚合原始数据查询入参")
public class MarketingLeadAggregationReceiveLeadRawPayloadReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4288576068125992089L;

    @ApiModelProperty("平台线索ID")
    private String platformLeadId;
}
