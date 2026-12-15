package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author wangkai
 * @since 2023-03-15
 */
@Setter
@Getter
@ApiModel(value = "SysRuleModuleMenuResp", description = "菜单")
public class SysRuleModuleMenuResp implements Serializable {
    private static final long serialVersionUID = 6642462396789996789L;

    @ApiModelProperty(value = "菜单ID")
    private Long menuId;

    @ApiModelProperty(value = "菜单名称")
    private String menuName;
}
