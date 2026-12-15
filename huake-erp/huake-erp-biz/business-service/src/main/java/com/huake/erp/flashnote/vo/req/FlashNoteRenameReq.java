package com.huake.erp.flashnote.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 改云记标题
 *
 * @author kian
 * @since 2026-11-20
 */
@Data
@ApiModel("改云记标题")
public class FlashNoteRenameReq implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("云记 id")
    private Long noteId;

    @ApiModelProperty("新标题")
    private String title;
}
