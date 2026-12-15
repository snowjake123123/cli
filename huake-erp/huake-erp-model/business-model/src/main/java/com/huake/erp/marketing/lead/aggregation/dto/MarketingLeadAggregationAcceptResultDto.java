package com.huake.erp.marketing.lead.aggregation.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合接收结果DTO
 *
 * @author 杨海生
 * @since 2026-06-22
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationAcceptResultDto", description = "线索聚合接收结果DTO")
public class MarketingLeadAggregationAcceptResultDto implements Serializable {

    @Serial
    private static final long serialVersionUID = -6425409856657307316L;

    @ApiModelProperty("是否接收成功")
    private Boolean accepted;

    @ApiModelProperty("是否重复跳过")
    private Boolean duplicate;

    @ApiModelProperty("接收线索ID")
    private Long receiveId;

    @ApiModelProperty("接收日志ID")
    private Long receiveLogId;

    @ApiModelProperty("平台线索ID")
    private String platformLeadId;
}
