package com.huake.erp.user.vo.resp;

import com.huake.erp.user.entity.SysRoleDataPermission;
import com.huake.erp.user.entity.SysRoleMenuDataPermission;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-10-07
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysRoleMenuForSetting", description = "角色权限授权VO对象")
public class SysRoleMenuForSetting implements Serializable {

    @Serial
    private static final long serialVersionUID = 5338184914879710320L;

    @ApiModelProperty("角色id")
    @NotNull(message = "{NotNull.SysRoleMenuForSetting.roleId}")
    private Long roleId;

    @ApiModelProperty("角色名称")
    private String roleName;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("当前角色拥有菜单权限")
    @NotEmpty(message = "{NotEmpty.SysRoleMenuForSetting.ownerMenus}")
    private List<Long> ownerMenus;

    @ApiModelProperty("不需要展示的 系统制单菜单")
    private List<Long> unSelectedSystemShowMenus;

    @ApiModelProperty("数据权限")
    private SysRoleDataPermission dataPermission;

    @ApiModelProperty("菜单数据权限")
    private List<SysRoleMenuDataPermission> menuDataPermissionList;
}
