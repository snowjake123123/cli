package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 关联关系的建立
 *
 * @author heyangyang
 * @since 2025-11-28
 */

@Getter
@Setter
public class ArchiveActiveAssociationVo extends ArchiveActiveVo implements Serializable {

    @ApiModelProperty("聊天平台的唯一号标识(例如：whatsapp号)")
    private String chatNumber;

    @ApiModelProperty("聊天平台联系人名称(设置主关联时使用)")
    private String chatContactName;

    @ApiModelProperty("是否是主Whatsapp")
    private Boolean primaryWhatsapp;
}
