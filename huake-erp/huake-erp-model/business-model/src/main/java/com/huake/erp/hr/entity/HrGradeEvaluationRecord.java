package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 职级评估记录
 * 每次评分变化时插入一条历史流水
 *
 * @author lwk
 * @since 2026-07-02
 */
@Data
@TableName("hr_grade_evaluation_record")
@ApiModel(value = "HrGradeEvaluationRecord对象", description = "职级评估记录")
public class HrGradeEvaluationRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("evaluation_id")
    @ApiModelProperty("评估ID")
    private Long evaluationId;

    @TableField("evaluator_id")
    @ApiModelProperty("评委ID")
    private Long evaluatorId;

    @TableField("total_score")
    @ApiModelProperty("该评委的评估总分")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalScore;

    @TableField("decision")
    @ApiModelProperty("评估决策：1-建议晋升，2-维持原级，3-建议降级")
    private Integer decision;

    @TableField("comment")
    @ApiModelProperty("评估意见")
    private String comment;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;

    @TableField("create_by")
    @ApiModelProperty("创建人")
    private Long createBy;

    @TableField("create_time")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("创建时间")
    private Date createTime;

    @TableField(exist = false)
    @ApiModelProperty("评委姓名")
    private String evaluatorName;
}
