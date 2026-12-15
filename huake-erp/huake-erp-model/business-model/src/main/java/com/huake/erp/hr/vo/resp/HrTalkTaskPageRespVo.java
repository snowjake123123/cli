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

/**
 * 面谈任务分页列表响应
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkTaskPageRespVo", description = "面谈任务分页列表响应")
public class HrTalkTaskPageRespVo implements Serializable {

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

    @ApiModelProperty("被面谈人姓名")
    private String intervieweeName;

    @ApiModelProperty("被面谈人账号id(风险裁剪判定用,未绑定为空)")
    private Long intervieweeUserId;

    @ApiModelProperty("被面谈人主岗部门名称")
    private String deptName;

    @ApiModelProperty("主谈人姓名")
    private String interviewerName;

    @ApiModelProperty(hidden = true)
    private Long interviewerId;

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
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date planStartTime;

    @ApiModelProperty("计划结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date planEndTime;

    @ApiModelProperty("实际开始时间(未开始为空)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date actualStartTime;

    @ApiModelProperty("实际结束时间(未结束为空)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date actualEndTime;

    @ApiModelProperty("面谈地点")
    private String place;

    /**
     * 风险仅向具备任务业务操作资格的非被面谈人展示，与修改按钮权限及任务状态无关。
     */
    @ApiModelProperty("高风险: 0 否 1 是(无业务操作资格或被面谈人视角置空)")
    private Integer highRisk;

    @ApiModelProperty("需要签字确认: 0 否 1 是(行内完成/提交确认动作依据,被面谈人/旁听人视角置空)")
    private Integer needSign;

    @ApiModelProperty("是否逾期(plan_end_time已过且状态未终)")
    private Boolean overdue;

    @ApiModelProperty("创建人账号id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    /**
     * 创建时间（列表仅展示日期，UI 图 2026-09）
     */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    /**
     * 当前用户为本任务参与人且无更高编辑资格时只读
     */
    @ApiModelProperty("当前用户是否因旁听人身份只读")
    private Boolean attendeeReadOnly;

    @ApiModelProperty("当前用户是否有编辑权限(列表行内按钮依据)")
    private Boolean editPermission;

    @ApiModelProperty("当前用户是否有取消业务权限")
    private Boolean cancelPermission;

    /**
     * 删除身份：创建人及其直属/分属上级链 ∪ 主谈人及其直属/分属上级链 ∪ 组织总经理，纯旁听人无权限
     */
    @ApiModelProperty("当前用户是否有删除业务权限(列表删除前置提示依据)")
    private Boolean deletePermission;

    @ApiModelProperty("被面谈人是否已签字")
    private Boolean intervieweeSigned;
}
