package com.huake.erp.hr.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 评估标准层级
 *
 * @author heyangyang
 * @since 2024-08-22
 */
@Getter
@Setter
@ApiModel(description = "评估标准层级", value = "PerfEvaluatorObviousRuleDetailHierarchyRespVo")
public class PerfEvaluatorObviousRuleDetailHierarchyRespVo {

    @ApiModelProperty(value = "评分")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal mark;

    @ApiModelProperty("评分人id")
    private Long appraiserId;

    @ApiModelProperty("等级 0 表示 自评 1 一级评价 2 二级评价 3 三级评价")
    private Integer level;

    @ApiModelProperty(value = "绩效评估人id")
    private Long obviousId;

    @ApiModelProperty("是否显示分数")
    private Boolean showScore = Boolean.FALSE;

}
