package com.huake.erp.model.system.vo.resp;

import com.huake.erp.user.entity.SysRoleDataPermission;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 授权内角色、菜单、数据权限
 *
 * @author xiaokang
 * @since 2023-12-11
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "SysAuthRoleMenuPermissionVo", description = "授权内角色、菜单、数据权限")
public class SysAuthRoleMenuPermissionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5338184914879710320L;

    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("用户真实姓名")
    private String realName;

    @ApiModelProperty("菜单信息")
    private List<SysAuthMenuVo> menus;

    @ApiModelProperty("角色数据权限")
    private List<SysRoleDataPermission> roleDataPermissions;


}
