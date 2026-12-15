package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 出差申请差异详情响应。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel(value = "HrAttTravelApplyDetailRespVo", description = "出差申请差异详情响应")
public class HrAttTravelApplyDetailRespVo {

    @ApiModelProperty("出差时长（半日数）")
    private Integer durationHalfDays;

    @ApiModelProperty("出差时长展示快照，单位为天，例如2天、2.5天")
    private String durationText;

    @ApiModelProperty("出差行程")
    private List<HrAttTravelSegmentRespVo> segments;

    @ApiModelProperty("关联业务对象")
    private List<HrAttTravelObjectRespVo> objects;

    @ApiModelProperty("关联差旅报销单")
    private List<HrAttTravelExpenseRespVo> expenses;

    @ApiModelProperty("同行人")
    private List<HrAttApplyPersonRespVo> companions;
}
