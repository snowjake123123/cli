package com.huake.erp.message.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 消息跳转表
 *
 * @author heyangyang
 * @since 2024-09-30
 */
@Getter
@Setter
@TableName("message_jump")
@ApiModel(value = "MessageJump对象", description = "消息跳转表")
public class MessageJump implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 消息id
     */
    @ApiModelProperty(value = "消息id")
    @TableId(value = "jump_id", type = IdType.ASSIGN_ID)
    private Long jumpId;

    /**
     * 发送人id
     */
    @ApiModelProperty(value = "发送人id")
    @TableField("message_id")
    private Long messageId;

    /**
     * 消息关键字 用来跳转
     */
    @ApiModelProperty(value = "消息关键字 用来跳转")
    @TableField("keyword")
    private String keyword;

    /**
     * 跳转单据id
     */
    @ApiModelProperty(value = "跳转单据id")
    @TableField("bill_id")
    private Long billId;

    @ApiModelProperty(value = "业务单据类型")
    @TableField("bill_type")
    private Integer billType;

    @ApiModelProperty(value = "源单据类型")
    @TableField("source_bill_type")
    private Integer sourceBillType;

    @ApiModelProperty(value = "创建人", hidden = true)
    @TableField("create_by")
    private Long createBy;
}
