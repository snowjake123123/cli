package com.huake.erp.message.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 通知配置项
 *
 * @author kian
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel(value = "NotifyItemVo", description = "通知配置项")
public class NotifyItemVo {

    @ApiModelProperty("配置项编码")
    private String itemCode;

    @ApiModelProperty("配置项名称（按当前语言）")
    private String itemName;

    @ApiModelProperty("说明（按当前语言）")
    private String itemDesc;

    @ApiModelProperty("模块内小节（按当前语言，可空）")
    private String sectionName;

    @ApiModelProperty("是否必选")
    private Boolean required;

    @ApiModelProperty("是否接收提醒")
    private Boolean enabled;
}
