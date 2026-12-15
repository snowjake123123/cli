package com.huake.erp.message.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 修改单个配置项的接收提醒开关
 *
 * @author kian
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel(value = "NotifyItemUpdateReq", description = "修改接收提醒开关")
public class NotifyItemUpdateReq {

    @NotBlank
    @ApiModelProperty(value = "配置项编码", required = true)
    private String itemCode;

    @NotNull
    @ApiModelProperty(value = "是否接收提醒", required = true)
    private Boolean enabled;
}
