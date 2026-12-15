package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 管理端考勤确认操作请求。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel("考勤确认操作请求")
public class HrAttConfirmActionReqVo {

    @NotNull(message = "{NotNull.HrAttConfirmActionReqVo.confirmEmployeeId}")
    @ApiModelProperty(value = "人员确认单ID", required = true)
    private Long confirmEmployeeId;

    @ApiModelProperty("页面查看的发送快照ID，撤回时必传；发送和提醒不要求，须与expectedSendTimes一起原样回传")
    private Long expectedSnapshotId;

    @ApiModelProperty("页面查看的发送次数，撤回时必传；发送和提醒不要求，必须大于0")
    private Integer expectedSendTimes;

    @ApiModelProperty("发送失败清单重试时传true，仅允许仍未发送的人员，防止旧失败清单重新发送已撤回版本；其他操作不要求")
    private Boolean retryFailedOnly;

    @ApiModelProperty("撤回原因")
    private String reason;
}
