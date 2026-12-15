package com.huake.erp.hr.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 绩效评估小结删除实体类
 *
 * @author heyangyang
 * @since 2024-08-21
 */
@Getter
@Setter
@ToString
@ApiModel(value = "PerfEvaluatorObviousCommentDelVo", description = "绩效评估小结删除实体类")
public class PerfEvaluatorObviousCommentDelVo implements Serializable {

    /**
     * 绩效评估id
     */
    @ApiModelProperty(value = "绩效评估id")
    @TableField("evaluation_id")
    @NotNull(message = "{NotNull.PerfEvaluatorObviousCommentDelVo.evaluationId}")
    private Long evaluationId;

    /**
     * 点评内容id集合
     */
    @ApiModelProperty(value = "删除评估内容的id集合")
    @Size(min = 1, message = "{Size.PerfEvaluatorObviousCommentDelVo.obviousCommentIdList}")
    private List<Long> obviousCommentIdList;

}
