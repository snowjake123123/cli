package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 关键维度库 (HrGradeStandardDimensionLib) 实体类
 *
 * @author lwk
 * @since 2026-06-15
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_grade_standard_dimension_lib")
@ApiModel(value = "HrGradeStandardDimensionLib对象", description = "关键维度库表")
public class HrGradeStandardDimensionLib extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("dimension_name")
    @ApiModelProperty("维度名称")
    private String dimensionName;

    @TableField("enable")
    @ApiModelProperty("启用状态：1-禁用，0-启用")
    private Integer enable;

    @TableField("sort_order")
    @ApiModelProperty("排序值，数值越小越靠前")
    private Integer sortOrder;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
