package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 角色菜单数据权限关系表
 *
 * @author xiaokang
 * @since 2024-01-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_role_data_permission_menu")
@ApiModel(value = "SysRoleMenuDataPermission", description = "角色菜单数据权限关系表")
public class SysRoleMenuDataPermission extends SysRoleDataPermission {

    @Serial
    private static final long serialVersionUID = -89836557894613571L;


    @ApiModelProperty("菜单|页签id")
    @NotNull(message = "{NotNull.SysRoleMenuDataPermission.menuId}")
    private Long menuId;


}

