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
 * 通用职级标准 (HrGradeStandard) 实体类
 *
 * @author lwk
 * @since 2026-06-15
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_grade_standard")
@ApiModel(value = "HrGradeStandard对象", description = "通用职级标准表")
public class HrGradeStandard extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("standard_code")
    @ApiModelProperty("标准编号")
    private String standardCode;

    @TableField("level_id")
    @ApiModelProperty("职级ID")
    private Long levelId;

    @TableField("version_code")
    @ApiModelProperty("版本号 v1.0-20260501")
    private String versionCode;

    @TableField("status")
    @ApiModelProperty("状态：-1-未发布，0-已发布，1-已失效")
    private Integer status;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
