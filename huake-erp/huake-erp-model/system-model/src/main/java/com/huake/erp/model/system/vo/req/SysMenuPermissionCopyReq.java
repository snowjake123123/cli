package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;

/**
 * 权限复制入参
 *
 * @author wangkai
 * @since 2023-06-29
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysMenuPermissionCopyReq", description = "权限复制入参")
public class SysMenuPermissionCopyReq {

    @ApiModelProperty(value = "来源角色ID")
    @NotNull(message = "{NotNull.SysMenuPermissionCopyReq.fromRoleId}")
    private Long fromRoleId;

    @ApiModelProperty(value = "目标角色ID集合")
    @NotNull(message = "{NotNull.SysMenuPermissionCopyReq.toRoleId}")
    private Long toRoleId;
}
