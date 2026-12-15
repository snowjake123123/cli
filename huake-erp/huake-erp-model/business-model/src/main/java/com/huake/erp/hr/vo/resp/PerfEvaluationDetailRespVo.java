package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 绩效评估详情获取
 *
 * @author heyangyang
 * @since 2024-08-22
 */
@ToString(callSuper = true)
@Getter
@Setter
@ApiModel(description = "绩效评估详情获取", value = "PerfEvaluationDetailRespVo")
public class PerfEvaluationDetailRespVo extends PerfEvaluation {

    @ApiModelProperty("考核主题")
    private String name;

    @ApiModelProperty("考核周期类型 0 月度 1 第一季度 2 第二季度 3 第三季度 4 第四季度 5 年度")
    private Integer cycleType;

    @ApiModelProperty("考核周期")
    private String cycleTime;

    @ApiModelProperty("考核周期(字符串显示)")
    private String cycleTimeStr;

    @ApiModelProperty("权重/分值类型 0 权重 1 分值")
    private Integer ruleValueType;

    @ApiModelProperty("评分占比")
    private Integer scoreRatio;

    @ApiModelProperty(value = "分制设置")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal scoreSetting;

    @ApiModelProperty("增分项")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal addScore;

    @ApiModelProperty("减分项")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal subtractScore;

    @ApiModelProperty("是否允许增减分(一级、二级)")
    private Boolean allowIncreaseDecreasePoints = false;

    @ApiModelProperty("是否允许调整评估小结")
    private Boolean allowAdjustSummary;

    @ApiModelProperty(value = "被考核人名称")
    private String assessorName;

    @ApiModelProperty(value = "评估人名称")
    private String appraiserName;


}
