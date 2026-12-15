package com.huake.erp.marketing.lead.aggregation.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合官网白名单响应
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationWhiteDomainRespVo", description = "线索聚合官网白名单响应")
public class MarketingLeadAggregationWhiteDomainRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2289240059705940924L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("白名单域名")
    private String domain;

    @ApiModelProperty("域名解析后的IP列表")
    private String ips;
}
