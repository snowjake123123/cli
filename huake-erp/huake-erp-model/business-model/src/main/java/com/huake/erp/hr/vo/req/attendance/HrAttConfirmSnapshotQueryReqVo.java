package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/**
 * 管理端指定确认快照查询。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("管理端指定确认快照查询")
public class HrAttConfirmSnapshotQueryReqVo {
    @NotNull(message = "{NotNull.HrAttConfirmEmployeeReqVo.confirmEmployeeId}")
    @ApiModelProperty(value = "人员确认单ID", required = true)
    private Long confirmEmployeeId;
    @Min(value = 0, message = "{Min.HrAttConfirmSnapshotQueryReqVo.sendTimes}")
    @ApiModelProperty("发送次数：空为当前发送版本（尚未发送时为底稿）；0为最新未发送底稿；正整数为历史发送版本")
    private Integer sendTimes;
}

