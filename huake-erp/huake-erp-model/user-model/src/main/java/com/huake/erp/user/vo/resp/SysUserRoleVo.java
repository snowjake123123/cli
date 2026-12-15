package com.huake.erp.user.vo.resp;

import com.huake.erp.user.entity.SysRole;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * @author xiaokang
 * @since 2022-12-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysUserRoleVo", description = "SysUserRoleVo 对象")
public class SysUserRoleVo {

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("角色信息")
    private List<SysRole> role;

}
