package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 考勤确认逐日快照响应。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
public class HrAttConfirmSnapshotDayRespVo {
    @ApiModelProperty("考勤业务日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date bizDate;
    @ApiModelProperty("业务日期对应星期：1周一至7周日，按GMT+8计算")
    private Integer weekDay;
    @ApiModelProperty("星期名称，已国际化")
    private String weekDayName;
    @ApiModelProperty("日期类型：1工作日 2休息日 3节假日")
    private Integer dateType;
    @ApiModelProperty("人员日状态：1请假 2外出 3出差 4正常 5异常 6无需打卡（休息日/节假日）")
    private Integer dayStatus;
    @ApiModelProperty("人员日异常细分类型")
    private Integer dayExceptionType;
    @ApiModelProperty("应打卡节点数")
    private Integer nodeCount;
    @ApiModelProperty("迟到次数")
    private Integer lateCount;
    @ApiModelProperty("严重迟到次数")
    private Integer severeLateCount;
    @ApiModelProperty("旷工迟到次数")
    private Integer absentLateCount;
    @ApiModelProperty("早退次数")
    private Integer earlyLeaveCount;
    @ApiModelProperty("缺卡次数")
    private Integer missingCount;
    @ApiModelProperty("有效出勤时长，单位分钟")
    private Integer attendanceMinutes;
    @ApiModelProperty("有效出勤时长，单位小时")
    private BigDecimal attendanceHours;
    @ApiModelProperty("迟到时长，单位分钟")
    private Integer lateMinutes;
    @ApiModelProperty("迟到时长，单位小时")
    private BigDecimal lateHours;
    @ApiModelProperty("早退时长，单位分钟")
    private Integer earlyMinutes;
    @ApiModelProperty("早退时长，单位小时")
    private BigDecimal earlyHours;
    @ApiModelProperty("请假时长，单位分钟")
    private Integer leaveMinutes;
    @ApiModelProperty("请假时长，单位小时")
    private BigDecimal leaveHours;
    @ApiModelProperty("外出时长，单位分钟")
    private Integer outMinutes;
    @ApiModelProperty("外出时长，单位小时")
    private BigDecimal outHours;
    @ApiModelProperty("出差时长，单位分钟")
    private Integer travelMinutes;
    @ApiModelProperty("出差时长，单位小时")
    private BigDecimal travelHours;
    @ApiModelProperty("加班时长，单位分钟")
    private Integer overtimeMinutes;
    @ApiModelProperty("加班时长，单位小时")
    private BigDecimal overtimeHours;
    @ApiModelProperty("人员日结果来源：1原生 2钉钉 3久火模板")
    private Integer source;
    @ApiModelProperty("考勤数据来源名称，已国际化")
    private String sourceName;
    @ApiModelProperty("日结果名称，已国际化；业务状态优先")
    private String dayStatusName;
    @ApiModelProperty("每日展示结果，已国际化；业务状态优先，异常日优先显示最高优先级的异常细分名称")
    private String dayResultName;
    @ApiModelProperty("考勤发生时的班次说明；导入数据保留来源班次原文（含时间或休息），来源未提供时为空")
    private String shiftName;
    @ApiModelProperty("第1段实际上班打卡时间，保留跨日日期；无打卡为空")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date on1ActualTime;
    @ApiModelProperty("第1段实际下班打卡时间，保留跨日日期；无打卡为空")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date off1ActualTime;
    @ApiModelProperty("第2段实际上班打卡时间，保留跨日日期；无打卡为空")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date on2ActualTime;
    @ApiModelProperty("第2段实际下班打卡时间，保留跨日日期；无打卡为空")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date off2ActualTime;
    @ApiModelProperty("第3段实际上班打卡时间，保留跨日日期；无打卡为空")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date on3ActualTime;
    @ApiModelProperty("第3段实际下班打卡时间，保留跨日日期；无打卡为空")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date off3ActualTime;

}
