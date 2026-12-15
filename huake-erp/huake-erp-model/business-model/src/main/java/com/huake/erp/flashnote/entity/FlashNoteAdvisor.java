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
 * AI 云记智能顾问结果（每条 AI 云记只保留最近一次生成的建议）。
 * 生成走 jh-ai 异步任务：生成中时 task_id 有值，完成后写入结果并清空；失败时清空 task_id、记下原因，原结果保留
 *
 * @author 苗朝府
 * @since 2026-11-17
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fn_note_advisor")
@ApiModel(value = "FlashNoteAdvisor对象", description = "AI 云记智能顾问结果")
public class FlashNoteAdvisor extends BaseModel {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("AI 云记id")
    @TableField("note_id")
    private Long noteId;

    @ApiModelProperty("生成引擎")
    @TableField("engine")
    private String engine;

    @ApiModelProperty("顾问结果JSON")
    @TableField("result_json")
    private String resultJson;

    @ApiModelProperty("生成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("generated_at")
    private Date generatedAt;

    @ApiModelProperty("生成中的 jh-ai 任务号，完成或失败后清空")
    @TableField("task_id")
    private String taskId;

    @ApiModelProperty("生成中这次引用的历史云记（JSON），完成后并入结果")
    @TableField("task_refs")
    private String taskRefs;

    @ApiModelProperty("提交生成任务的时间")
    @TableField("task_time")
    private Date taskTime;

    @ApiModelProperty("最近一次生成失败的原因（可直接展示），重新生成时清空")
    @TableField("task_error")
    private String taskError;
}
