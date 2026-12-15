package com.huake.erp.marketing.lead.aggregation.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合来源保存响应
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationSourceSaveRespVo", description = "线索聚合来源保存响应")
public class MarketingLeadAggregationSourceSaveRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5921590128522330016L;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("来源平台")
    private Integer sourcePlatform;

    @ApiModelProperty("来源平台名称")
    private String sourcePlatformName;

    @ApiModelProperty("规则唯一码")
    private String ruleCode;

    @ApiModelProperty("官网Token")
    private String websiteToken;

    @ApiModelProperty("Webhook/官网表单提交地址")
    private String webhookUrl;

    @ApiModelProperty("官网嵌入JS地址")
    private String embedJsUrl;
}
