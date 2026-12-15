package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 员工档案- 家庭信息实体类
 *
 * @author jiangzc
 * @since 2026-04-01
 */
@Getter
@Setter
@ToString
@ApiModel("员工档案-家庭信息")
@TableName("hr_employee_file_family")
public class HrEmployeeFileFamily implements Serializable {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("employee_id")
    @ApiModelProperty("关联基础信息表ID")
    private Long employeeId;

    @TableField("family_name")
    @ApiModelProperty("家人姓名")
    private String familyName;

    @TableField("family_relation")
    @ApiModelProperty("家人关系")
    private String familyRelation;

    @TableField("family_birth")
    @ApiModelProperty("家人生日")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date familyBirth;

    @TableField("family_phone")
    @ApiModelProperty("家人电话")
    private String familyPhone;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

}
