package com.huake.erp.marketing.lead.aggregation.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合Webhook返回状态入参
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationResponseStatusReqVo", description = "线索聚合Webhook返回状态入参")
public class MarketingLeadAggregationResponseStatusReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8949239331444548530L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("返回状态：1成功 2失败")
    private Integer statusType;

    @ApiModelProperty("返回状态码")
    private String statusCode;

    @ApiModelProperty("返回状态消息")
    private String statusMessage;

    @ApiModelProperty("消息说明")
    private String messageDesc;
}
