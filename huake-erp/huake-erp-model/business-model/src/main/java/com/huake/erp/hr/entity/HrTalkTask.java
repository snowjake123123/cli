package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 面谈任务主表
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_talk_task")
@ApiModel(value = "HrTalkTask对象", description = "面谈任务主表")
public class HrTalkTask extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 面谈编号 MT-yyMMdd-NNN
     */
    @TableField("code")
    @ApiModelProperty("面谈编号 MT-yyMMdd-NNN")
    private String code;

    /**
     * 面谈状态: 1 待面谈 2 进行中 3 待确认 4 已完成 5 已取消
     */
    @TableField("status")
    @ApiModelProperty("面谈状态: 1 待面谈 2 进行中 3 待确认 4 已完成 5 已取消")
    private Integer status;

    /**
     * 面谈场景: 1 入职指导 2 试用复盘 3 转正面谈 4 绩效面谈 5 绩改面谈 6 晋升面谈 7 调岗面谈 8 降职面谈 9 离职面谈 10 合同续约面谈 11 员工关怀面谈
     */
    @TableField("scene")
    @ApiModelProperty("面谈场景: 1 入职指导 2 试用复盘 3 转正面谈 4 绩效面谈 5 绩改面谈 6 晋升面谈 7 调岗面谈 8 降职面谈 9 离职面谈 10 合同续约面谈 11 员工关怀面谈")
    private Integer scene;

    /**
     * 被面谈人员工档案id
     */
    @TableField("interviewee_id")
    @ApiModelProperty("被面谈人员工档案id")
    private Long intervieweeId;

    /**
     * 被面谈人姓名冗余
     */
    @TableField("interviewee_name")
    @ApiModelProperty("被面谈人姓名冗余")
    private String intervieweeName;

    /**
     * 被面谈人账号id（档案user_id换算，未绑定账号为空）
     */
    @TableField("interviewee_user_id")
    @ApiModelProperty("被面谈人账号id(档案user_id换算,未绑定账号为空)")
    private Long intervieweeUserId;

    /**
     * 被面谈人主岗部门id
     */
    @TableField("dept_id")
    @ApiModelProperty("被面谈人主岗部门id")
    private Long deptId;

    /**
     * 被面谈人主岗部门名称冗余
     */
    @TableField("dept_name")
    @ApiModelProperty("被面谈人主岗部门名称冗余")
    private String deptName;

    /**
     * 主谈人账号id
     */
    @TableField("interviewer_id")
    @ApiModelProperty("主谈人账号id")
    private Long interviewerId;

    /**
     * 主谈人姓名冗余
     */
    @TableField("interviewer_name")
    @ApiModelProperty("主谈人姓名冗余")
    private String interviewerName;

    /**
     * 计划开始时间
     */
    @TableField("plan_start_time")
    @ApiModelProperty("计划开始时间")
    private Date planStartTime;

    /**
     * 计划结束时间
     */
    @TableField("plan_end_time")
    @ApiModelProperty("计划结束时间")
    private Date planEndTime;

    /**
     * 实际开始时间（开始面谈写入）
     */
    @TableField("actual_start_time")
    @ApiModelProperty("实际开始时间(开始面谈写入)")
    private Date actualStartTime;

    /**
     * 实际结束时间（完成面谈/主谈人签字写入）
     */
    @TableField("actual_end_time")
    @ApiModelProperty("实际结束时间(完成面谈/主谈人签字写入)")
    private Date actualEndTime;

    /**
     * 面谈地点（自由文本，自动生成任务初始为空）
     */
    @TableField("place")
    @ApiModelProperty("面谈地点(自由文本,自动生成任务初始为空)")
    private String place;

    /**
     * 面谈记录富文本（含模板提纲快照）
     */
    @TableField("record_content")
    @ApiModelProperty("面谈记录富文本(含模板提纲快照)")
    private String recordContent;

    /**
     * 高风险: 0 否 1 是
     */
    @TableField("high_risk")
    @ApiModelProperty("高风险: 0 否 1 是")
    private Integer highRisk;

    /**
     * 需要签字确认: 0 否 1 是
     */
    @TableField("need_sign")
    @ApiModelProperty("需要签字确认: 0 否 1 是")
    private Integer needSign;

    /**
     * 取消原因（取消时必填）
     */
    @TableField("cancel_reason")
    @ApiModelProperty("取消原因(取消时必填)")
    private String cancelReason;

    /**
     * 取消操作人账号id
     */
    @TableField("cancel_by")
    @ApiModelProperty("取消操作人账号id")
    private Long cancelBy;

    /**
     * 自动生成规则id（人工任务为空）
     */
    @TableField("trigger_rule_id")
    @ApiModelProperty("自动生成规则id(人工任务为空)")
    private Long triggerRuleId;

    /**
     * 触发申请: 1 入职申请 2 转正申请 3 晋升调动申请 4 离职申请 5 绩改申请（人工任务为空）
     */
    @TableField("trigger_apply")
    @ApiModelProperty("触发申请: 1 入职申请 2 转正申请 3 晋升调动申请 4 离职申请 5 绩改申请(人工任务为空)")
    private Integer triggerApply;

    /**
     * 触发申请单id（自动任务，按申请单幂等）
     */
    @TableField("trigger_apply_id")
    @ApiModelProperty("触发申请单id(自动任务,按申请单幂等)")
    private String triggerApplyId;

    /**
     * 业务触发日期：入职为审批完成档案处理日期，其余为提交日期，人工任务为空。
     */
    @TableField("base_date")
    @ApiModelProperty("面谈业务触发日期(人工任务为空)")
    private Date baseDate;

    /**
     * 生成时命中的规则适用范围快照文本（自动任务专用，规则后续修改不回写；人工任务为空）
     */
    @TableField("trigger_scope_text")
    @ApiModelProperty("生成时命中的规则适用范围快照文本(自动任务专用,人工任务为空)")
    private String triggerScopeText;

    /**
     * 组织id
     */
    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 创建人姓名冗余（真实列，遮蔽 BaseModel 的非持久化 createName）
     */
    @TableField("create_name")
    @ApiModelProperty("创建人姓名冗余")
    private String createName;
}
