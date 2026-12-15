package com.huake.erp.message.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 消息通知配置项与消息Key映射（平台级，无租户字段）
 *
 * @author kian
 * @since 2026-10-27
 */
@Getter
@Setter
@ToString
@TableName(value = "message_notify_item_key")
@ApiModel(value = "MessageNotifyItemKey", description = "消息通知配置项与消息Key映射")
public class MessageNotifyItemKey implements Serializable {

    @Serial
    private static final long serialVersionUID = -6305178203461182257L;

    @TableId(type = IdType.INPUT)
    @ApiModelProperty("消息Key（MessageKeyEnum.msgKey）")
    private String messageKey;

    @ApiModelProperty("所属配置项编码")
    private String itemCode;

    private Date createTime;
}
