package com.huake.erp.message.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 通知配置分组（ERP 一级模块）
 *
 * @author kian
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel(value = "NotifyGroupVo", description = "通知配置分组")
public class NotifyGroupVo {

    @ApiModelProperty("一级模块编码")
    private String groupCode;

    @ApiModelProperty("一级模块名称（按当前语言）")
    private String groupName;

    @ApiModelProperty("配置项")
    private List<NotifyItemVo> items = new ArrayList<>();
}
