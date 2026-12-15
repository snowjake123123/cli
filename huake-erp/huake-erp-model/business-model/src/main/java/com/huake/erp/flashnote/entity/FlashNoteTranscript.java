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
 * AI 云记转写段落（②转写）
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fn_note_transcript")
@ApiModel(value = "FlashNoteTranscript对象", description = "AI 云记转写段落")
public class FlashNoteTranscript extends BaseModel {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("AI 云记id")
    @TableField("note_id")
    private Long noteId;

    @ApiModelProperty("段落序号")
    @TableField("seq")
    private Integer seq;

    @ApiModelProperty("说话人标识")
    @TableField("speaker_key")
    private String speakerKey;

    @ApiModelProperty("说话人类型")
    @TableField("speaker_type")
    private String speakerType;

    @ApiModelProperty("员工用户id")
    @TableField("speaker_user_id")
    private Long speakerUserId;

    @ApiModelProperty("说话人部门")
    @TableField("speaker_dept")
    private String speakerDept;

    @ApiModelProperty("开始毫秒")
    @TableField("start_ms")
    private Integer startMs;

    @ApiModelProperty("结束毫秒")
    @TableField("end_ms")
    private Integer endMs;

    @ApiModelProperty("转写内容")
    @TableField("content")
    private String content;

    @ApiModelProperty("翻译内容")
    @TableField("translated_content")
    private String translatedContent;
}
