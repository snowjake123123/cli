package com.huake.erp.flashnote.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * AI 云记审计记录（操作时间精确到秒）
 *
 * @author 苗朝府
 * @since 2026-11-17
 */
@Data
@ApiModel("AI 云记审计记录")
public class FlashNoteAuditResp implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("AI 云记id")
    private Long noteId;

    @ApiModelProperty("动作")
    private String action;

    @ApiModelProperty("操作人id")
    private Long operatorId;

    @ApiModelProperty("操作人姓名")
    private String operatorName;

    @ApiModelProperty("明细")
    private String detail;

    @ApiModelProperty("操作时间 yyyy-MM-dd HH:mm:ss")
    private String createTime;
}
