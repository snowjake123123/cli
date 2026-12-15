package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 角色新增编辑入参类
 *
 * @author xiaokang
 * @since 2022-12-06
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysRoleUpsertVo", description = "角色新增编辑入参VO")
public class SysRoleUpsertVo {

    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysRoleUpsertVo.roleId}")
    @ApiModelProperty("角色id")
    private Long roleId;

    @NotBlank(message = "{NotBlank.SysRoleUpsertVo.roleName}")
    @Size(max = 50, message = "{Size.SysRoleUpsertVo.roleName}")
    @ApiModelProperty("角色的名称")
    private String roleName;

    @ApiModelProperty("是否启用0：启用，1:未启用")
    @NotNull(message = "{NotNull.SysRoleUpsertVo.roleStatus}")
    private Integer roleStatus;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("上级角色ID集合")
    private String parentIds;

    @ApiModelProperty("内置角色ID")
    private Long buildInRoleId;

    @ApiModelProperty("组织id")
    @NotNull(message = "{NotNull.SysRoleUpsertVo.orgId}")
    private Long orgId;

    @ApiModelProperty("部门ids")
    @NotEmpty(message = "{NotEmpty.SysRoleUpsertVo.deptIds}")
    private List<Long> deptIds;

}
