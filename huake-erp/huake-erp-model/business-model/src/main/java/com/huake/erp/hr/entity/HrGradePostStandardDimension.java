package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 岗位标准关键维度 (HrGradePostStandardDimension) 实体类
 *
 * @author lwk
 * @since 2026-06-15
 */
@Getter
@Setter
@EqualsAndHashCode
@TableName("hr_grade_post_standard_dimension")
@ApiModel(value = "HrGradePostStandardDimension对象", description = "岗位标准关键维度表")
public class HrGradePostStandardDimension implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("standard_id")
    @ApiModelProperty("岗位标准ID")
    private Long standardId;

    @TableField("dimension_lib_id")
    @ApiModelProperty("关键维度库ID")
    private Long dimensionLibId;

    @TableField("weight")
    @ApiModelProperty("权重/分值")
    private Integer weight;

    @TableField("description")
    @ApiModelProperty("标准描述")
    private String description;

    @TableField("sort_order")
    @ApiModelProperty("排序")
    private Integer sortOrder;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("维度名称")
    @TableField(exist = false)
    private String dimensionName;
}
