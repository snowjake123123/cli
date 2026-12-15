package com.huake.erp.message.vo;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-11-19
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName("delayed_message_push")
public class DelayedMessagePush {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键id")
    private Long id;

    private String messageKey;           // 消息KEY
    private String bodyParamJson;        // Object[] 序列化为 JSON
    private String toIdsJson;            // Set<Long> 序列化为 JSON
    private Long orgId;
    private Long tenantId;
    private String jumpParamsJson;       // List<MessageJumpParamVo> 序列化为 JSON
    private Date scheduledTime;
    private Integer status;      // 0-待推送, 1-成功, 2-永久失败
    private Integer retryCount;  // 新增：重试次数，默认0

    @TableField(fill = FieldFill.INSERT)
    private Date createdTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updatedTime;
}
