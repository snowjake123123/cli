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
 * 内置角色和菜单关联表(SysBuildInRoleMenu)实体类
 *
 * @author sunxk
 * @since 2023-11-09
 */

@Getter
@Setter
@ToString
@TableName(value = "sys_build_in_role_menu")
@ApiModel(value = "SysBuildInRoleMenu", description = "内置角色和菜单关联表")
public class SysBuildInRoleMenu implements Serializable {

    @Serial
    private static final long serialVersionUID = 762872891822899489L;


    @ApiModelProperty("角色的ID")
    private Long roleId;

    @ApiModelProperty("菜单的ID")
    private Long menuId;


}

