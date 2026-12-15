package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 角色和菜单关联表
 *
 * @author xiaokang
 * @since 2023-08-10
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
@TableName(value = "sys_role_menu")
public class SysRoleMenu implements Serializable {

    @Serial
    private static final long serialVersionUID = 3564343247686797038L;
    /**
     * 角色的ID
     */
    @NotNull(message = "{NotNull.SysRoleMenu.roleId}")
    @ApiModelProperty("角色的ID")
    private Long roleId;
    /**
     * 菜单的ID
     */
    @NotNull(message = "{NotNull.SysRoleMenu.menuId}")
    @ApiModelProperty("菜单的ID")
    private Long menuId;

    @ApiModelProperty("系统制单是否展示")
    private Boolean isSystemCreatedShow;

    @JsonIgnore
    private Long tenantId;

}
