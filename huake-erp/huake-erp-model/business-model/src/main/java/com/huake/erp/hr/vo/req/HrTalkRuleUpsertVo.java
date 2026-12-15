package com.huake.erp.hr.vo.req;

import com.huake.erp.hr.vo.resp.HrTalkCandidateUserVo;
import com.huake.erp.hr.vo.resp.HrTalkRuleScopeVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 面谈规则新增/编辑请求（触发申请 5 值/当天即时或偏移日生成/主谈人三选/范围单选 4 类型，GGXM-2771 重构）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkRuleUpsertVo", description = "面谈规则新增/编辑请求")
public class HrTalkRuleUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID(编辑必填,新增为空)")
    private Long id;

    @NotBlank(message = "规则名称不能为空")
    @Size(max = 50, message = "规则名称长度不能超过50")
    @ApiModelProperty("规则名称(限长50)")
    private String ruleName;

    @NotNull(message = "启用状态不能为空")
    @ApiModelProperty("启用状态: 1 启用 2 停用")
    private Integer enableStatus;

    @NotNull(message = "触发申请不能为空")
    @ApiModelProperty("触发申请: 1 入职申请 2 转正申请 3 晋升调动申请 4 离职申请 5 绩改申请")
    private Integer triggerApply;

    @NotNull(message = "计划时间类型不能为空")
    @ApiModelProperty("计划时间类型: 1 触发当天 2 触发后第N天")
    private Integer planTimeType;

    @ApiModelProperty("偏移天数N(类型2必填1-999,当天置0,服务端校验)")
    private Integer offsetDays;

    /**
     * 旧版兼容字段，不参与校验和任务生成；触发当天立即生成，偏移规则固定目标日 02:00。
     */
    @ApiModelProperty("旧版兼容字段，不参与校验和任务生成")
    private String planTime;

    @ApiModelProperty("旧版兼容字段；新规则不再使用该时刻")
    private String planTimeEnd;

    @NotNull(message = "面谈场景不能为空")
    @ApiModelProperty("面谈场景: 1-11(自动规则禁选绩改面谈,服务端校验)")
    private Integer scene;

    @ApiModelProperty("面谈模板id(按场景过滤启用模板,可空)")
    private Long templateId;

    @NotNull(message = "主谈人类型不能为空")
    @ApiModelProperty("主谈人类型: 1 直属主管 2 部门负责人 3 指定人员")
    private Integer interviewerType;

    @ApiModelProperty("部门负责人-配置部门id(类型2必填,服务端校验)")
    private Long interviewerDeptId;

    @ApiModelProperty("部门负责人-配置部门名称冗余")
    private String interviewerDeptName;

    @ApiModelProperty("指定人员账号id(类型3必填,服务端校验)")
    private Long interviewerUserId;

    @ApiModelProperty("指定人员姓名冗余")
    private String interviewerUserName;

    @ApiModelProperty("备选人员(多选,主谈人缺位时按选择顺序顶替)")
    private List<HrTalkCandidateUserVo> candidateUsers;

    @ApiModelProperty("默认高风险: 0 否 1 是")
    private Integer defaultHighRisk;

    @ApiModelProperty("默认需要签字确认: 0 否 1 是")
    private Integer defaultNeedSign;

    @NotNull(message = "适用范围类型不能为空")
    @ApiModelProperty("适用范围类型: 1 全部员工 2 指定部门 3 指定岗位 4 指定员工类型")
    private Integer scopeType;

    @ApiModelProperty("适用范围具体值(类型1为空集合,其余必填,服务端校验)")
    private List<HrTalkRuleScopeVo> scopes;
}
