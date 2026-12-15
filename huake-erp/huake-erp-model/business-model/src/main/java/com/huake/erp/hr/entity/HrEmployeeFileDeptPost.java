package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2026-04-10
 */
@Data
@TableName("hr_employee_file_dept_post")
@ApiModel("员工-部门关联表")
public class HrEmployeeFileDeptPost implements Serializable {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("employee_id")
    @ApiModelProperty("员工ID")
    private Long employeeId;

    @TableField("dept_id")
    @ApiModelProperty("部门ID")
    private Long deptId;

    @TableField("post_id")
    @ApiModelProperty("岗位ID")
    private Long postId;

    @TableField("direct_manager_id")
    @ApiModelProperty("直属主管ID")
    private Long directManagerId;

    @TableField("sub_manager_id")
    @ApiModelProperty("分属主管ID")
    private Long subManagerId;

    @TableField("is_main")
    @ApiModelProperty("是否为主")
    private Boolean isMain;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;
}