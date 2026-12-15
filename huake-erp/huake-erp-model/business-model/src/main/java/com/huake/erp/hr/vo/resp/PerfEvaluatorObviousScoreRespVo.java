package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.PerfEvaluatorObviousScore;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 绩效评估者明显得分
 *
 * @author heyangyang
 * @since 2024-08-22
 */
@ToString(callSuper = true)
@Getter
@Setter
@ApiModel(description = "绩效评估者明显得分", value = "PerfEvaluatorObviousScoreRespVo")
public class PerfEvaluatorObviousScoreRespVo extends PerfEvaluatorObviousScore {

    /**
     * 绩效评估id
     */
    private Long evaluationId;

}
