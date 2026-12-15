package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.Date;
import lombok.Getter;
import lombok.Setter;

/**
 * 已保存的人员日结果摘要，指定日详情同时返回三段固定槽。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("已保存的人员日结果摘要，指定日详情包含固定槽")
public class HrAttRecordDaySummaryRespVo {

    /**
     * 指定业务日日结果采用的考勤组版本ID。
     */
    @ApiModelProperty("考勤组版本ID，指定日详情返回")
    private Long groupVersionId;

    /**
     * 上班1应打卡时间。
     */
    @ApiModelProperty("上班1应打卡时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date on1ScheduledTime;
    /**
     * 上班1实际打卡时间。
     */
    @ApiModelProperty("上班1实际打卡时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date on1ActualTime;
    /**
     * 上班1打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常。
     */
    @ApiModelProperty("上班1打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常")
    private Integer on1Result;

    /**
     * 上班1结果展示文本，例如严重迟到42分钟；无结果时为空。
     */
    @ApiModelProperty("上班1结果展示文本")
    private String on1ResultText;
    /**
     * 上班1是否管理员调整：0否 1是；段不存在为空。
     */
    @ApiModelProperty("上班1是否管理员调整：0否 1是；段不存在为空")
    private Integer on1AdminAdjusted;

    /**
     * 下班1应打卡时间。
     */
    @ApiModelProperty("下班1应打卡时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date off1ScheduledTime;
    /**
     * 下班1实际打卡时间。
     */
    @ApiModelProperty("下班1实际打卡时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date off1ActualTime;
    /**
     * 下班1打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常。
     */
    @ApiModelProperty("下班1打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常")
    private Integer off1Result;

    /**
     * 下班1结果展示文本，例如严重迟到42分钟；无结果时为空。
     */
    @ApiModelProperty("下班1结果展示文本")
    private String off1ResultText;
    /**
     * 下班1是否管理员调整：0否 1是；段不存在为空。
     */
    @ApiModelProperty("下班1是否管理员调整：0否 1是；段不存在为空")
    private Integer off1AdminAdjusted;

    /**
     * 上班2应打卡时间。
     */
    @ApiModelProperty("上班2应打卡时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date on2ScheduledTime;
    /**
     * 上班2实际打卡时间。
     */
    @ApiModelProperty("上班2实际打卡时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date on2ActualTime;
    /**
     * 上班2打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常。
     */
    @ApiModelProperty("上班2打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常")
    private Integer on2Result;

    /**
     * 上班2结果展示文本，例如严重迟到42分钟；无结果时为空。
     */
    @ApiModelProperty("上班2结果展示文本")
    private String on2ResultText;
    /**
     * 上班2是否管理员调整：0否 1是；段不存在为空。
     */
    @ApiModelProperty("上班2是否管理员调整：0否 1是；段不存在为空")
    private Integer on2AdminAdjusted;

    /**
     * 下班2应打卡时间。
     */
    @ApiModelProperty("下班2应打卡时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date off2ScheduledTime;
    /**
     * 下班2实际打卡时间。
     */
    @ApiModelProperty("下班2实际打卡时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date off2ActualTime;
    /**
     * 下班2打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常。
     */
    @ApiModelProperty("下班2打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常")
    private Integer off2Result;

    /**
     * 下班2结果展示文本，例如严重迟到42分钟；无结果时为空。
     */
    @ApiModelProperty("下班2结果展示文本")
    private String off2ResultText;
    /**
     * 下班2是否管理员调整：0否 1是；段不存在为空。
     */
    @ApiModelProperty("下班2是否管理员调整：0否 1是；段不存在为空")
    private Integer off2AdminAdjusted;

    /**
     * 上班3应打卡时间。
     */
    @ApiModelProperty("上班3应打卡时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date on3ScheduledTime;
    /**
     * 上班3实际打卡时间。
     */
    @ApiModelProperty("上班3实际打卡时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date on3ActualTime;
    /**
     * 上班3打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常。
     */
    @ApiModelProperty("上班3打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常")
    private Integer on3Result;

    /**
     * 上班3结果展示文本，例如严重迟到42分钟；无结果时为空。
     */
    @ApiModelProperty("上班3结果展示文本")
    private String on3ResultText;
    /**
     * 上班3是否管理员调整：0否 1是；段不存在为空。
     */
    @ApiModelProperty("上班3是否管理员调整：0否 1是；段不存在为空")
    private Integer on3AdminAdjusted;

    /**
     * 下班3应打卡时间。
     */
    @ApiModelProperty("下班3应打卡时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date off3ScheduledTime;
    /**
     * 下班3实际打卡时间。
     */
    @ApiModelProperty("下班3实际打卡时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date off3ActualTime;
    /**
     * 下班3打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常。
     */
    @ApiModelProperty("下班3打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常")
    private Integer off3Result;

    /**
     * 下班3结果展示文本，例如严重迟到42分钟；无结果时为空。
     */
    @ApiModelProperty("下班3结果展示文本")
    private String off3ResultText;
    /**
     * 下班3是否管理员调整：0否 1是；段不存在为空。
     */
    @ApiModelProperty("下班3是否管理员调整：0否 1是；段不存在为空")
    private Integer off3AdminAdjusted;

    /**
     * 日结果ID，无结果时为空。
     */
    @ApiModelProperty("日结果ID，无结果时为空")
    private Long resultId;

    /**
     * 员工档案ID。
     */
    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    /**
     * 该日组织用户身份，仅供业务日配置装配，不暴露当前用户替换历史身份。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Long userId;

    /**
     * 该业务日员工姓名快照。
     */
    @ApiModelProperty("该业务日员工姓名快照")
    private String employeeName;

    /**
     * 该业务日部门ID快照。
     */
    @ApiModelProperty("该业务日部门ID快照")
    private Long deptId;

    /**
     * 该业务日部门名称快照。
     */
    @ApiModelProperty("该业务日部门名称快照")
    private String deptName;

    /**
     * 考勤业务日期，上海时区yyyy-MM-dd。
     */
    @ApiModelProperty("考勤业务日期，上海时区yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date attendanceDate;

    /**
     * 日结果来源：1原生 2钉钉 3久火模板。
     */
    @ApiModelProperty("日结果来源：1原生 2钉钉 3久火模板")
    private Integer source;

    /**
     * 人员日结果CAS版本。
     */
    @ApiModelProperty("人员日结果CAS版本")
    private Integer version;

    /**
     * 日状态：1请假 2外出 3出差 4正常 5异常 6无需打卡（休息日/节假日），未确定为空。
     */
    @ApiModelProperty("日状态：1请假 2外出 3出差 4正常 5异常 6无需打卡（休息日/节假日），未确定为空")
    private Integer dayStatus;

    /**
     * 冻结日期类型：1工作日 2休息日 3节假日。
     */
    @ApiModelProperty("冻结日期类型：1工作日 2休息日 3节假日")
    private Integer dateType;

    /**
     * 实际出勤日资格：0否1是；未来或依据缺失为空，不按实际打卡时长判断。
     */
    @ApiModelProperty("实际出勤日资格：0否1是，未来或依据缺失为空")
    private Integer actualAttendanceFlag;

    /**
     * 冻结公共日历性质：1节假日 2调休上班日 3休息日。
     */
    @ApiModelProperty("冻结公共日历性质：1节假日 2调休上班日 3休息日")
    private Integer calendarDateKind;

    /**
     * 冻结节假日名称。
     */
    @ApiModelProperty("冻结节假日名称")
    private String calendarHolidayName;

    /**
     * 异常：1旷工迟到 2严重迟到 3缺卡 4迟到 5早退。
     */
    @ApiModelProperty("异常：1旷工迟到 2严重迟到 3缺卡 4迟到 5早退")
    private Integer dayExceptionType;

    /**
     * 迟到次数。
     */
    @ApiModelProperty("迟到次数")
    private Integer lateCount;

    /**
     * 严重迟到次数。
     */
    @ApiModelProperty("严重迟到次数")
    private Integer severeLateCount;

    /**
     * 旷工迟到次数。
     */
    @ApiModelProperty("旷工迟到次数")
    private Integer absentLateCount;

    /**
     * 早退次数。
     */
    @ApiModelProperty("早退次数")
    private Integer earlyLeaveCount;

    /**
     * 缺卡次数。
     */
    @ApiModelProperty("缺卡次数")
    private Integer missingCount;

    /**
     * 班次应出勤分钟数，扣除不计工时的休息，不扣申请；未知为空。
     */
    @ApiModelProperty("班次应出勤分钟数，扣除不计工时的休息，不扣申请；未知为空")
    private Integer dueMinutes;

    /**
     * 实际在岗分钟数，不含加班；外部来源沿用导入值。
     */
    @ApiModelProperty("实际在岗分钟数，不含加班；外部来源沿用导入值")
    private Integer attendanceMinutes;

    /**
     * 请假分钟数。
     */
    @ApiModelProperty("请假分钟数")
    private Integer leaveMinutes;

    /**
     * 外出分钟数。
     */
    @ApiModelProperty("外出分钟数")
    private Integer outMinutes;

    /**
     * 出差分钟数。
     */
    @ApiModelProperty("出差分钟数")
    private Integer travelMinutes;

    /**
     * 加班分钟数。
     */
    @ApiModelProperty("加班分钟数")
    private Integer overtimeMinutes;

    /**
     * 沿用统计口径的应出勤标志，仅供月汇总。
     */
    @ApiModelProperty("沿用统计口径的应出勤标志，仅供月汇总")
    @JsonIgnore
    private Integer dueFlag;
}
