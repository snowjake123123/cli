package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 角色字段编辑权限配置表，在该表配置的字段为允许编辑的字段
 *
 * @author wangkai
 * @since 2023-06-28
 */
@Data
@TableName(value = "sys_role_edit_field")
@ApiModel(value = "sysRoleEditField", description = "角色字段编辑权限配置表，在该表配置的字段为允许编辑的字段")
public class SysRoleEditField implements Serializable {
    @Serial
    private static final long serialVersionUID = 594092946064221811L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "字段配置ID")
    private Long fieldId;

    @ApiModelProperty(value = "角色ID")
    private Long roleId;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;
}

