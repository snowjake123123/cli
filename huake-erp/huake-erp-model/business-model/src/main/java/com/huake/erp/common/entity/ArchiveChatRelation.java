package com.huake.erp.common.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 沟通与档案关联关系表
 *
 * @author heyangyang
 * @since 2025-11-24
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("archive_chat_relation")
@ApiModel(value = "ArchiveChatRelation对象", description = "沟通与档案关联关系表")
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArchiveChatRelation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @ApiModelProperty(value = "主键")
    @TableId(value = "relation_id", type = IdType.ASSIGN_ID)
    private Long relationId;

    @ApiModelProperty("聊天平台联系人唯一主键")
    private Long chatContactId;

    @ApiModelProperty(value = "聊天平台的唯一号标识(例如：whatsapp号)")
    private String chatNumber;

    /**
     * 单据类型 58 客户档案 59 供货商类型 60 承运商 61 服务商(服务商)
     */
    @ApiModelProperty(value = "单据类型 58 客户档案 59 供货商类型 60 承运商 61 服务商(服务商)")
    private Integer billType;

    /**
     * 单据id
     */
    @ApiModelProperty(value = "单据id")
    private Long billId;

    /**
     * 联系人id
     */
    @ApiModelProperty(value = "联系人id")
    private Long archiveContactId;

    /**
     * 是否主关联 0 否 1 是
     */
    @ApiModelProperty(value = "是否主关联 0 否 1 是")
    @TableField("is_primary_whatsapp")
    private Boolean primaryWhatsapp;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间")
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 租户号
     */
    @ApiModelProperty(value = "租户号")
    private Long tenantId;
}
