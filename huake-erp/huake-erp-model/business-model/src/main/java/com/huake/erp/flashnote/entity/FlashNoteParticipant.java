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
 * AI 云记参与者（参与者可见权限规则的落地数据）
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fn_note_participant")
@ApiModel(value = "FlashNoteParticipant对象", description = "AI 云记参与者")
public class FlashNoteParticipant extends BaseModel {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("AI 云记id")
    @TableField("note_id")
    private Long noteId;

    @ApiModelProperty("参与者用户id")
    @TableField("user_id")
    private Long userId;

    @ApiModelProperty("参与者姓名")
    @TableField("user_name")
    private String userName;

    @ApiModelProperty("来源：MEETING/MANUAL")
    @TableField("source")
    private String source;
}
