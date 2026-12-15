package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 加班申请差异详情响应。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel(value = "HrAttOvertimeApplyDetailRespVo", description = "加班申请差异详情响应")
public class HrAttOvertimeApplyDetailRespVo {

    @ApiModelProperty("加班日期类型")
    private Integer overtimeDateType;

    /**
     * 钉钉加班类型原文，原生申请不使用此字段。
     */
    @ApiModelProperty("钉钉加班类型名称；钉钉来源优先展示")
    private String overtimeTypeName;

    @ApiModelProperty("计算方式快照")
    private Integer calcType;

    @ApiModelProperty("结算方式：1加班费 2转调休 4仅记录；跨日不一致时返回空")
    private Integer settleType;

    @ApiModelProperty("加班规则版本行ID")
    private Long overtimeRuleId;

    @ApiModelProperty("调休假期类型实体ID")
    private Long compLeaveTypeId;

    @ApiModelProperty("同单位调休换算比例；跨日比例不一致时返回空")
    private BigDecimal compRatio;

    @ApiModelProperty("加班日折算分钟；跨日折算不一致时返回空")
    private Integer dayMinutes;

    @ApiModelProperty("加班有效时长展示快照，按天、小时或混合单位展示")
    private String durationText;

    @ApiModelProperty("加班有效时长单位：1天 3小时；混合单位返回空，以逐日明细为准")
    private Integer durationUnit;

    @ApiModelProperty("加班有效数量；混合单位返回空，不能将天和小时直接相加")
    private BigDecimal durationValue;

    @ApiModelProperty("逐日结算结果；新提交按快照返回，历史无快照时为空")
    private List<HrAttOvertimeSettlementDetailRespVo> settlementDetails;

    @ApiModelProperty("加班有效时长合计（分钟），不等于调休发放分钟")
    private Integer validMinutes;

    @ApiModelProperty("按目标假期分别发放的预计调休分钟总和")
    private Integer estimateCompMinutes;
}
