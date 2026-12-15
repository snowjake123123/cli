package com.huake.erp.business.api.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * whatsapp数据信息
 *
 * @author heyangyang
 * @since 2025-11-24
 */

@Getter
@Setter
public class ChatDataDto implements Serializable {

    @ApiModelProperty("聊天平台联系人唯一主键")
    private Long chatContactId;

    @ApiModelProperty(value = "聊天平台的唯一号标识(例如：whatsapp号)")
    private String chatNumber;

}
