package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;

/**
 * 角色字段权限配置表，在该表配置的字段为隐藏的字段
 *
 * @author wangkai
 * @since 2023-06-28
 */
@Data
@EqualsAndHashCode
@TableName(value = "sys_role_field")
@ApiModel(value = "sysRoleField", description = "角色字段权限配置表，在该表配置的字段为隐藏的字段")
public class SysRoleField implements Serializable {
    @Serial
    private static final long serialVersionUID = 970992400562250336L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "字段方案ID")
    private Long schemeId;

    @ApiModelProperty(value = "字段配置ID")
    private Long fieldId;

    @ApiModelProperty(value = "角色ID")
    private Long roleId;

    @ApiModelProperty("是否显示 true 显示 false 隐藏")
    @TableField("is_display")
    private Boolean display;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;
}
