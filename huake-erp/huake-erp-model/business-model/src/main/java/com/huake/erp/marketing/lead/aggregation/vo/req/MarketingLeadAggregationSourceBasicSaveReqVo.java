package com.huake.erp.marketing.lead.aggregation.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 线索聚合来源基础配置新增入参
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationSourceBasicSaveReqVo", description = "线索聚合来源基础配置新增入参")
public class MarketingLeadAggregationSourceBasicSaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2138803027547869751L;

    @ApiModelProperty("来源名称")
    private String sourceName;

    @ApiModelProperty("来源平台：1飞鱼CRM 2抖音来客 3百度营销 4腾讯广告 5官网")
    private Integer sourcePlatform;

    @ApiModelProperty("导入至：1私海线索 2公海线索 3私海客户 4公海客户")
    private Integer importTarget;

    @ApiModelProperty("分管人ID列表")
    private List<Long> assignUserIds;

    @ApiModelProperty("部门ID列表")
    private List<Long> publicDeptIds;

    @ApiModelProperty("线索&客户来源辅助资料ID")
    private Long sourceAuxId;

    @ApiModelProperty("线索&客户等级：1-5")
    private Integer customerLevel;

    @ApiModelProperty("跟进状态；导入至为线索时后端固定为未跟进")
    private Long traceStatus;

    @ApiModelProperty("负责人ID")
    private Long personChargeId;
}
