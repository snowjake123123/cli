package com.huake.erp.marketing.lead.aggregation.vo.resp;

import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationCustomFieldConfig;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 线索聚合来源平台配置详情响应
 *
 * @author 杨海生
 * @since 2026-06-15
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationSourcePlatformDetailRespVo", description = "线索聚合来源平台配置详情响应")
public class MarketingLeadAggregationSourcePlatformDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3396876379566635488L;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("来源平台")
    private Integer sourcePlatform;

    @ApiModelProperty("来源平台名称")
    private String sourcePlatformName;

    @ApiModelProperty("应用Client Key或APPID")
    private String clientKey;

    @ApiModelProperty("抖音来客账号ID")
    private String laikeAccountId;

    @ToString.Exclude
    @ApiModelProperty("应用Client Secret")
    private String clientSecret;

    @ApiModelProperty("官网Token")
    private String websiteToken;

    @ApiModelProperty("Webhook/官网表单提交地址")
    private String webhookUrl;

    @ApiModelProperty("官网嵌入JS地址")
    private String embedJsUrl;

    @ApiModelProperty("是否自定义字段配置：0否 1是")
    private Boolean isCustomFieldConfig;

    @ApiModelProperty("官网白名单配置")
    private List<MarketingLeadAggregationWhiteDomainRespVo> whiteDomains;

    @ApiModelProperty("官网字段配置")
    private List<MarketingLeadAggregationFieldConfigRespVo> fieldConfigs;

    @ApiModelProperty("官网自定义配置")
    private List<MarketingLeadAggregationCustomFieldConfig> customFieldConfigs;
}
