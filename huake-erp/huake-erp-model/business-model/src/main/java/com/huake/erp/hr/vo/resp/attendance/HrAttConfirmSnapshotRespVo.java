package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 考勤确认快照详情响应。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
public class HrAttConfirmSnapshotRespVo {
    @ApiModelProperty("发送快照ID")
    private Long snapshotId;
    @ApiModelProperty("发送次数；0表示未发送底稿")
    private Integer sendTimes;
    @ApiModelProperty("确认单名称")
    private String confirmName;
    @ApiModelProperty("人员确认单ID")
    private Long confirmEmployeeId;
    @ApiModelProperty("员工姓名快照")
    private String employeeName;
    @ApiModelProperty("员工工号快照")
    private String employeeNo;
    @ApiModelProperty("部门名称快照")
    private String deptName;
    @ApiModelProperty("考勤月份，yyyy-MM")
    private String statMonth;
    @ApiModelProperty(value = "请假总时长，单位小时；逐日快照请假分钟汇总除以60，保留两位小数，无请假返回0", example = "8.50")
    private BigDecimal leaveHours;
    @ApiModelProperty("出差时长，单位天，最小0.5天")
    private BigDecimal travelDays;
    @ApiModelProperty("应出勤天数")
    private Integer needAttendDays;
    @ApiModelProperty("实际出勤天数")
    private Integer actualAttendDays;
    @ApiModelProperty("平均工时，单位分钟")
    private Integer avgWorkMinutes;
    @ApiModelProperty("有效出勤时长，单位分钟")
    private Integer attendMinutes;
    @ApiModelProperty("平均工时，单位小时")
    private BigDecimal averageWorkHours;
    @ApiModelProperty("有效出勤时长，单位小时")
    private BigDecimal attendanceHours;
    @ApiModelProperty("休息天数")
    private Integer restDays;
    @ApiModelProperty("有效打卡天数")
    private Integer punchDays;
    @ApiModelProperty("正常出勤天数")
    private Integer normalDays;
    @ApiModelProperty("异常出勤天数")
    private Integer abnormalDays;
    @ApiModelProperty("全天假勤天数")
    private Integer fullLeaveDays;
    @ApiModelProperty("无需出勤天数")
    private Integer noNeedDays;
    @ApiModelProperty("迟到次数，含导入修订后按日期补足的缺失次数；不据时长推断严重迟到等级")
    private Integer lateCount;
    @ApiModelProperty("迟到总时长，单位小时；按当前版本逐日迟到分钟汇总，保留两位小数")
    private BigDecimal lateHours;
    @ApiModelProperty("严重迟到次数")
    private Integer severeLateCount;
    @ApiModelProperty("旷工迟到次数")
    private Integer absentLateCount;
    @ApiModelProperty("早退次数，含导入修订后按日期补足的缺失次数")
    private Integer earlyLeaveCount;
    @ApiModelProperty("早退总时长，单位小时；按当前版本逐日早退分钟汇总，保留两位小数")
    private BigDecimal earlyHours;
    @ApiModelProperty("缺卡次数")
    private Integer missingCount;
    @ApiModelProperty("外勤打卡次数")
    private Integer fieldPunchCount;
    @ApiModelProperty("补卡次数")
    private Integer patchCount;
    @ApiModelProperty("外出时长，单位分钟")
    private Integer outMinutes;
    @ApiModelProperty("外出时长，单位小时")
    private BigDecimal outHours;
    @ApiModelProperty("加班时长，单位分钟")
    private Integer overtimeMinutes;
    @ApiModelProperty("加班时长，单位小时")
    private BigDecimal overtimeHours;
    @ApiModelProperty("请假次数：有效申请单数，加上原无时长日期经导入新增正时长的日期数")
    private Integer leaveApplyCount;
    @ApiModelProperty("外出次数：有效申请单数，加上原无时长日期经导入新增正时长的日期数")
    private Integer outApplyCount;
    @ApiModelProperty("出差申请单数")
    private Integer travelApplyCount;
    @ApiModelProperty("加班申请单数")
    private Integer overtimeApplyCount;
    @ApiModelProperty("展示内容哈希")
    private String contentHash;
    @ApiModelProperty("底稿数据生成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date dataTime;
    @ApiModelProperty("逐日考勤明细")
    private List<HrAttConfirmSnapshotDayRespVo> days;
    @ApiModelProperty("假期类型汇总")
    private List<HrAttConfirmSnapshotLeaveRespVo> leaveTypes;
}
