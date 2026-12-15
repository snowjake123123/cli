package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * 分类对应的数量获取
 *
 * @author heyangyang
 * @since 2024-12-21
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "PerfEvaluationStatusCountRespVo", description = "分类对应的数量获取")
public class PerfEvaluationStatusCountRespVo implements Serializable {

    @ApiModelProperty(value = "绩效评估状态 0 未评估 1 评估中 2 已评估 3 已逾期 4 已确认 5 已归档 6 已作废")
    private Integer evaluationStatus;

    @ApiModelProperty(value = "数量")
    private Integer count;
}
