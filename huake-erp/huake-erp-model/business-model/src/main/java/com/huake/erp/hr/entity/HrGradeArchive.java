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
 * 职级档案主表
 *
 * @author lwk
 * @since 2026-06-24
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_grade_archive")
@ApiModel(value = "HrGradeArchive对象", description = "职级档案主表")
public class HrGradeArchive extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("archive_code")
    @ApiModelProperty("档案编号")
    private String archiveCode;

    @TableField("employee_id")
    @ApiModelProperty("员工ID")
    private Long employeeId;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
