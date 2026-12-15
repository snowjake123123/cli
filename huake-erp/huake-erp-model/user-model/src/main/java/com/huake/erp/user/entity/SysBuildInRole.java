package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 内置角色信息表(SysBuildInRole)实体类
 *
 * @author sunxk
 * @since 2023-11-09
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "sys_build_in_role")
@ApiModel(value = "SysBuildInRole", description = "内置角色信息表")
public class SysBuildInRole extends BaseModel {

    @Serial
    private static final long serialVersionUID = 451432257825559094L;

    @ApiModelProperty("角色的ID")
    @TableId
    private Long roleId;

    @ApiModelProperty("角色的名称")
    private String roleName;

    @ApiModelProperty("角色编码")
    private String roleCode;

    @ApiModelProperty("租户类型：  0：租户管理者的角色  1：个租户下的超级管理员角色  2：其他角色")
    private Integer roleType;

    @ApiModelProperty("角色状态；0：启用，1：禁用")
    private Integer roleStatus;

    @ApiModelProperty("备注")
    private String remarks;

    @TableField(exist = false)
    private Long tenantId;


}

