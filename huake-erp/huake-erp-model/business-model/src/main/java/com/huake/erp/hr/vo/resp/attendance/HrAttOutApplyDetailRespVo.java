package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 外出申请差异详情响应。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel(value = "HrAttOutApplyDetailRespVo", description = "外出申请差异详情响应")
public class HrAttOutApplyDetailRespVo {

    @ApiModelProperty("外出类型")
    private Integer outType;

    @ApiModelProperty("外出类型名称快照")
    private String outTypeName;

    @ApiModelProperty("外出时长换算单位，固定60分钟为1小时")
    private Integer unitMinutes;

    @ApiModelProperty("外出时长展示快照，例如0.5小时、2小时")
    private String durationText;

    @ApiModelProperty("外出拜访行")
    private List<HrAttOutVisitRespVo> visits;

    @ApiModelProperty("外出签到行")
    private List<HrAttSignInByOutApplyRespVo> signIns;

}
