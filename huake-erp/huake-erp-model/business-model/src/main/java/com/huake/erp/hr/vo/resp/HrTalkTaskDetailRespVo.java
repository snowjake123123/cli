package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 面谈任务详情响应（含风险裁剪标志与自动来源）
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkTaskDetailRespVo", description = "面谈任务详情响应")
public class HrTalkTaskDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("面谈编号 MT-yyMMdd-NNN")
    private String code;

    @ApiModelProperty("面谈状态: 1 待面谈 2 进行中 3 待确认 4 已完成 5 已取消")
    private Integer status;

    @ApiModelProperty("面谈状态名称")
    private String statusName;

    @ApiModelProperty("面谈场景: 1-11")
    private Integer scene;

    @ApiModelProperty("面谈场景名称")
    private String sceneName;

    @ApiModelProperty("被面谈人员工档案id")
    private Long intervieweeId;

    @ApiModelProperty("被面谈人姓名")
    private String intervieweeName;

    @ApiModelProperty("被面谈人账号id(未绑定账号为空)")
    private Long intervieweeUserId;

    @ApiModelProperty("被面谈人主岗部门id")
    private Long deptId;

    @ApiModelProperty("被面谈人主岗部门名称")
    private String deptName;

    @ApiModelProperty("主谈人账号id")
    private Long interviewerId;

    @ApiModelProperty("主谈人姓名")
    private String interviewerName;

    /**
     * 已保存被面谈人使用任务快照，此兼容状态标记固定为0。
     */
    @ApiModelProperty("被面谈人快照状态标记，固定为0，不跟随员工档案变化")
    private Integer intervieweeStatus;

    /**
     * 已保存部门使用任务快照，此兼容状态标记固定为0。
     */
    @ApiModelProperty("所属部门快照状态标记，固定为0，不跟随部门资料变化")
    private Integer deptStatus;

    @ApiModelProperty("主谈人账号状态: 0 正常 1 已禁用 2 已删除(R-13 查看态标记,已完成/已取消恒为 0)")
    private Integer interviewerStatus;

    @ApiModelProperty("计划开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date planStartTime;

    @ApiModelProperty("计划结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date planEndTime;

    @ApiModelProperty("实际开始时间(未开始为空)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date actualStartTime;

    @ApiModelProperty("实际结束时间(未结束为空)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date actualEndTime;

    @ApiModelProperty("面谈地点")
    private String place;

    @ApiModelProperty("面谈记录富文本")
    private String recordContent;

    /**
     * 风险仅向具备任务业务操作资格的非被面谈人展示，与修改按钮权限及任务状态无关。
     */
    @ApiModelProperty("高风险: 0 否 1 是(无业务操作资格或被面谈人视角置空)")
    private Integer highRisk;

    @ApiModelProperty("需要签字确认: 0 否 1 是(被面谈人/旁听人视角置空)")
    private Integer needSign;

    @ApiModelProperty("隐藏更多设置(被面谈人/旁听人视角为true)")
    private Boolean hideMoreSetting;

    @ApiModelProperty("当前用户签字角色: 0 无 1 被面谈人 2 主谈人")
    private Integer mySignRole;

    @ApiModelProperty("取消原因")
    private String cancelReason;

    @ApiModelProperty("取消操作人账号id")
    private Long cancelBy;

    @ApiModelProperty("自动生成规则id(人工任务为空)")
    private Long triggerRuleId;

    @ApiModelProperty("触发申请: 1 入职申请 2 转正申请 3 晋升调动申请 4 离职申请 5 绩改申请(人工任务为空)")
    private Integer triggerApply;

    @ApiModelProperty("触发申请单id(自动任务)")
    private String triggerApplyId;

    /**
     * 业务触发日期：入职为审批完成档案处理日期，其余为提交日期，人工任务为空。
     */
    @ApiModelProperty("面谈业务触发日期(人工任务为空)")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date baseDate;

    @ApiModelProperty("被面谈人是否已签字(待确认阶段取消按钮依据)")
    private Boolean intervieweeSigned;

    @ApiModelProperty("被面谈人员工档案(员工档案tab只读展示)")
    private HrTalkIntervieweeFileVo intervieweeFile;

    @ApiModelProperty("创建人账号id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("旁听人集合")
    private List<HrTalkAttendeeVo> attendees;

    @ApiModelProperty("关联对象集合(含编码与标题)")
    private List<HrTalkRelationRespVo> relations;

    /**
     * 当前用户为本任务参与人且无更高编辑资格时只读
     */
    @ApiModelProperty("当前用户是否因旁听人身份只读")
    private Boolean attendeeReadOnly;

    @ApiModelProperty("当前用户是否有编辑权限(详情按钮依据)")
    private Boolean editPermission;

    /**
     * 状态切换及取消资格，包含创建人和主谈人的直属/分属上级链，另受状态与签字限制
     */
    @ApiModelProperty("当前用户是否有取消业务资格(创建人及其上级链、主谈人及其上级链或组织总经理，另受状态与签字限制)")
    private Boolean cancelPermission;
}
