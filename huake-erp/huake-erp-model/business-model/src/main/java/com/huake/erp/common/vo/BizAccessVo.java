package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 校验单据是否存在以及是否需要校验数据权限
 *
 * @author heyangyang
 * @since 2026-07-27
 */

@Getter
@Setter
public class BizAccessVo implements Serializable {

    @ApiModelProperty("单据ID")
    @NotNull(message = "{NotNull.BizAccessVo.billId}")
    private Long billId;

    @ApiModelProperty("单据类型")
    @NotNull(message = "{NotNull.BizAccessVo.billType}")
    private Integer billType;

    @ApiModelProperty("菜单ID")
    @NotNull(message = "{NotNull.BizAccessVo.menuId}")
    private Long menuId;

    @ApiModelProperty("是否校验数据权限")
    private Boolean isCheckPermission = true;

}
