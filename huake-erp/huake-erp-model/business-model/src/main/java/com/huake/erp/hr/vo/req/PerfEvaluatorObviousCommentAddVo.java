package com.huake.erp.hr.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 绩效评估小结新增实体类
 *
 * @author heyangyang
 * @since 2024-08-21
 */
@Getter
@Setter
@ToString
@ApiModel(value = "PerfEvaluatorObviousCommentAddVo", description = "绩效评估小结新增实体类")
public class PerfEvaluatorObviousCommentAddVo implements Serializable {

    /**
     * 绩效评估id
     */
    @ApiModelProperty(value = "绩效评估id")
    @TableField("evaluation_id")
    @NotNull(message = "{NotNull.PerfEvaluatorObviousCommentAddVo.evaluationId}")
    private Long evaluationId;

    /**
     * 点评内容
     */
    @ApiModelProperty(value = "点评内容")
    @NotBlank(message = "{NotBlank.PerfEvaluatorObviousCommentAddVo.commentContent}")
    @Size(max = 1028, message = "{Size.PerfEvaluatorObviousCommentAddVo.commentContent}")
    private String commentContent;

}
