package com.huake.erp.marketing.lead.aggregation.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 线索聚合来源分页响应
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationSourcePageRespVo", description = "线索聚合来源分页响应")
public class MarketingLeadAggregationSourcePageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8495788675966141882L;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("来源名称")
    private String sourceName;

    @ApiModelProperty("来源平台")
    private Integer sourcePlatform;

    @ApiModelProperty("来源平台名称")
    private String sourcePlatformName;

    @ApiModelProperty("负责人ID")
    private Long personChargeId;

    @ApiModelProperty("负责人名称")
    private String personChargeName;

    @ApiModelProperty("负责人状态 true 已禁用   false 未禁用")
    private Boolean personChargeDisabled;

    @ApiModelProperty("导入至")
    private Integer importTarget;

    @ApiModelProperty("导入至名称")
    private String importTargetName;

    @ApiModelProperty("线索&客户来源名称")
    private String sourceAuxName;

    @ApiModelProperty("分管人/部门")
    private String assignTargetName;

    @ApiModelProperty("线索&客户等级")
    private Integer customerLevel;

    @ApiModelProperty("跟进状态")
    private Long traceStatus;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @ApiModelProperty("最近导入时间")
    private Date lastImportTime;

    @ApiModelProperty("连接状态")
    private Integer connectionStatus;

    @ApiModelProperty("连接状态名称")
    private String connectionStatusName;
}
