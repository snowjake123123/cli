package com.huake.erp.marketing.lead.aggregation.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合官网嵌入JS响应
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationEmbedJsRespVo", description = "线索聚合官网嵌入JS响应")
public class MarketingLeadAggregationEmbedJsRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3862803494832088812L;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("JS内容")
    private String jsContent;
}
