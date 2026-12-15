package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * @author xiaokang
 * @since 2022-12-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysRoleUserVo", description = "SysRoleUserVo 对象")
public class SysRoleUserVo {

    @ApiModelProperty("角色ID")
    @NotNull(message = "{NotNull.SysRoleUserVo.roleId}")
    private Long roleId;

    @ApiModelProperty("用户ID")
    private List<Long> userIds;

}
