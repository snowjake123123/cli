package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 考勤确认按假期类型的申请次数与时长。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmSnapshotLeaveRespVo {
    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;
    @ApiModelProperty("假期类型名称快照")
    private String leaveTypeName;
    @ApiModelProperty("申请单数")
    private Integer applyCount;
    @ApiModelProperty("请假时长，单位小时")
    private BigDecimal leaveHours;
    @ApiModelProperty("假期最小单位，单位小时")
    private BigDecimal unitHours;
}
