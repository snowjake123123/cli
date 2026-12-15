package com.huake.erp.co.vo.resp.report;

import com.huake.erp.co.vo.req.report.CoWrRuleCcVo;
import com.huake.erp.co.vo.req.report.CoWrRuleChainVo;
import com.huake.erp.co.vo.req.report.CoWrRuleScopeVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-规则详情返回数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRuleDetailRespVo", description = "工作报告中心-规则详情返回数据")
public class CoWrRuleDetailRespVo implements Serializable {

    @ApiModelProperty("规则ID")
    private Long ruleId;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("规则名称")
    private String ruleName;

    @ApiModelProperty("报告类型")
    private Integer reportType;

    @ApiModelProperty("提交截止偏移天数")
    private Integer deadlineOffsetDays;

    @ApiModelProperty("提交截止时分 HH:mm")
    private String deadlineTime;

    @ApiModelProperty("自动归档天数")
    private Integer autoArchiveDays;

    @ApiModelProperty("提交方式（逗号分隔）")
    private String submitModes;

    @ApiModelProperty("允许主文件格式（逗号分隔）")
    private String allowFileTypes;

    @ApiModelProperty("主文件大小上限(MB)")
    private Integer primaryFileMaxMb;

    @ApiModelProperty("附加附件单文件上限(MB)")
    private Integer attachMaxMb;

    @ApiModelProperty("绑定审批流程模型ID（项目方案规则）")
    private Long flowModelId;

    @ApiModelProperty("绑定审批流程名称（项目方案规则）")
    private String flowModelName;

    @ApiModelProperty("提醒节点（逗号分隔）")
    private String remindNodes;

    @ApiModelProperty("逾期提醒间隔(小时)")
    private Integer overdueIntervalHours;

    @ApiModelProperty("逾期提醒最大次数")
    private Integer overdueMaxTimes;

    @ApiModelProperty("状态 0停用 1启用")
    private Integer status;

    @ApiModelProperty("规则版本")
    private Integer ruleVersion;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("适用范围明细")
    private List<CoWrRuleScopeVo> scopeList;

    @ApiModelProperty("汇报链明细")
    private List<CoWrRuleChainVo> chainList;

    @ApiModelProperty("抄送人明细")
    private List<CoWrRuleCcVo> ccList;
}
