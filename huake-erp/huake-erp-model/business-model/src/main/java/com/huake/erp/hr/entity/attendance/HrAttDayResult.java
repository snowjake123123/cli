package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.typehandler.HrAttBusinessDateTypeHandler;
import com.huake.erp.hr.typehandler.HrAttLocalDateTimeTypeHandler;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 员工每日考勤当前结果。
 *
 * <p>固定段列（on1..off3）为 {@code hr_att_day_node} 的物化投影，按班次时段
 * 的原班次端点取值；人工调整的槽结果优先保留，原节点与中途异常不被改写。
 * 详见《人员日结果固定段字段改造方案-v1.0.md》。</p>
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@TableName(value = "hr_att_day_result", autoResultMap = true)
@ApiModel("员工每日考勤结果")
public class HrAttDayResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织用户ID")
    private Long userId;

    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    @ApiModelProperty("员工工号快照")
    private String employeeNo;

    @ApiModelProperty("员工姓名快照")
    private String employeeName;

    @ApiModelProperty("部门ID快照")
    private Long deptId;

    @ApiModelProperty("部门名称快照")
    private String deptName;


    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("考勤日期")
    @TableField(typeHandler = HrAttBusinessDateTypeHandler.class)
    private Date attendanceDate;

    @ApiModelProperty("日期类型：1工作日 2休息日 3节假日")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer dateType;

    @ApiModelProperty("应打卡节点总数；固定列只覆盖班次第1~3时段")
    private Integer nodeCount;

    /**
     * 有效且未豁免打卡节点的最早窗口开始时间；无需要打卡节点时为空。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS, typeHandler = HrAttLocalDateTimeTypeHandler.class)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("有效需卡节点的最早窗口开始时间，无需打卡为空")
    private Date punchWindowStart;

    /**
     * 有效且未豁免打卡节点的最晚窗口结束时间；允许跨业务日，不代表连续可打卡。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS, typeHandler = HrAttLocalDateTimeTypeHandler.class)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("有效需卡节点的最晚窗口结束时间，无需打卡为空")
    private Date punchWindowEnd;

    /**
     * 是否计入应出勤日，工作日为1，休息日和节假日为0，日期性质不明时为空。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("是否计入应出勤日：0否1是，日期性质不明时为空")
    private Integer dueAttendanceFlag;

    /**
     * 是否计入实际出勤日，工作日按普通应打卡节点的有效证据，休假日按有效加班和加班卡。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("是否计入实际出勤日：0否1是，未来或依据缺失为空")
    private Integer actualAttendanceFlag;

    /**
     * 上班1应打卡时间；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS, typeHandler = HrAttLocalDateTimeTypeHandler.class)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("上班1应打卡时间")
    private Date on1ScheduledTime;

    /**
     * 上班1实际打卡时间；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS, typeHandler = HrAttLocalDateTimeTypeHandler.class)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("上班1实际打卡时间")
    private Date on1ActualTime;

    /**
     * 上班1打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("上班1打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常")
    private Integer on1Result;

    /**
     * 上班1是否管理员调整：0否 1是；段不存在为空；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("上班1是否管理员调整：0否 1是；段不存在为空")
    private Integer on1AdminAdjusted;

    /**
     * 下班1应打卡时间；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS, typeHandler = HrAttLocalDateTimeTypeHandler.class)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("下班1应打卡时间")
    private Date off1ScheduledTime;

    /**
     * 下班1实际打卡时间；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS, typeHandler = HrAttLocalDateTimeTypeHandler.class)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("下班1实际打卡时间")
    private Date off1ActualTime;

    /**
     * 下班1打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("下班1打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常")
    private Integer off1Result;

    /**
     * 下班1是否管理员调整：0否 1是；段不存在为空；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("下班1是否管理员调整：0否 1是；段不存在为空")
    private Integer off1AdminAdjusted;

    /**
     * 上班2应打卡时间；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS, typeHandler = HrAttLocalDateTimeTypeHandler.class)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("上班2应打卡时间")
    private Date on2ScheduledTime;

    /**
     * 上班2实际打卡时间；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS, typeHandler = HrAttLocalDateTimeTypeHandler.class)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("上班2实际打卡时间")
    private Date on2ActualTime;

    /**
     * 上班2打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("上班2打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常")
    private Integer on2Result;

    /**
     * 上班2是否管理员调整：0否 1是；段不存在为空；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("上班2是否管理员调整：0否 1是；段不存在为空")
    private Integer on2AdminAdjusted;

    /**
     * 下班2应打卡时间；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS, typeHandler = HrAttLocalDateTimeTypeHandler.class)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("下班2应打卡时间")
    private Date off2ScheduledTime;

    /**
     * 下班2实际打卡时间；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS, typeHandler = HrAttLocalDateTimeTypeHandler.class)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("下班2实际打卡时间")
    private Date off2ActualTime;

    /**
     * 下班2打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("下班2打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常")
    private Integer off2Result;

    /**
     * 下班2是否管理员调整：0否 1是；段不存在为空；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("下班2是否管理员调整：0否 1是；段不存在为空")
    private Integer off2AdminAdjusted;

    /**
     * 上班3应打卡时间；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS, typeHandler = HrAttLocalDateTimeTypeHandler.class)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("上班3应打卡时间")
    private Date on3ScheduledTime;

    /**
     * 上班3实际打卡时间；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS, typeHandler = HrAttLocalDateTimeTypeHandler.class)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("上班3实际打卡时间")
    private Date on3ActualTime;

    /**
     * 上班3打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("上班3打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常")
    private Integer on3Result;

    /**
     * 上班3是否管理员调整：0否 1是；段不存在为空；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("上班3是否管理员调整：0否 1是；段不存在为空")
    private Integer on3AdminAdjusted;

    /**
     * 下班3应打卡时间；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS, typeHandler = HrAttLocalDateTimeTypeHandler.class)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("下班3应打卡时间")
    private Date off3ScheduledTime;

    /**
     * 下班3实际打卡时间；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS, typeHandler = HrAttLocalDateTimeTypeHandler.class)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("下班3实际打卡时间")
    private Date off3ActualTime;

    /**
     * 下班3打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("下班3打卡结果：1请假 2外出 3出差 4旷工迟到 5严重迟到 6缺卡 7迟到 8早退 9正常")
    private Integer off3Result;

    /**
     * 下班3是否管理员调整：0否 1是；段不存在为空；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("下班3是否管理员调整：0否 1是；段不存在为空")
    private Integer off3AdminAdjusted;

    @ApiModelProperty("日结果：1请假 2外出 3出差 4正常 5异常 6无需打卡（休息日/节假日）")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer dayStatus;

    /**
     * 日结果异常类型：1旷工迟到 2严重迟到 3缺卡 4迟到 5早退，无异常为空；重算允许显式清空旧值。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("日结果异常类型：1旷工迟到 2严重迟到 3缺卡 4迟到 5早退，无异常为空")
    private Integer dayExceptionType;

    @ApiModelProperty("迟到节点数")
    private Integer lateCount;

    @ApiModelProperty("严重迟到节点数")
    private Integer severeLateCount;

    @ApiModelProperty("旷工迟到节点数")
    private Integer absentLateCount;

    @ApiModelProperty("早退节点数")
    private Integer earlyLeaveCount;

    @ApiModelProperty("缺卡节点数")
    private Integer missingCount;

    @ApiModelProperty("是否有有效打卡：0否 1是")
    private Integer punchFlag;

    /**
     * 班次应出勤分钟数，扣除不计工时的休息，不扣申请；未知为空。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("班次应出勤分钟数，扣除不计工时的休息，不扣申请；未知为空")
    private Integer dueMinutes;

    /**
     * 实际出勤分钟数，工作日为班次内在岗分钟，非工作日计入出勤时采用有效加班分钟。
     */
    @ApiModelProperty("实际出勤分钟数，原生非工作日按有效加班；外部优先采用来源工作时长")
    @TableField(insertStrategy = FieldStrategy.ALWAYS, updateStrategy = FieldStrategy.ALWAYS)
    private Integer attendanceMinutes;

    @ApiModelProperty("迟到分钟数")
    @TableField(insertStrategy = FieldStrategy.ALWAYS)
    private Integer lateMinutes;

    @ApiModelProperty("早退分钟数")
    @TableField(insertStrategy = FieldStrategy.ALWAYS)
    private Integer earlyMinutes;

    @ApiModelProperty("请假分钟数")
    @TableField(insertStrategy = FieldStrategy.ALWAYS)
    private Integer leaveMinutes;

    @ApiModelProperty("外出分钟数")
    @TableField(insertStrategy = FieldStrategy.ALWAYS)
    private Integer outMinutes;

    @ApiModelProperty("出差分钟数")
    @TableField(insertStrategy = FieldStrategy.ALWAYS)
    private Integer travelMinutes;

    @ApiModelProperty("加班分钟数")
    @TableField(insertStrategy = FieldStrategy.ALWAYS)
    private Integer overtimeMinutes;


    @ApiModelProperty("结果来源：1原生 2钉钉 3久火模板")
    private Integer source;

    @ApiModelProperty("外部导入批次ID")
    private Long sourceBatchId;

    @Version
    @ApiModelProperty("乐观锁版本")
    private Integer version;

    @ApiModelProperty(value = "创建人ID", hidden = true)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    private Date createTime;

    @ApiModelProperty(value = "修改人ID", hidden = true)
    private Long updateBy;

    @ApiModelProperty(value = "修改时间", hidden = true)
    private Date updateTime;

    /**
     * 本行已计算结果采用的组快照引用。
     *
     * <p>与节点、日结果在配置重算成功时同事务切换；历史日期的引用冻结。
     * 组版本与班次版本不可变，可从本引用还原同日较早计算采用的内容。</p>
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "已计算结果采用的组快照引用（内部字段，不返回前端）", hidden = true)
    private Long groupVersionId;

    /**
     * 该员工该业务日当前权威目标快照引用，可空。
     *
     * <p>配置生效/归属变化时与归属保存及 Outbox 登记同事务更新，不提前修改
     * {@link #groupVersionId}、六槽或汇总。它只表达目标配置，
     * 不新增待算状态、请求号、完成水位或目标修订号（方案 3.3）。</p>
     *
     * <p>为空表示该日明确未归组；目标行缺失则是缺少可信依据，不能解释成未归组。</p>
     */
    @ApiModelProperty(value = "该业务日权威目标快照引用（内部字段，不返回前端）", hidden = true)
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private Long targetGroupVersionId;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "租户ID", hidden = true)
    private Long tenantId;
    /**
     * 已计算日规则的实际班次版本；历史重算不重新套用最新日历。
     */
    @ApiModelProperty("已计算的实际班次版本ID")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long shiftVersionId;
    /**
     * 本业务日原始公共日历性质：1节假日 2调休上班日 3休息日，空为普通日。
     */
    @ApiModelProperty("冻结的公共日历性质：1节假日 2调休上班日 3休息日，空为普通日")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer calendarDateKind;
    /**
     * 本业务日公共节假日名称，冻结以保留历史确认展示。
     */
    @ApiModelProperty("冻结的公共节假日名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String calendarHolidayName;
}
