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
 * AI 云记纪要（③纪要，长期留存、核心关联载体）
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fn_note_summary")
@ApiModel(value = "FlashNoteSummary对象", description = "AI 云记纪要")
public class FlashNoteSummary extends BaseModel {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("AI 云记id")
    @TableField("note_id")
    private Long noteId;

    @ApiModelProperty("会议主题")
    @TableField("topic")
    private String topic;

    @ApiModelProperty("摘要")
    @TableField("summary")
    private String summary;

    @ApiModelProperty("要点（JSON数组）")
    @TableField("key_points")
    private String keyPoints;

    @ApiModelProperty("待办（JSON数组）")
    @TableField("todos")
    private String todos;


    @ApiModelProperty("生成引擎")
    @TableField("engine")
    private String engine;
}
