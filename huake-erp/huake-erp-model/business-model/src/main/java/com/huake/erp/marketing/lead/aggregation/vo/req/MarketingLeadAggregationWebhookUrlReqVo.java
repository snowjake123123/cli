package com.huake.erp.marketing.lead.aggregation.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合Webhook地址入参
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationWebhookUrlReqVo", description = "线索聚合Webhook地址入参")
public class MarketingLeadAggregationWebhookUrlReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7081854583347534479L;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("来源平台")
    private Integer sourcePlatform;
}
