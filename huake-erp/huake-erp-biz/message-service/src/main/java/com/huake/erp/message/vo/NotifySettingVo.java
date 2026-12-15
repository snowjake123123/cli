package com.huake.erp.message.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 当前用户在当前组织下的通知配置
 *
 * @author kian
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel(value = "NotifySettingVo", description = "通知配置")
public class NotifySettingVo {

    @ApiModelProperty("页眉是否显示未读数字")
    private Boolean showUnreadBadge;

    @ApiModelProperty("分组")
    private List<NotifyGroupVo> groups = new ArrayList<>();
}
