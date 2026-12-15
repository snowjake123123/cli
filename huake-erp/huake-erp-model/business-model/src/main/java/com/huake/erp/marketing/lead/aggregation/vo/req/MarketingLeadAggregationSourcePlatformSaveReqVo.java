package com.huake.erp.marketing.lead.aggregation.vo.req;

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
 * 线索聚合来源平台配置保存入参
 * 目前主要用户抖音来客和官网来源，其它来源暂不涉及平台配置
 *
 * @author 杨海生
 * @since 2026-06-15
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationSourcePlatformSaveReqVo", description = "线索聚合来源平台配置保存入参")
public class MarketingLeadAggregationSourcePlatformSaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8408292537010117931L;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("应用Client Key或APPID")
    private String clientKey;

    @ToString.Exclude
    @ApiModelProperty("应用Client Secret")
    private String clientSecret;

    @ApiModelProperty("抖音来客账号ID")
    private String laikeAccountId;

    @ApiModelProperty("官网字段配置")
    private List<MarketingLeadAggregationFieldConfigReqVo> fieldConfigs;

    @ApiModelProperty("是否自定义官网配置")
    private Boolean isCustomFieldConfig = Boolean.FALSE;

    @ApiModelProperty("自定义官网字段配置")
    private List<MarketingLeadAggregationCustomFieldConfig> customFieldConfigs;

    @ApiModelProperty("官网白名单配置")
    private List<MarketingLeadAggregationWhiteDomainReqVo> whiteDomains;

    @ApiModelProperty("Webhook返回状态配置，不传时后端默认0=success")
    private List<MarketingLeadAggregationResponseStatusReqVo> responseStatuses;
}
