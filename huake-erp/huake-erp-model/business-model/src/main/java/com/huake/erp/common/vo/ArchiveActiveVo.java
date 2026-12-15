package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 手动触发关联关系
 *
 * @author heyangyang
 * @since 2025-11-28
 */

@Getter
@Setter
public class ArchiveActiveVo implements Serializable {

    @ApiModelProperty("聊天平台联系人唯一主键")
    private Long chatContactId;

    @ApiModelProperty("关联的档案联系人id")
    private Long archiveContactId;

}
