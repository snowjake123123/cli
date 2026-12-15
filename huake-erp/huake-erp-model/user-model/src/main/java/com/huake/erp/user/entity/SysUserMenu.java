package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用户和菜单关联表(SysUserMenu)实体类
 *
 * @author sunxk
 * @since 2023-12-11
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "sys_user_menu")
@ApiModel(value = "SysUserMenu", description = "用户和菜单关联表")
public class SysUserMenu implements Serializable {

    @Serial
    private static final long serialVersionUID = 132186404645783164L;


    @ApiModelProperty("角色的ID")
    private Long userId;

    @ApiModelProperty("菜单的ID")
    private Long menuId;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;


}

