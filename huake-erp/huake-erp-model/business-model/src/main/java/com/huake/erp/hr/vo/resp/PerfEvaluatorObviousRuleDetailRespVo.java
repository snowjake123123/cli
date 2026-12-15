package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.PerfEvaluatorObviousRule;
import com.huake.erp.hr.entity.scheme.PerfSchemeEvaluativeCriteria;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.List;

/**
 * 考核详情
 *
 * @author heyangyang
 * @since 2024-08-22
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(description = "考核详情", value = "PerfEvaluatorObviousRuleDetailRespVo")
public class PerfEvaluatorObviousRuleDetailRespVo extends PerfEvaluatorObviousRule {

    @Serial
    private static final long serialVersionUID = 9203420204798295166L;

    @ApiModelProperty("考核项目")
    private String item;

    @ApiModelProperty("权重/分值 的具体数值(类型请参考base中的ruleValueType)")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal ruleValue;

    @ApiModelProperty("评估标准")
    private List<PerfSchemeEvaluativeCriteria> evaluativeCriteria;

    @ApiModelProperty(value = "考核细则")
    private String byLaw;

    @ApiModelProperty("评估说明")
    private String appraisalNotes;

    @ApiModelProperty("等级 0 表示 自评 1 一级评价 2 二级评价 3 三级评价")
    private Integer level;

    @ApiModelProperty("评分人id")
    private Long appraiserId;

    @ApiModelProperty("层级评分信息")
    private List<PerfEvaluatorObviousRuleDetailHierarchyRespVo> hierarchyRespList;

    @ApiModelProperty("是否显示分数")
    private Boolean showScore = Boolean.FALSE;

    @ApiModelProperty("方案id")
    private Long schemeId;

    @ApiModelProperty("方案内容id")
    private Long contentId;

}
