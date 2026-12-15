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
 * 面谈规则分页列表响应（GGXM-2771 重构：新口径字段集）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkRulePageRespVo", description = "面谈规则分页列表响应")
public class HrTalkRulePageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("规则名称")
    private String ruleName;

    @ApiModelProperty("启用状态: 1 启用 2 停用")
    private Integer enableStatus;

    @ApiModelProperty("启用状态名称")
    private String enableStatusName;

    @ApiModelProperty("触发申请: 1 入职申请 2 转正申请 3 晋升调动申请 4 离职申请 5 绩改申请")
    private Integer triggerApply;

    @ApiModelProperty("触发申请名称")
    private String triggerApplyName;

    @ApiModelProperty("计划时间类型: 1 触发当天 2 触发后第N天")
    private Integer planTimeType;

    @ApiModelProperty("偏移天数N")
    private Integer offsetDays;

    /**
     * 旧版兼容字段，不参与校验和任务生成；触发当天立即生成，偏移规则固定目标日 02:00。
     */
    @ApiModelProperty("旧版兼容字段，不参与校验和任务生成")
    private String planTime;

    @ApiModelProperty("旧版兼容字段")
    private String planTimeEnd;

    @ApiModelProperty("面谈场景: 1-11")
    private Integer scene;

    @ApiModelProperty("面谈场景名称")
    private String sceneName;

    @ApiModelProperty("面谈模板id")
    private Long templateId;

    @ApiModelProperty("面谈模板名称")
    private String templateName;

    @ApiModelProperty("主谈人类型: 1 直属主管 2 部门负责人 3 指定人员")
    private Integer interviewerType;

    @ApiModelProperty("主谈人类型名称")
    private String interviewerTypeName;

    @ApiModelProperty("部门负责人-配置部门id")
    private Long interviewerDeptId;

    @ApiModelProperty("部门负责人-配置部门名称")
    private String interviewerDeptName;

    @ApiModelProperty("配置部门状态: 0 正常 1 已禁用 2 已删除(R-13 查看态标记)")
    private Integer interviewerDeptStatus;

    @ApiModelProperty("指定人员账号id")
    private Long interviewerUserId;

    @ApiModelProperty("指定人员姓名")
    private String interviewerUserName;

    @ApiModelProperty("指定人员状态: 0 正常 1 已禁用 2 已删除(R-13 查看态标记)")
    private Integer interviewerUserStatus;

    @ApiModelProperty("备选人员集合(按序顶替)")
    private List<HrTalkCandidateUserVo> candidateUsers;

    @ApiModelProperty("默认高风险: 0 否 1 是")
    private Integer defaultHighRisk;

    @ApiModelProperty("默认需要签字确认: 0 否 1 是")
    private Integer defaultNeedSign;

    @ApiModelProperty("适用范围类型: 1 全部员工 2 指定部门 3 指定岗位 4 指定员工类型")
    private Integer scopeType;

    @ApiModelProperty("适用范围类型名称")
    private String scopeTypeName;

    @ApiModelProperty("最近一次跑批生成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date lastGenerateTime;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("适用范围具体值集合")
    private List<HrTalkRuleScopeVo> scopes;

    /**
     * 备选人员 JSON 原文（SQL 映射列，Service 反序列化为 candidateUsers 后无需对外）
     */
    @ApiModelProperty(hidden = true)
    private String candidateUsersJson;
}
