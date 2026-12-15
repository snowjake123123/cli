package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 员工确认请求。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel("员工确认考勤请求")
public class HrAttConfirmEmployeeReqVo {

    @NotNull(message = "{NotNull.HrAttConfirmEmployeeReqVo.confirmEmployeeId}")
    @ApiModelProperty(value = "人员确认单ID", required = true)
    private Long confirmEmployeeId;

    @ApiModelProperty("页面查看的发送快照ID，员工确认时必传；详情查询和刷新底稿不要求，须与expectedSendTimes一起原样回传")
    private Long expectedSnapshotId;

    @ApiModelProperty("页面查看的发送次数，员工确认时必传；详情查询和刷新底稿不要求，必须大于0")
    private Integer expectedSendTimes;
}
