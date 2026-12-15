package com.huake.erp.message.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 修改“显示未读数字”
 *
 * @author kian
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel(value = "NotifyBadgeUpdateReq", description = "修改显示未读数字")
public class NotifyBadgeUpdateReq {

    @NotNull
    @ApiModelProperty(value = "页眉是否显示未读数字", required = true)
    private Boolean showUnreadBadge;
}
