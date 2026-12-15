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
 * 线索聚合Webhook返回状态配置
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@TableName(value = "marketing_lead_aggregation_response_status")
@ApiModel(value = "MarketingLeadAggregationResponseStatus", description = "线索聚合Webhook返回状态配置")
public class MarketingLeadAggregationResponseStatus implements Serializable {

    @Serial
    private static final long serialVersionUID = 6428869589634780090L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("返回状态：1成功 2失败")
    private Integer statusType;

    @ApiModelProperty("返回状态码")
    private String statusCode;

    @ApiModelProperty("返回状态消息")
    private String statusMessage;

    @ApiModelProperty("消息说明")
    private String messageDesc;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
