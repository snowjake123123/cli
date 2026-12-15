package com.huake.erp.marketing.lead.aggregation.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合拉取结果DTO
 *
 * @author 杨海生
 * @since 2026-06-22
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationPullResultDto", description = "线索聚合拉取结果DTO")
public class MarketingLeadAggregationPullResultDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 7692059041412537722L;

    @ApiModelProperty("来源总数")
    private Integer totalSources = 0;

    @ApiModelProperty("成功来源数")
    private Integer successSources = 0;

    @ApiModelProperty("失败来源数")
    private Integer failedSources = 0;

    @ApiModelProperty("跳过来源数")
    private Integer skippedSources = 0;

    @ApiModelProperty("拉取线索数")
    private Integer pulledCount = 0;

    @ApiModelProperty("接收成功数")
    private Integer acceptedCount = 0;

    @ApiModelProperty("重复跳过数")
    private Integer duplicateCount = 0;

    @ApiModelProperty("失败数")
    private Integer failedCount = 0;
}
