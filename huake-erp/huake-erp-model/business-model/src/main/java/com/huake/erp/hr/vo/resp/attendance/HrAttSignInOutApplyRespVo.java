package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 签到记录关联外出申请详情。
 *
 * <p>由 hr_att_out 与 hr_att_apply 联查得出：外出差异表提供外出类型与时长展示快照，
 * 申请公共表提供起止时间与业务状态。durationText 为外出时长的展示快照
 * （如「0.5小时」「2小时」），与签到详情的拜访时长语义不同。</p>
 *
 * @author lwk
 * @since 2026-10-08
 */
@Getter
@Setter
@ApiModel("签到记录关联外出申请详情")
public class HrAttSignInOutApplyRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("外出申请ID（hr_att_apply.id）")
    private Long applyId;

    @ApiModelProperty("申请单号")
    private String billCode;

    @ApiModelProperty("外出类型，由 HrAttOutTypeEnum 定义")
    private Integer outType;

    @ApiModelProperty("外出类型名称快照")
    private String outTypeName;

    @ApiModelProperty("外出时长换算关系，固定60分钟为1小时")
    private Integer unitMinutes;

    @ApiModelProperty("外出时长展示快照，如0.5小时、2小时")
    private String durationText;

    @ApiModelProperty("固化时长（分钟）")
    private Integer durationMinutes;

    @ApiModelProperty("业务开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("业务结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("业务状态：1草稿 2审批中 3已通过 4已拒绝 5已取消")
    private Integer businessStatus;
}