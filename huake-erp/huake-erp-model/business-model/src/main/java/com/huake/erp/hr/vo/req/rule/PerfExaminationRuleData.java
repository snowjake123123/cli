package com.huake.erp.hr.vo.req.rule;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 绩效设置-指标规则新增/修改
 *
 * @author heyangyang
 * @since 2024-08-05
 */
@Getter
@Setter
@ToString
public class PerfExaminationRuleData implements Serializable {

    @Serial
    private static final long serialVersionUID = 5911407488975035192L;

    @ApiModelProperty(value = "基础设置")
    @NotNull(message = "{NotNull.PerfExaminationRuleData.examinationRuleBase}")
    @Valid
    private PerfExaminationRuleBaseVo examinationRuleBase;

    @ApiModelProperty(value = "考核规则设置")
    @NotNull(message = "{NotNull.PerfExaminationRuleData.assessmentRuleSetting}")
    @Valid
    private AssessmentRuleSetting assessmentRuleSetting;

    @ApiModelProperty(value = "考核等级")
    @NotEmpty(message = "{NotEmpty.PerfExaminationRuleData.assessmentLevelList}")
    @Valid
    private List<PerfAssessmentLevelVo> assessmentLevelList;

    @ApiModelProperty(value = "评分设置")
    @NotNull(message = "{NotNull.PerfExaminationRuleData.scoreSetting}")
    @Valid
    private PerfScoreSettingVo scoreSetting;

    @ApiModelProperty(value = "加减分项设置")
    @NotNull(message = "{NotNull.PerfExaminationRuleData.addSubtractScore}")
    @Valid
    private PerfAddSubtractScoreVo addSubtractScore;

    @ApiModelProperty(value = "复审设置")
    @NotNull(message = "{NotNull.PerfExaminationRuleData.reviewSetting}")
    @Valid
    private PerfReviewSettingVo reviewSetting;

    @ApiModelProperty("绩效方案设置")
    @NotNull(message = "{NotNull.PerfExaminationRuleData.scheme}")
    @Valid
    private PerfExaminationRuleSchemeVo scheme;


}
