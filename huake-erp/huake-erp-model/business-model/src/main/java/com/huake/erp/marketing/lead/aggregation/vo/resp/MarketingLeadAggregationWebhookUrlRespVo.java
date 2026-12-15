package com.huake.erp.marketing.lead.aggregation.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合Webhook地址响应
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationWebhookUrlRespVo", description = "线索聚合Webhook地址响应")
public class MarketingLeadAggregationWebhookUrlRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4484745105398074924L;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("规则唯一码")
    private String ruleCode;

    @ApiModelProperty("平台路径编码")
    private String platformCode;

    @ApiModelProperty("Webhook/官网表单提交地址")
    private String webhookUrl;

    @ApiModelProperty("官网嵌入JS地址")
    private String embedJsUrl;
}
