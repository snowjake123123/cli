package com.huake.erp.flashnote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 云记关联（纪要为第一入口，可关联多处业务对象）
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fn_note_relation")
@ApiModel(value = "FlashNoteRelation对象", description = "AI 云记关联")
public class FlashNoteRelation extends BaseModel {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("AI 云记id")
    @TableField("note_id")
    private Long noteId;

    @ApiModelProperty("关联对象类型")
    @TableField("object_type")
    private String objectType;

    @ApiModelProperty("关联对象id")
    @TableField("object_id")
    private Long objectId;

    @ApiModelProperty("关联对象名称")
    @TableField("object_name")
    private String objectName;

    @ApiModelProperty("关联内容层级：A/B/C")
    @TableField("relation_level")
    private String relationLevel;

    @ApiModelProperty("是否板块内自动关联")
    @TableField("auto_flag")
    private Boolean autoFlag;

    @ApiModelProperty("创建人姓名")
    @TableField(value = "create_name", fill = FieldFill.INSERT)
    private String createName;

    @ApiModelProperty("当前账号可查看关联对象")
    @TableField(exist = false)
    private Boolean accessible;

    @ApiModelProperty("关联业务名称（展示用，不入库）")
    @TableField(exist = false)
    private String objectTypeName;
}
