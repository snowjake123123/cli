package com.huake.erp.marketing.lead.aggregation.vo.resp;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 线索聚合来源详情响应
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationSourceDetailRespVo", description = "线索聚合来源详情响应")
public class MarketingLeadAggregationSourceDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -5081559153485926837L;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("来源名称")
    private String sourceName;

    @ApiModelProperty("来源平台")
    private Integer sourcePlatform;

    @ApiModelProperty("来源平台名称")
    private String sourcePlatformName;

    @ApiModelProperty("导入至")
    private Integer importTarget;

    @ApiModelProperty("导入至名称")
    private String importTargetName;

    @ApiModelProperty("线索&客户来源辅助资料ID")
    private Long sourceAuxId;

    @ApiModelProperty("线索&客户来源名称快照")
    private String sourceAuxName;

    @ApiModelProperty("线索&客户等级")
    private Integer customerLevel;

    @ApiModelProperty("跟进状态")
    private Long traceStatus;

    @ApiModelProperty("跟进状态名称")
    private String traceStatusName;

    @ApiModelProperty("分管人名称快照")
    private List<String> assignUserNames;

    @ApiModelProperty("部门名称快照")
    private List<String> publicDeptNames;

    @JsonIgnore
    @ApiModelProperty(value = "分管人名称快照", hidden = true)
    private String assignUserNamesStr;

    @JsonIgnore
    @ApiModelProperty(value = "部门名称快照", hidden = true)
    private String publicDeptNamesStr;

    @ApiModelProperty("连接状态")
    private Integer connectionStatus;

    @ApiModelProperty("连接状态名称")
    private String connectionStatusName;

    @ApiModelProperty("负责人id")
    private Long personChargeId;

    @ApiModelProperty("负责人名称")
    private String personChargeName;

    @ApiModelProperty("负责人是否禁用")
    private Boolean personChargeDisabled;
}
