package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 创建确认单的预览人员。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmPreviewEmployeeRespVo {
    @ApiModelProperty("员工档案ID")
    private Long employeeId;
    @ApiModelProperty("用户ID")
    private Long userId;
    @ApiModelProperty("员工工号")
    private String employeeNo;
    @ApiModelProperty("员工姓名")
    private String employeeName;
    @ApiModelProperty("部门名称")
    private String deptName;
    @ApiModelProperty("应出勤天数")
    private Integer needAttendDays;
    @ApiModelProperty("实际出勤天数")
    private Integer actualAttendDays;
    @ApiModelProperty("平均工时，单位小时；当前修订后已有出勤分钟合计÷实际出勤天数÷60，保留两位小数；无可统计出勤日时为0")
    private BigDecimal averageWorkHours;
    @ApiModelProperty("请假时长，单位小时")
    private BigDecimal leaveHours;
    @ApiModelProperty("加班时长，单位小时")
    private BigDecimal overtimeHours;
}
