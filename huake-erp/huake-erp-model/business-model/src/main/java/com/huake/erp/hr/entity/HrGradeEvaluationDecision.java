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

/**
 * 职级评估决策（关联表，不继承BaseModel）
 * 粒度：每个评委一条记录
 *
 * @author lwk
 * @since 2026-07-02
 */
@Data
@TableName("hr_grade_evaluation_decision")
@ApiModel(value = "HrGradeEvaluationDecision对象", description = "职级评估决策")
public class HrGradeEvaluationDecision implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("evaluation_id")
    @ApiModelProperty("评估ID")
    private Long evaluationId;

    @TableField("evaluator_id")
    @ApiModelProperty("评估人ID")
    private Long evaluatorId;

    @TableField("decision")
    @ApiModelProperty("评估决策：1-建议晋升，2-维持原级，3-建议降级")
    private Integer decision;

    @TableField("comment")
    @ApiModelProperty("评估意见")
    private String comment;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
