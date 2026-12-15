package com.huake.erp.hr.vo.dto.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 从人员日结果读取的确认底稿事实行。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
public class HrAttConfirmDaySourceDto {
    @ApiModelProperty("来源人员日结果ID，仅内部匹配已成功导入的原始班次使用")
    private Long dayResultId;
    private Long userId;
    private Long employeeId;
    private String employeeNo;
    private String employeeName;
    private Long deptId;
    private String deptName;
    private Date bizDate;
    private Integer dateType;
    private Integer nodeCount;
    /**
     * 人员日优先状态：1请假 2外出 3出差 4正常 5异常 6无需打卡（休息日/节假日）。
     */
    private Integer dayStatus;
    private Integer dayExceptionType;

    /**
     * 已保存日期类型是否为工作日，不因请假、加班或打卡豁免改变。
     *
     * <p>已归组人员的月应出勤使用考勤组整月排班；该字段供未归组来源及日分类使用。</p>
     */
    private Integer dueFlag;

    private Integer lateCount;
    private Integer severeLateCount;
    private Integer absentLateCount;
    private Integer earlyLeaveCount;
    private Integer missingCount;
    private Integer punchFlag;
    private Integer attendanceMinutes;

    /**
     * 是否计入实际出勤日：0否1是，读取日结果资格，不由打卡分钟推导。
     */
    @ApiModelProperty("是否计入实际出勤日：0否1是，依据缺失为空")
    private Integer actualAttendanceFlag;

    @ApiModelProperty("仅承载已通过申请的确认投影，无正式日结果，不计入出勤及异常")
    private Boolean applicationFactOnly;
    private Integer lateMinutes;
    private Integer earlyMinutes;
    private Integer leaveMinutes;
    private Integer outMinutes;
    private Integer travelMinutes;
    private Integer overtimeMinutes;
    private Integer source;
    @ApiModelProperty("考勤发生时的班次说明；导入数据保留来源班次原文（含时间或休息），来源未提供时为空")
    private String shiftName;
    @ApiModelProperty("日结果对应的冻结考勤组版本ID，仅内部生成快照使用")
    private Long targetGroupVersionId;
    /**
     * 日结果实际计算的班次版本。
     */
    @ApiModelProperty("已计算实际班次版本ID")
    private Long shiftVersionId;
    @ApiModelProperty("第1段实际上班打卡时间")
    private Date on1ActualTime;
    @ApiModelProperty("第1段实际下班打卡时间")
    private Date off1ActualTime;
    @ApiModelProperty("第2段实际上班打卡时间")
    private Date on2ActualTime;
    @ApiModelProperty("第2段实际下班打卡时间")
    private Date off2ActualTime;
    @ApiModelProperty("第3段实际上班打卡时间")
    private Date on3ActualTime;
    @ApiModelProperty("第3段实际下班打卡时间")
    private Date off3ActualTime;

    private Date updateTime;
    @ApiModelProperty("完整打卡节点JSON，仅含应打时间、实际时间、方向、场景及结果")
    private String punchNodesJson;
    @ApiModelProperty("班次应打时间摘要，含跨日日期")
    private String shiftScheduledText;
    @ApiModelProperty("节假日名称快照；空串表示本日无节假日，null表示历史未留存")
    private String holidayName;
    @ApiModelProperty("当日出差半日数，null表示历史未留存")
    private Integer travelHalfDays;
}
