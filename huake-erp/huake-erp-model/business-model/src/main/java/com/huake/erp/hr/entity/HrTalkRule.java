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
 * 面谈自动生成规则表
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_talk_rule")
@ApiModel(value = "HrTalkRule对象", description = "面谈自动生成规则表")
public class HrTalkRule extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 规则名称
     */
    @TableField("rule_name")
    @ApiModelProperty("规则名称")
    private String ruleName;

    /**
     * 启用状态: 1 启用 2 停用
     */
    @TableField("enable_status")
    @ApiModelProperty("启用状态: 1 启用 2 停用")
    private Integer enableStatus;

    /**
     * 最近一次启用时间（跑批判定"规则启用前已完成的触发申请不补生成"的基准；NULL 不限制，兼容存量规则）
     */
    @TableField("enable_time")
    @ApiModelProperty("最近一次启用时间(跑批启用前申请不补生成判定基准)")
    private Date enableTime;

    /**
     * 触发申请: 1 入职申请 2 转正申请 3 晋升调动申请 4 离职申请 5 绩改申请（本期无数据源预留）
     */
    @TableField("trigger_apply")
    @ApiModelProperty("触发申请: 1 入职申请 2 转正申请 3 晋升调动申请 4 离职申请 5 绩改申请(本期无数据源预留)")
    private Integer triggerApply;

    /**
     * 计划时间类型: 1 触发当天 2 触发后第N天
     */
    @TableField("plan_time_type")
    @ApiModelProperty("计划时间类型: 1 触发当天 2 触发后第N天")
    private Integer planTimeType;

    /**
     * 偏移天数N（计划时间类型=2时必填，1-999，提交日为第0天；当天置0）
     */
    @TableField("offset_days")
    @ApiModelProperty("偏移天数N(计划时间类型=2时必填,1-999,提交日为第0天;当天置0)")
    private Integer offsetDays;

    /**
     * 旧版兼容字段，不参与校验和任务生成；触发当天立即生成，偏移规则固定目标日 02:00。
     */
    @TableField("plan_time")
    @ApiModelProperty("旧版兼容字段，不参与校验和任务生成")
    private String planTime;

    /**
     * 旧版兼容字段，不参与新规则校验和任务生成。
     */
    @TableField("plan_time_end")
    @ApiModelProperty("旧版兼容字段")
    private String planTimeEnd;

    /**
     * 面谈场景: 1-7 同 HrTalkSceneEnum
     */
    @TableField("scene")
    @ApiModelProperty("面谈场景: 1-7 同 HrTalkSceneEnum")
    private Integer scene;

    /**
     * 面谈模板id（可空，生成时快照提纲，容错）
     */
    @TableField("template_id")
    @ApiModelProperty("面谈模板id(可空,生成时快照提纲,容错)")
    private Long templateId;

    /**
     * 主谈人类型: 1 直属主管 2 部门负责人 3 指定人员
     */
    @TableField("interviewer_type")
    @ApiModelProperty("主谈人类型: 1 直属主管 2 部门负责人 3 指定人员")
    private Integer interviewerType;

    /**
     * 部门负责人-配置部门id（类型2必填，取该部门负责人）
     */
    @TableField("interviewer_dept_id")
    @ApiModelProperty("部门负责人-配置部门id(类型2必填,取该部门负责人)")
    private Long interviewerDeptId;

    /**
     * 部门负责人-配置部门名称冗余
     */
    @TableField("interviewer_dept_name")
    @ApiModelProperty("部门负责人-配置部门名称冗余")
    private String interviewerDeptName;

    /**
     * 指定人员账号id（类型3必填）
     */
    @TableField("interviewer_user_id")
    @ApiModelProperty("指定人员账号id(类型3必填)")
    private Long interviewerUserId;

    /**
     * 指定人员姓名冗余
     */
    @TableField("interviewer_user_name")
    @ApiModelProperty("指定人员姓名冗余")
    private String interviewerUserName;

    /**
     * 备选人员JSON数组[{"userId":1,"userName":"x"}]，主谈人缺位时按序顶替
     */
    @TableField("candidate_users")
    @ApiModelProperty("备选人员JSON数组,主谈人缺位时按序顶替")
    private String candidateUsers;

    /**
     * 默认高风险: 0 否 1 是（自动任务初始值）
     */
    @TableField("default_high_risk")
    @ApiModelProperty("默认高风险: 0 否 1 是(自动任务初始值)")
    private Integer defaultHighRisk;

    /**
     * 默认需要签字确认: 0 否 1 是（自动任务初始值）
     */
    @TableField("default_need_sign")
    @ApiModelProperty("默认需要签字确认: 0 否 1 是(自动任务初始值)")
    private Integer defaultNeedSign;

    /**
     * 适用范围类型: 1 全部员工 2 指定部门 3 指定岗位 4 指定员工类型
     */
    @TableField("scope_type")
    @ApiModelProperty("适用范围类型: 1 全部员工 2 指定部门 3 指定岗位 4 指定员工类型")
    private Integer scopeType;

    /**
     * 最近一次跑批生成时间（审计）
     */
    @TableField("last_generate_time")
    @ApiModelProperty("最近一次跑批生成时间(审计)")
    private Date lastGenerateTime;

    /**
     * 组织id
     */
    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
