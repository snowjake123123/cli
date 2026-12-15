package com.huake.erp.marketing.lead.aggregation.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合导入消息DTO
 *
 * @author 杨海生
 * @since 2026-06-16
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationImportMessageDto", description = "线索聚合导入消息DTO")
public class MarketingLeadAggregationImportMessageDto implements Serializable {

    @Serial
    private static final long serialVersionUID = -3232170710758855651L;

    @ApiModelProperty("接收线索ID")
    private Long receiveId;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("来源平台")
    private Integer sourcePlatform;

    @ApiModelProperty("平台线索ID")
    private String platformLeadId;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
