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

/**
 * 标准库与职级关联表 (HrGradeLibLevel) 实体类
 *
 * @author lwk
 * @since 2026-06-15
 */
@Getter
@Setter
@EqualsAndHashCode
@TableName("hr_grade_lib_level")
@ApiModel(value = "HrGradeLibLevel对象", description = "标准库与职级关联表")
public class HrGradeLibLevel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("lib_id")
    @ApiModelProperty("标准库ID（入围标准或关键维度）")
    private Long libId;

    @TableField("type")
    @ApiModelProperty("类型：1-入围标准，2-关键维度")
    private Integer type;

    @TableField("level_id")
    @ApiModelProperty("职级ID")
    private Long levelId;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;
}
