package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 职级评估评分明细（关联表，不继承BaseModel）
 * 粒度：每个评委 × 每个维度
 *
 * @author lwk
 * @since 2026-07-02
 */
@Data
@TableName("hr_grade_evaluation_score")
@ApiModel(value = "HrGradeEvaluationScore对象", description = "职级评估评分明细")
public class HrGradeEvaluationScore implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("evaluation_id")
    @ApiModelProperty("评估ID")
    private Long evaluationId;

    @TableField("dimension_id")
    @ApiModelProperty("维度ID")
    private Long dimensionId;

    @TableField("evaluator_id")
    @ApiModelProperty("评估人ID")
    private Long evaluatorId;

    @TableField("score")
    @ApiModelProperty("评分")
    private BigDecimal score;

    @TableField("weighted_score")
    @ApiModelProperty("加权得分")
    private BigDecimal weightedScore;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
