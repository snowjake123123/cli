package com.huake.erp.business.api.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 批量同步whatsapp联系人信息
 *
 * @author heyangyang
 * @since 2025-11-24
 */

@Getter
@Setter
public class ArchiveChatRelationBatchDto implements Serializable {

    @ApiModelProperty("组织id")
    private List<Long> orgIdList;

    @ApiModelProperty("chat联系集合")
    private List<ChatDataDto> addChatDataList;

    @ApiModelProperty("删除的chat联系人id集合")
    private List<Long> delContactIdList;

}
