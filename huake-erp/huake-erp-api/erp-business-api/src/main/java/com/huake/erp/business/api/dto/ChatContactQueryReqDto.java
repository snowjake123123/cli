package com.huake.erp.business.api.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-11-28
 */
@Getter
@Setter
public class ChatContactQueryReqDto implements Serializable {

    @ApiModelProperty("WhatsApp联系人id列表")
    private List<Long> whatsAppContactIds;

    @ApiModelProperty("组织id")
    private Long orgId;
}
