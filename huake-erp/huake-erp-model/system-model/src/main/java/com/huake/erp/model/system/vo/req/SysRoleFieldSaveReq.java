package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 字段权限保存入参
 *
 * @author wangkai
 * @since 2023-06-29
 */
@Getter
@Setter
@ToString
@ApiModel(value = "sysRoleFieldSaveReq", description = "字段权限保存入参")
public class SysRoleFieldSaveReq {

    @ApiModelProperty(value = "角色ID")
    @NotNull(message = "{NotNull.SysRoleFieldSaveReq.roleId}")
    private Long roleId;

    @ApiModelProperty(value = "字段方案列表")
    private List<SysRoleFieldVo> schemeList;
}
