package com.huake.erp.business.api.dto;


import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 根据AccountIds删除档案主聊天关联关系的DTO
 */
@Data
public class DeleteArchiveMainChatDto implements Serializable {
    /**
     * 要删除的账号ID列表
     */
    @ApiModelProperty("删除的账号ID列表")
    private List<Long> accountIds;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
}
