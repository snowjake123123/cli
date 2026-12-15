package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 考勤记录分页项。
 *
 * <p>固定段列按班次时段序号投影，未使用的段为空。详见
 * 《人员日结果固定段字段改造方案-v1.0.md》。</p>
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@ApiModel("考勤记录分页项")
public class HrAttRecordPageRespVo {
    /**
     * 人员日结果ID。
     */
    @ApiModelProperty("人员日结果ID")
    private Long id;
    /**
     * 员工档案ID，用于指定日详情和申请查询。
     */
    @ApiModelProperty("员工档案ID，用于指定日详情和申请查询")
    private Long employeeId;
    /**
     * 组织用户ID，区别于员工档案ID。
     */
    @ApiModelProperty("组织用户ID，区别于员工档案ID")
    private Long userId;
    /**
     * 业务日员工工号快照。
     */
    @ApiModelProperty("业务日员工工号快照")
    private String employeeNo;
    /**
     * 业务日员工姓名快照。
     */
    @ApiModelProperty("业务日员工姓名快照")
    private String employeeName;
    /**
     * 业务日所属部门ID快照。
     */
    @ApiModelProperty("业务日所属部门ID快照")
    private Long deptId;
    /**
     * 业务日所属部门名称快照。
     */
    @ApiModelProperty("业务日所属部门名称快照")
    private String deptName;
    /**
     * 考勤业务日期，按上海时区业务日定义。
     */
    @ApiModelProperty("考勤业务日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date attendanceDate;
    /**
     * 该业务日有效节点数量，不等于固定班次段数。
     */
    @ApiModelProperty("该业务日有效节点数量，不等于固定班次段数")
    private Integer nodeCount;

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
     * 迟到节点次数。
     */
    @ApiModelProperty("迟到节点次数")
    private Integer lateCount;
    /**
     * 严重迟到节点次数。
     */
    @ApiModelProperty("严重迟到节点次数")
    private Integer severeLateCount;
    /**
     * 旷工迟到节点次数。
     */
    @ApiModelProperty("旷工迟到节点次数")
    private Integer absentLateCount;
    /**
     * 早退节点次数。
     */
    @ApiModelProperty("早退节点次数")
    private Integer earlyLeaveCount;
    /**
     * 缺卡节点次数。
     */
    @ApiModelProperty("缺卡节点次数")
    private Integer missingCount;
    /**
     * 是否存在打卡事实：0否 1是。
     */
    @ApiModelProperty("是否存在打卡事实：0否 1是")
    private Integer punchFlag;
    /**
     * 班次应出勤分钟数，扣除不计工时的休息，不扣申请；未知为空。
     */
    @ApiModelProperty("班次应出勤分钟数，扣除不计工时的休息，不扣申请；未知为空")
    private Integer dueMinutes;
    /**
     * 原始出勤分钟数，未知为空；展示使用attendanceDurationText。
     */
    @ApiModelProperty("原始出勤分钟数")
    private Integer attendanceMinutes;
    /**
     * 出勤时长展示文本，省略零值单位，原始时长为空或非正数时为空。
     */
    @ApiModelProperty("出勤时长展示文本，例如12 分钟、1 小时或1 小时 12 分")
    private String attendanceDurationText;
    /**
     * 迟到分钟数。
     */
    @ApiModelProperty("迟到分钟数")
    private Integer lateMinutes;
    /**
     * 早退分钟数。
     */
    @ApiModelProperty("早退分钟数")
    private Integer earlyMinutes;
    /**
     * 该业务日生效请假申请条数，同一申请多个覆盖片段只算一条。
     */
    @ApiModelProperty("请假申请条数")
    private Integer leaveApplyCount;
    /**
     * 该业务日生效外出申请条数。
     */
    @ApiModelProperty("外出申请条数")
    private Integer outApplyCount;
    /**
     * 该业务日生效出差申请条数。
     */
    @ApiModelProperty("出差申请条数")
    private Integer travelApplyCount;
    /**
     * 该业务日生效加班申请条数。
     */
    @ApiModelProperty("加班申请条数")
    private Integer overtimeApplyCount;

    /**
     * 当前行组织身份，内部快照装配使用，不接受客户端提供。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Long orgId;
    /**
     * 当前行租户身份，仅供内部快照身份核对。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Long tenantId;
    /**
     * 本业务日的申请查询结束边界，包含冻结班次次日结束时间，仅内存使用。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Date applyRangeEnd;

    /**
     * 日结果：1请假 2外出 3出差 4正常 5异常 6无需打卡（休息日/节假日）。
     */
    @ApiModelProperty("日结果：1请假 2外出 3出差 4正常 5异常 6无需打卡（休息日/节假日）")
    private Integer dayStatus;

    /**
     * 日结果异常类型：1旷工迟到 2严重迟到 3缺卡 4迟到 5早退，无异常为空。
     */
    @ApiModelProperty("日结果异常类型：1旷工迟到 2严重迟到 3缺卡 4迟到 5早退，无异常为空")
    private Integer dayExceptionType;

    /**
     * 日结果来源：1原生 2钉钉 3久火模板。
     */
    @ApiModelProperty("日结果来源：1原生 2钉钉 3久火模板")
    private Integer source;
    /**
     * 人员日结果CAS版本，人工调整提交时校验。
     */
    @ApiModelProperty("人员日结果CAS版本，人工调整提交时校验")
    private Integer version;

    /**
     * 当前节点或人员日采用的考勤组版本主键，不是稳定组主档ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

    /**
     * 已计算日期类型，仅供分页申请边界装配，不返回前端。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Integer dateType;

    /**
     * 已计算班次版本，仅供分页申请边界装配，不返回前端。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Long shiftVersionId;

    /**
     * 冻结公共日历性质，仅供分页申请边界装配，不返回前端。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Integer calendarDateKind;

    /**
     * 冻结公共节假日名称，仅供分页申请边界装配，不返回前端。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private String calendarHolidayName;
}
