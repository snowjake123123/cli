package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 员工转正-部门岗位关联表
 *
 * @author jiangzc
 * @since 2026-05-19
 */
@Data
@TableName("hr_employee_regular_apply_dept_post")
@ApiModel(value = "HrEmployeeRegularApplyDeptPost对象", description = "员工转正-部门岗位关联表")
public class HrEmployeeRegularApplyDeptPost implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("regular_apply_id")
    @ApiModelProperty("转正申请单ID（关联主表id）")
    private Long regularApplyId;

    @TableField("dept_id")
    @ApiModelProperty("部门ID")
    private Long deptId;

    @TableField("post_id")
    @ApiModelProperty("岗位ID")
    private Long postId;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

}