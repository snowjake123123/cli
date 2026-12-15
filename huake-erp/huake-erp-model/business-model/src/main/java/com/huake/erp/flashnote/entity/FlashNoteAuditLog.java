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
 * AI 云记审计日志
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fn_note_audit_log")
@ApiModel(value = "FlashNoteAuditLog对象", description = "AI 云记审计日志")
public class FlashNoteAuditLog extends BaseModel {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("AI 云记id")
    @TableField("note_id")
    private Long noteId;

    @ApiModelProperty("动作：VIEW/RELATE/CLEAN/GRANT/EXPORT/BIND")
    @TableField("action")
    private String action;

    @ApiModelProperty("操作人id")
    @TableField("operator_id")
    private Long operatorId;

    @ApiModelProperty("操作人姓名")
    @TableField("operator_name")
    private String operatorName;

    @ApiModelProperty("明细")
    @TableField("detail")
    private String detail;
}
