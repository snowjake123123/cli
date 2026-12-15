package com.huake.erp.flashnote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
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
 * AI 云记录音主表（①录音 + ②转写 + ③纪要 的最小数据单元）
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fn_note")
@ApiModel(value = "FlashNote对象", description = "AI 云记录音主表")
public class FlashNote extends BaseModel {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("AI 云记id")
    @TableId(value = "note_id", type = IdType.ASSIGN_ID)
    private Long noteId;

    @ApiModelProperty("组织id")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty("标题")
    @TableField("title")
    private String title;

    @ApiModelProperty("来源：GLOBAL/BOARD/MEETING/CALL/MOBILE")
    @TableField("source")
    private String source;

    @ApiModelProperty("板块上下文类型")
    @TableField("context_type")
    private String contextType;

    @ApiModelProperty("板块上下文对象id")
    @TableField("context_id")
    private Long contextId;

    @ApiModelProperty("板块上下文对象名称")
    @TableField("context_name")
    private String contextName;

    @ApiModelProperty("录音时长（秒）")
    @TableField("duration_sec")
    private Integer durationSec;


    @ApiModelProperty("录音文件（sys_file，私有读；关联登记在 sys_file_related，obj_type=FLASH_NOTE）")
    @TableField("audio_file_id")
    private Long audioFileId;

    @ApiModelProperty("jh-ai 转写任务号（转写中时有值，结果入库后清空）")
    @TableField("asr_task_id")
    private String asrTaskId;

    @ApiModelProperty("生成纪要的 jh-ai 任务号（JSON：幂等键 → 任务号；纪要生成中时有值，完成、失败或重来时清空）")
    @TableField("summary_tasks")
    private String summaryTasks;

    @ApiModelProperty("处理阶段：EXTRACTING/SUBMITTING/TRANSCRIBING/TRANSCRIBED/SUMMARIZED/FAILED（是否已关联看 fn_note_relation，不在这里）")
    @TableField("status")
    private String status;




    @ApiModelProperty("创建人姓名")
    @TableField(value = "create_name", fill = FieldFill.INSERT)
    private String createName;

    @ApiModelProperty("转写完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("transcribed_at")
    private Date transcribedAt;

    @ApiModelProperty("纪要生成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("summarized_at")
    private Date summarizedAt;

    @ApiModelProperty("录音到期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("audio_expire_at")
    private Date audioExpireAt;

    @ApiModelProperty("转写到期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("text_expire_at")
    private Date textExpireAt;

    @ApiModelProperty("录音是否已清理")
    @TableField("audio_cleaned")
    private Boolean audioCleaned;

    @ApiModelProperty("转写是否已清理")
    @TableField("text_cleaned")
    private Boolean textCleaned;

    @ApiModelProperty("处理租约到期时间：某个实例正在处理这一步时有值，到期后其他实例可以接手")
    @TableField("lease_until")
    private Date leaseUntil;

    @ApiModelProperty("进入当前处理阶段的时间")
    @TableField("stage_time")
    private Date stageTime;

    @ApiModelProperty("当前阶段已失败重试次数")
    @TableField("retry_count")
    private Integer retryCount;

    @ApiModelProperty("失败原因（可直接展示）")
    @TableField("fail_reason")
    private String failReason;

    @ApiModelProperty("待整理的原文件（OSS 临时目录 temp/private/flash-note/ 下）：整理成正式录音后清空")
    @TableField("source_key")
    private String sourceKey;

    @ApiModelProperty("用户点重试/重新生成的次数：调用 AI 的幂等键带上它，重来时换新任务，后台自动重试仍用同一个")
    @TableField("redo_seq")
    private Integer redoSeq;
}
