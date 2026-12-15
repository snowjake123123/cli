package com.huake.erp.marketing.lead.aggregation.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合官网白名单入参
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationWhiteDomainReqVo", description = "线索聚合官网白名单入参")
public class MarketingLeadAggregationWhiteDomainReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 740294038834590527L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("白名单域名")
    private String domain;
}
