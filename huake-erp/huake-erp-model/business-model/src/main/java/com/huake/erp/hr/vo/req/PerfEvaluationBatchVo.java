package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 评估删除(只有作废的才能删除)
 *
 * @author heyangyang
 * @since 2024-12-19
 */
@Getter
@Setter
@ApiModel(value = "PerfEvaluationBatchVo", description = "评估删除(只有作废的才能删除)")
public class PerfEvaluationBatchVo implements Serializable {

    @ApiModelProperty(value = "批量操作的评估id")
    @Size(min = 1, message = "{Size.PerfEvaluationBatchVo.evaluationIds}")
    List<Long> evaluationIds;

}
