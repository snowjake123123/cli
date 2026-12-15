package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 职级-岗位关联 (HrGradeLevelPost) 实体类
 *
 * @author lwk
 * @since 2026-05-29
 */
@Getter
@Setter
@TableName("hr_grade_level_post")
@ApiModel(value = "HrGradeLevelPost对象", description = "职级-岗位关联表")
public class HrGradeLevelPost implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("level_id")
    @ApiModelProperty("职级ID")
    private Long levelId;

    @TableField("post_id")
    @ApiModelProperty("岗位ID")
    private Long postId;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;
}
