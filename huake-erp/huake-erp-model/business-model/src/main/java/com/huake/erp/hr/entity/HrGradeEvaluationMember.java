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
 * 职级评估委员会成员（关联表，不继承BaseModel）
 * 通过 type 字段区分负责人(1)和委员(2)
 *
 * @author lwk
 * @since 2026-07-02
 */
@Data
@TableName("hr_grade_evaluation_member")
@ApiModel(value = "HrGradeEvaluationMember对象", description = "职级评估委员会成员")
public class HrGradeEvaluationMember implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("evaluation_id")
    @ApiModelProperty("评估ID")
    private Long evaluationId;

    @TableField("user_id")
    @ApiModelProperty("成员用户ID")
    private Long userId;

    @TableField("type")
    @ApiModelProperty("类型：1-评估负责人，2-评估委员")
    private Integer type;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @TableField(exist = false)
    @ApiModelProperty("用户姓名（关联查询）")
    private String userName;
}
