package com.huake.erp.message.entity;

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
 * 用户消息提醒设置（按组织身份，只存与默认不同的项）
 *
 * @author kian
 * @since 2026-10-27
 */
@Getter
@Setter
@ToString
@TableName(value = "message_user_notify_setting")
@ApiModel(value = "MessageUserNotifySetting", description = "用户消息提醒设置")
public class MessageUserNotifySetting implements Serializable {

    @Serial
    private static final long serialVersionUID = 2970361185034460587L;

    @TableId
    private Long id;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("用户ID（组织身份）")
    private Long userId;

    @ApiModelProperty("配置项编码")
    private String itemCode;

    /**
     * @see com.huake.erp.message.enums.NotifyChannelEnum
     */
    @ApiModelProperty("渠道")
    private String channel;

    @ApiModelProperty("是否接收提醒")
    private Boolean enabled;

    private Date createTime;

    private Date updateTime;
}
