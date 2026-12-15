package com.huake.erp.message.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 整组（一级模块）开启或关闭接收提醒
 *
 * @author kian
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel(value = "NotifyGroupUpdateReq", description = "整组修改接收提醒开关")
public class NotifyGroupUpdateReq {

    @NotBlank
    @ApiModelProperty(value = "一级模块编码", required = true)
    private String groupCode;

    @NotNull
    @ApiModelProperty(value = "是否接收提醒", required = true)
    private Boolean enabled;
}
