package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.PerfEvaluatorObviousScore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 增减分项详情信息
 *
 * @author heyangyang
 * @since 2024-08-22
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(description = "增减分项详情信息", value = "PerfEvaluatorObviousScoreDetailRespVo")
public class PerfEvaluatorObviousScoreDetailRespVo extends PerfEvaluatorObviousScore {

    @ApiModelProperty("评分人id")
    private Long appraiserId;
    private String appraiserName;
    private Long evaluationId;

    @ApiModelProperty("是否显示分数")
    private Boolean showScore = Boolean.TRUE;

    @ApiModelProperty("是否可以编辑")
    private Boolean edit = Boolean.FALSE;

}
