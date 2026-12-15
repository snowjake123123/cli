package com.huake.erp.flashnote.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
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
 * AI 云记声纹库（说话人声纹登记）
 *
 * @author 苗朝府
 * @since 2026-11-13
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fn_note_voiceprint")
@ApiModel(value = "FlashNoteVoiceprint对象", description = "AI 云记声纹库")
public class FlashNoteVoiceprint extends BaseModel {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("组织id")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty("员工id")
    @TableField("user_id")
    private Long userId;

    @ApiModelProperty("姓名")
    @TableField("user_name")
    private String userName;

    @ApiModelProperty("部门名称")
    @TableField("dept_name")
    private String deptName;

    @ApiModelProperty("说话人类型：INTERNAL/EXTERNAL/UNKNOWN")
    @TableField("speaker_type")
    private String speakerType;

    @ApiModelProperty("声纹向量（JSON 数组，已归一化）")
    @TableField("feature")
    private String feature;

    @ApiModelProperty("声纹模型版本：只有同版本的向量能互相比较")
    @TableField("model_version")
    private String modelVersion;

    @ApiModelProperty("取样时长（秒）")
    @TableField("sample_sec")
    private Integer sampleSec;

    @ApiModelProperty("最近一次取样来自哪条 AI 云记（朗读为空）：每次登记、校准都按这次的来源改写")
    @TableField(value = "source_note_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long sourceNoteId;

    @ApiModelProperty("最近一次取样来自云记里的哪个说话人（朗读为空）")
    @TableField(value = "source_speaker_key", updateStrategy = FieldStrategy.ALWAYS)
    private String sourceSpeakerKey;
}
