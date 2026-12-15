package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 角色菜单数据权限关系表(SysRoleDataPermission)实体类
 *
 * @author sunxk
 * @since 2023-07-03
 */

@Getter
@Setter
@ToString
@EqualsAndHashCode
@TableName(value = "sys_role_data_permission")
@ApiModel(value = "SysRoleDataPermission", description = "角色菜单数据权限关系表")
public class SysRoleDataPermission implements Serializable {

    @Serial
    private static final long serialVersionUID = -89836557894613571L;


    @ApiModelProperty("数据权限主键")
    @TableId
    private Long permissionId;

    @ApiModelProperty("角色id")
    @NotNull(message = "{NotNull.SysRoleDataPermission.roleId}")
    private Long roleId;

    @ApiModelProperty("角色id")
    @TableField(exist = false)
    private String roleName;

    /**
     * @see com.huake.erp.model.base.enums.DataScopeEnum
     */
    @ApiModelProperty("数据权限类型")
    @NotNull(message = "{NotNull.SysRoleDataPermission.dataScopeType}")
    private Integer dataScopeType;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @TableField(exist = false)
    @ApiModelProperty("自定义授权信息")
    private List<SysRoleDataPermissionCustom> customs;


}

