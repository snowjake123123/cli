package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * @author jiangzc
 * @since 2026-04-01
 */
@Data
@TableName("hr_employee_file_emergency")
@ApiModel("员工档案-紧急联系")
public class HrEmployeeFileEmergency {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("employee_id")
    @ApiModelProperty("关联基础信息表ID")
    private Long employeeId;

    @TableField("contact_name")
    @ApiModelProperty("紧急联系人姓名")
    private String contactName;

    @TableField("contact_relation")
    @ApiModelProperty("紧急联系人关系")
    private String contactRelation;

    @TableField("contact_phone")
    @ApiModelProperty("联系人电话")
    private String contactPhone;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;
}
