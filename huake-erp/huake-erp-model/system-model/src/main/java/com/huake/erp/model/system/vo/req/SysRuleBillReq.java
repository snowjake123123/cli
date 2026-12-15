package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;

/**
 * @author wangkai
 * @since 2023-03-16
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysRuleBillReq", description = "系统单据-保存 入参")
public class SysRuleBillReq {

    @ApiModelProperty(value = "单据ID")
    private Long id;

    @ApiModelProperty(value = "单据代码", required = true)
    @NotEmpty(message = "{NotEmpty.SysRuleBillReq.billCode}")
    private String billCode;

    @ApiModelProperty(value = "单据名称", required = true)
    @NotEmpty(message = "{NotEmpty.SysRuleBillReq.billName}")
    private String billName;

    @ApiModelProperty(value = "模块ID", required = true)
    @NotNull(message = "{NotNull.SysRuleBillReq.moduleId}")
    private Long moduleId;

    @ApiModelProperty(value = "菜单ID", required = true)
    private Long menuId;
}
