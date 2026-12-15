package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-规则保存参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRuleSaveReqVo", description = "工作报告中心-规则保存参数")
public class CoWrRuleSaveReqVo implements Serializable {

    @ApiModelProperty("规则ID（编辑时必填）")
    private Long ruleId;

    @ApiModelProperty("规则名称（≤50；同一报告类型内唯一）")
    private String ruleName;

    @ApiModelProperty("报告类型 1日报 2周报 3月报 4季度复盘 5年度述职")
    private Integer reportType;

    @ApiModelProperty("提交截止偏移天数 -30~30（负数=周期结束前 N 天，0=当日）")
    private Integer deadlineOffsetDays;

    @ApiModelProperty("提交截止时分 HH:mm")
    private String deadlineTime;

    @ApiModelProperty("自动归档天数 0~90，留空=不自动归档")
    private Integer autoArchiveDays;

    @ApiModelProperty("提交方式 1在线填写 2文件上传，可多选")
    private List<Integer> submitModes;

    @ApiModelProperty("允许主文件格式 DOC,DOCX,PPT,PPTX,PDF,MD")
    private List<String> allowFileTypes;

    @ApiModelProperty("主文件大小上限(MB)")
    private Integer primaryFileMaxMb;

    @ApiModelProperty("附加附件单文件上限(MB)")
    private Integer attachMaxMb;

    @ApiModelProperty("绑定审批流程模型ID（项目方案规则）")
    private Long flowModelId;

    @ApiModelProperty("绑定审批流程名称（项目方案规则）")
    private String flowModelName;

    @ApiModelProperty("提醒节点 24H,2H,30M,DEADLINE,OVERDUE")
    private String remindNodes;

    @ApiModelProperty("逾期提醒间隔(小时)")
    private Integer overdueIntervalHours;

    @ApiModelProperty("逾期提醒最大次数")
    private Integer overdueMaxTimes;

    @ApiModelProperty("适用范围明细")
    private List<CoWrRuleScopeVo> scopeList;

    @ApiModelProperty("汇报链明细")
    private List<CoWrRuleChainVo> chainList;

    @ApiModelProperty("抄送人明细")
    private List<CoWrRuleCcVo> ccList;
}
