package com.huake.erp.user.vo.resp;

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
 * @author xiaokang
 * @since 2023-08-10
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysRoleMenuVo", description = "角色权限授权VO对象")
public class SysRoleMenuVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5338184914879710320L;

    @ApiModelProperty("角色id")
    @NotNull(message = "{NotNull.SysRoleMenuVo.roleId}")
    private Long roleId;

    @ApiModelProperty("角色名称")
    private String roleName;

    @ApiModelProperty("拥有菜单")
    @NotEmpty(message = "{NotEmpty.SysRoleMenuVo.hasMenus}")
    private List<Long> hasMenus;

    @ApiModelProperty("不需要展示的 系统制单菜单")
    private List<Long> unSelectedSystemShowMenus;

}
