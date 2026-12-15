package com.huake.erp.flashnote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 云记存储期限与引擎配置（公司统一配置，支持板块差异化）
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fn_note_config")
@ApiModel(value = "FlashNoteConfig对象", description = "AI 云记存储与引擎配置")
public class FlashNoteConfig extends BaseModel {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("组织id")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty("录音保留月数")
    @TableField("audio_months")
    private Integer audioMonths;

    @ApiModelProperty("转写保留月数")
    @TableField("transcript_months")
    private Integer transcriptMonths;






    @ApiModelProperty("识别方式：FILE 录完整段识别（默认）/ LIVE 边录边转（录音时分段出字，录完再整段识别，积分约两倍）")
    @TableField("transcribe_mode")
    private String transcribeMode;

    @ApiModelProperty("边录边转切段秒数：只读，由服务端配置 flash-note.chunk-seconds 决定，不对用户开放")
    @TableField(exist = false)
    private Integer chunkSeconds;


}
