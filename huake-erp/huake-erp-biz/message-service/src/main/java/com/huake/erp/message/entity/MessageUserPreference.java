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
 * 用户消息偏好（按组织身份，只存与默认不同的项）
 *
 * @author kian
 * @since 2026-10-27
 */
@Getter
@Setter
@ToString
@TableName(value = "message_user_preference")
@ApiModel(value = "MessageUserPreference", description = "用户消息偏好")
public class MessageUserPreference implements Serializable {

    @Serial
    private static final long serialVersionUID = -1745029934170255398L;

    @TableId
    private Long id;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("用户ID（组织身份）")
    private Long userId;

    /**
     * @see com.huake.erp.message.enums.MessagePreferenceEnum
     */
    @ApiModelProperty("偏好键")
    private String prefKey;

    @ApiModelProperty("偏好值")
    private String prefValue;

    private Date createTime;

    private Date updateTime;
}
