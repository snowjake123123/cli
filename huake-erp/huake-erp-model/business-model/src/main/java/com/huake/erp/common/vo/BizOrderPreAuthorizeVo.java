package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 单据详情查看权限校验入参
 *
 * @author xiaokang
 * @since 2024-11-14
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "BizOrderPreAuthorizeVo", description = "BizOrderPreAuthorizeVo提示信息对象")
public class BizOrderPreAuthorizeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8609373877576713927L;

    @ApiModelProperty("菜单ID")
    @NotNull(message = "{NotNull.BizOrderPreAuthorizeVo.menuId}")
    private Long menuId;

    @ApiModelProperty("制单人ID")
    @NotNull(message = "{NotNull.BizOrderPreAuthorizeVo.createBy}")
    private Long createBy;

    @ApiModelProperty("单据ID")
    private Long orderId;

    @ApiModelProperty("单据类型")
    private Integer orderType;

}
