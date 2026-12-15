package com.huake.erp.message.entity;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.google.common.collect.Lists;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 消息内容表(MessageInfo)实体类
 *
 * @author sunxk
 * @since 2023-03-29
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "message_info")
@ApiModel(value = "MessageInfo", description = "消息内容表")
public class MessageInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2366388756277900556L;

    @ApiModelProperty("消息id")
    @TableId
    private Long messageId;

    @ApiModelProperty("发送人id")
    private Long fromId;

    @ApiModelProperty("接收者id")
    @NotBlank(message = "{NotBlank.MessageInfo.toIds}")
    private String toIds;

    @TableField(exist = false)
    @ApiModelProperty(hidden = true)
    private List<Long> destinationIds;

    @ApiModelProperty("消息模板id")
    private Long templateId;

    /**
     * @see com.huake.erp.message.enums.MessageTypeEnum
     */
    @ApiModelProperty("消息类型")
    @TableField(exist = false)
    private Integer messageType;

    /**
     * @see MessageKeyEnum
     */
    @ApiModelProperty("消息key")
    @TableField(exist = false)
    private String messageKey;

    @ApiModelProperty("消息标题")
    @NotBlank(message = "{NotBlank.MessageInfo.msgTitle}")
    private String msgTitle;

    @ApiModelProperty("消息内容")
    @NotBlank(message = "{NotBlank.MessageInfo.msgContent}")
    private String msgContent;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "删除状态")
    private Integer deleteFlag;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    @TableField(exist = false)
    private MessageKeyEnum messageKeyEnum;

    @ApiModelProperty("是否持久化")
    @TableField(exist = false)
    private Boolean isPersistence;

    @TableField(exist = false)
    @ApiModelProperty("邮件消息推送扩展json数据：{'accountId': xxx, 'mailType': xxx}")
    private String mailExtJson;

    /**
     * 获取消息目的地
     *
     * @return toIds
     */
    public List<Long> getDestinationIds() {
        if (CharSequenceUtil.isBlank(this.toIds)) {
            return Lists.newArrayList();
        }
        List<String> toIdList = CharSequenceUtil.split(this.toIds, StrPool.COMMA);
        // 兼容历史/脏数据（to_ids 中混入 "null"、空串等非法值）：跳过非法项，
        // 不能抛 NumberFormatException，否则消息推送异常会打断调用方主业务事务
        return toIdList.stream()
                .filter(CharSequenceUtil::isNotBlank)
                .filter(NumberUtil::isLong)
                .map(Long::valueOf)
                .toList();
    }


}



