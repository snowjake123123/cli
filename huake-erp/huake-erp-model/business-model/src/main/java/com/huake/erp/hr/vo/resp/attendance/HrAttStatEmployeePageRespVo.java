package com.huake.erp.hr.vo.resp.attendance;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;
import java.util.List;

/**
 * PC 考勤统计人员日明细行。
 *
 * @author sunxk
 * @since 2026-10-12
 */
@Getter
@Setter
@ApiModel("PC考勤统计人员日明细")
public class HrAttStatEmployeePageRespVo {

    @ApiModelProperty("用户ID")
    @ExcelIgnore
    private Long userId;

    @ApiModelProperty("员工档案ID")
    @ExcelIgnore
    private Long employeeId;

    @ApiModelProperty("员工头像")
    @ExcelIgnore
    private String profilePhoto;

    @ApiModelProperty("历史部门ID")
    @ExcelIgnore
    private Long deptId;

    @ApiModelProperty("员工工号")
    @ExcelProperty(value = "员工工号", index = 0)
    private String employeeNo;

    @ApiModelProperty("员工姓名")
    @ExcelProperty(value = "员工姓名", index = 1)
    private String employeeName;

    @ApiModelProperty("历史部门名称")
    @ExcelProperty(value = "历史部门名称", index = 2)
    private String deptName;

    @ApiModelProperty("业务日期")
    @ExcelProperty(value = "业务日期", index = 3)
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date attendanceDate;

    @ApiModelProperty("应打卡节点数")
    @ExcelProperty(value = "应打卡数", index = 4)
    private Integer nodeCount;

    @ApiModelProperty("考勤状态：1正常 2异常 3请假 4外出 5出差 6无需打卡；按人员日业务优先口径转换")
    @ExcelProperty(value = "考勤状态", index = 5)
    private Integer attendanceStatus;

    @ApiModelProperty("来源")
    @ExcelProperty(value = "数据来源", index = 6)
    private Integer source;

    @ApiModelProperty("是否有打卡")
    @ExcelProperty(value = "是否有打卡", index = 7)
    private Integer punchFlag;

    @ApiModelProperty("出勤小时")
    @ExcelProperty(value = "出勤小时", index = 8)
    private Double attendanceHours;

    @ApiModelProperty("迟到节点数")
    @ExcelProperty(value = "迟到数", index = 9)
    private Integer lateCount;

    @ApiModelProperty("严重迟到节点数")
    @ExcelProperty(value = "严重迟到数", index = 10)
    private Integer severeLateCount;

    @ApiModelProperty("旷工迟到节点数")
    @ExcelProperty(value = "旷工迟到数", index = 11)
    private Integer absentLateCount;

    @ApiModelProperty("早退节点数")
    @ExcelProperty(value = "早退数", index = 12)
    private Integer earlyLeaveCount;

    @ApiModelProperty("缺卡节点数")
    @ExcelProperty(value = "缺卡数", index = 13)
    private Integer missingCount;

    @ApiModelProperty("上班最终时间")
    @ExcelProperty(value = "上班最终时间", index = 14)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date firstOnTime;

    @ApiModelProperty("下班最终时间")
    @ExcelProperty(value = "下班最终时间", index = 15)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastOffTime;

    @ApiModelProperty("更新时间")
    @ExcelProperty(value = "数据更新时间", index = 16)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    @ApiModelProperty("当日请假小时")
    @ExcelProperty(value = "请假时长（小时）", index = 17)
    private Double leaveHours;

    @ApiModelProperty("当日外出小时")
    @ExcelProperty(value = "外出时长（小时）", index = 18)
    private Double outHours;

    @ApiModelProperty("当日出差时长，按半日集合去重后以天表示")
    @ExcelProperty(value = "出差时长（天）", index = 19)
    private Double travelDays;

    @ApiModelProperty("当日加班小时")
    @ExcelProperty(value = "加班时长（小时）", index = 20)
    private Double overtimeHours;

    @ApiModelProperty("当前有效请假申请单数")
    @ExcelProperty(value = "请假申请单数", index = 21)
    private Long leaveApplyCount;

    @ApiModelProperty("当前有效外出申请单数")
    @ExcelProperty(value = "外出申请单数", index = 22)
    private Long outApplyCount;

    @ApiModelProperty("当前有效出差申请单数")
    @ExcelProperty(value = "出差申请单数", index = 23)
    private Long travelApplyCount;

    @ApiModelProperty("当前有效加班申请单数")
    @ExcelProperty(value = "加班申请单数", index = 24)
    private Long overtimeApplyCount;

    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "上班1应打卡时间，仅用于组装时段", hidden = true)
    private Date on1ScheduledTime;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "上班1实际打卡时间，仅用于组装时段", hidden = true)
    private Date on1ActualTime;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "上班1结果，仅用于组装时段", hidden = true)
    private Integer on1Result;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "上班1管理员调整标记，仅用于组装时段", hidden = true)
    private Integer on1AdminAdjusted;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "下班1应打卡时间，仅用于组装时段", hidden = true)
    private Date off1ScheduledTime;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "下班1实际打卡时间，仅用于组装时段", hidden = true)
    private Date off1ActualTime;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "下班1结果，仅用于组装时段", hidden = true)
    private Integer off1Result;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "下班1管理员调整标记，仅用于组装时段", hidden = true)
    private Integer off1AdminAdjusted;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "上班2应打卡时间，仅用于组装时段", hidden = true)
    private Date on2ScheduledTime;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "上班2实际打卡时间，仅用于组装时段", hidden = true)
    private Date on2ActualTime;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "上班2结果，仅用于组装时段", hidden = true)
    private Integer on2Result;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "上班2管理员调整标记，仅用于组装时段", hidden = true)
    private Integer on2AdminAdjusted;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "下班2应打卡时间，仅用于组装时段", hidden = true)
    private Date off2ScheduledTime;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "下班2实际打卡时间，仅用于组装时段", hidden = true)
    private Date off2ActualTime;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "下班2结果，仅用于组装时段", hidden = true)
    private Integer off2Result;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "下班2管理员调整标记，仅用于组装时段", hidden = true)
    private Integer off2AdminAdjusted;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "上班3应打卡时间，仅用于组装时段", hidden = true)
    private Date on3ScheduledTime;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "上班3实际打卡时间，仅用于组装时段", hidden = true)
    private Date on3ActualTime;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "上班3结果，仅用于组装时段", hidden = true)
    private Integer on3Result;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "上班3管理员调整标记，仅用于组装时段", hidden = true)
    private Integer on3AdminAdjusted;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "下班3应打卡时间，仅用于组装时段", hidden = true)
    private Date off3ScheduledTime;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "下班3实际打卡时间，仅用于组装时段", hidden = true)
    private Date off3ActualTime;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "下班3结果，仅用于组装时段", hidden = true)
    private Integer off3Result;
    @JsonIgnore
    @ExcelIgnore
    @ApiModelProperty(value = "下班3管理员调整标记，仅用于组装时段", hidden = true)
    private Integer off3AdminAdjusted;

    @ApiModelProperty("当前人员日班次应打卡时段，按完整筛选结果的最大段数补齐；不包含实际打卡")
    @ExcelIgnore
    private List<HrAttStatSegmentColumnRespVo> segments;

    @ApiModelProperty("按班次固定段归位的实际打卡时间和结果")
    @ExcelIgnore
    private List<HrAttStatSegmentRespVo> punchSegments;

    @ApiModelProperty("当日全部有效节点明细，包括申请边界和加班节点")
    @ExcelIgnore
    private List<HrAttStatPunchNodeRespVo> punchNodes;
}
