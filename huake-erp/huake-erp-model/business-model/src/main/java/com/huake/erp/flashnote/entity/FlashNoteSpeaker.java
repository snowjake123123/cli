package com.huake.erp.flashnote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * AI 云记说话人（②转写）
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fn_note_speaker")
@ApiModel(value = "FlashNoteSpeaker对象", description = "AI 云记说话人")
public class FlashNoteSpeaker extends BaseModel {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("AI 云记id")
    @TableField("note_id")
    private Long noteId;

    @ApiModelProperty("说话人标识")
    @TableField("speaker_key")
    private String speakerKey;

    @ApiModelProperty("展示名称")
    @TableField("display_name")
    private String displayName;

    @ApiModelProperty("说话人类型：INTERNAL/EXTERNAL/UNKNOWN")
    @TableField("speaker_type")
    private String speakerType;

    @ApiModelProperty("绑定员工id")
    @TableField("user_id")
    private Long userId;

    @ApiModelProperty("绑定状态")
    @TableField("bind_status")
    private Boolean bindStatus;

    @ApiModelProperty("绑定人")
    @TableField("bind_by")
    private Long bindBy;

    @ApiModelProperty("绑定时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("bind_time")
    private Date bindTime;
}
