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
 * 职级等级映射预置表
 *
 * @author lwk
 * @since 2026-07-04
 */
@Data
@TableName("m_grade_level_mapping")
@ApiModel(value = "MGradeLevelMapping对象", description = "职级等级映射预置表")
public class MGradeLevelMapping implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("compare_score")
    @ApiModelProperty("比较分值")
    private Integer compareScore;

    @TableField("level_full_mark")
    @ApiModelProperty("职级完整代码")
    private String levelFullMark;
}
