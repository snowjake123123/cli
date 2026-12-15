package com.huake.erp.marketing.lead.aggregation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合官网白名单配置
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@TableName(value = "marketing_lead_aggregation_white_domain")
@ApiModel(value = "MarketingLeadAggregationWhiteDomain", description = "线索聚合官网白名单配置")
public class MarketingLeadAggregationWhiteDomain implements Serializable {

    @Serial
    private static final long serialVersionUID = 1414967456410421451L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("白名单域名")
    private String domain;

    @ApiModelProperty("域名解析后的IP列表，逗号分隔")
    private String ips;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
