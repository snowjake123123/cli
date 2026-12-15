package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 考勤确认内容快照，sendTimes=0 为工作底稿。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@TableName("hr_att_confirm_snapshot")
@ApiModel("考勤确认内容快照")
public class HrAttConfirmSnapshot implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("导出证据协议版本，空表示旧数据未完整留存")
    private Integer exportEvidenceVersion;
    @ApiModelProperty("组织名称快照")
    private String orgName;
    @ApiModelProperty("确认单名称快照")
    private String confirmName;
    @ApiModelProperty("数据截止时间快照")
    private Date dataDeadline;
    @ApiModelProperty("本次发送原计划自动确认时间，未启用为空")
    private Date planAutoConfirmTime;
    @ApiModelProperty("完整节点及逐日证据摘要，历史为空时不参与新协议差异判断")
    private String exportEvidenceHash;
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;
    @ApiModelProperty("确认单ID（hr_att_confirm.id）")
    private Long confirmId;
    @ApiModelProperty("人员确认单ID（hr_att_confirm_employee.id）")
    private Long confirmEmployeeId;
    @ApiModelProperty("组织用户ID（业务主体锚点）")
    private Long userId;
    @ApiModelProperty("员工档案ID（可能为空）")
    private Long employeeId;
    @ApiModelProperty("员工工号快照")
    private String employeeNo;
    @ApiModelProperty("员工姓名快照")
    private String employeeName;
    @ApiModelProperty("部门ID快照（主部门）")
    private Long deptId;
    @ApiModelProperty("部门名称快照")
    private String deptName;
    @ApiModelProperty("考勤月份，格式 YYYY-MM")
    private String statMonth;
    @ApiModelProperty("发送次数：0为本人员确认单的唯一未发送底稿，正整数为已发送版本")
    private Integer sendTimes;
    @ApiModelProperty("快照来源：1系统生成 2管理员导入修订；底稿才可能是 2，已发送版本恒为 1")
    private Integer snapshotType;
    @ApiModelProperty("该底稿实际采用的导入修订批次ID，发送时一并冻结；系统底稿为空")
    private Long revisionId;
    @ApiModelProperty("班次及实际打卡证据SHA-256；未采集证据摘要时为空，不参与证据差异判断")
    private String evidenceHash;
    @ApiModelProperty("应出勤天数")
    private Integer needAttendDays;
    @ApiModelProperty("实际出勤天数")
    private Integer actualAttendDays;
    @ApiModelProperty("平均工时，单位分钟")
    private Integer avgWorkMinutes;
    @ApiModelProperty("有效出勤总分钟")
    private Integer attendMinutes;
    @ApiModelProperty("休息天数")
    private Integer restDays;
    @ApiModelProperty("打卡天数")
    private Integer punchDays;
    @ApiModelProperty("正常天数")
    private Integer normalDays;
    @ApiModelProperty("异常天数")
    private Integer abnormalDays;
    @ApiModelProperty("全天假勤天数")
    private Integer fullLeaveDays;
    @ApiModelProperty("无需打卡天数")
    private Integer noNeedDays;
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
    @ApiModelProperty("外勤打卡次数")
    private Integer fieldPunchCount;
    @ApiModelProperty("补卡次数")
    private Integer patchCount;
    @ApiModelProperty("外出分钟数")
    private Integer outMinutes;
    @ApiModelProperty("出差半日数，最小 1 表示 0.5 天")
    private Integer travelHalfDays;
    @ApiModelProperty("加班分钟数")
    private Integer overtimeMinutes;
    @ApiModelProperty("请假申请单数")
    private Integer leaveApplyCount;
    @ApiModelProperty("外出申请单数")
    private Integer outApplyCount;
    @ApiModelProperty("出差申请单数")
    private Integer travelApplyCount;
    @ApiModelProperty("加班申请单数")
    private Integer overtimeApplyCount;
    @ApiModelProperty("本快照的内容哈希，与当前正式考勤重算结果比对以判定是否发生实际差异")
    private String contentHash;
    @ApiModelProperty("内容哈希协议：1历史算法 2固定业务日期和有序字段；旧记录为空按1处理")
    private Integer hashVersion;
    @ApiModelProperty("生成底稿时的正式考勤展示哈希，人工修订不覆盖")
    private String sourceContentHash;
    @ApiModelProperty("生成本快照时的正式考勤数据时间")
    private Date dataTime;
    @ApiModelProperty("创建人ID，系统生成为空")
    private Long createBy;
    @ApiModelProperty("创建时间")
    private Date createTime;
    @ApiModelProperty("修改人ID")
    private Long updateBy;
    @ApiModelProperty("修改时间")
    private Date updateTime;
    @ApiModelProperty("组织ID")
    private Long orgId;
    @ApiModelProperty("租户ID")
    private Long tenantId;
}
