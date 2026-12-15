package com.huake.erp.flashnote.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 给说话人改名
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@ApiModel("给说话人改名")
public class FlashNoteBindReq implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("AI 云记id")
    private Long noteId;

    @ApiModelProperty("说话人编号（发言人N）")
    private String speakerKey;

    @ApiModelProperty("改成系统里的某个用户：传用户 id，姓名取该用户的姓名，以后登记声纹也归到这个人")
    private Long userId;

    @ApiModelProperty("改成外部人员：直接填姓名（不传 userId 时必填）")
    private String displayName;
}
