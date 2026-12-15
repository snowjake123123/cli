package com.huake.erp.message.vo;

import com.google.common.collect.Lists;
import com.huake.erp.message.enums.MessagePushEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/**
 * 消息推送参数
 *
 * @author xiaokang
 * @since 2023-08-11
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class MessagePushParam implements Serializable {

    @Serial
    private static final long serialVersionUID = -8211441596708661693L;


    @ApiModelProperty("邮件消息推送扩展json数据：{'accountId': xxx, 'mailType': xxx}")
    private String mailExtJson;

    /**
     * @see MessagePushEnum
     */
    @ApiModelProperty("推送类型 0-其他消息 1-聊天消息(前端显式N秒后会自动关闭) 2- 作废待办消息 3-权限被刷新消息弹窗")
    private Integer pushType;

    @ApiModelProperty("消息接收方id")
    private Collection<Long> toIds;

    @ApiModelProperty("租户id 适用于定时任务发送消息场景")
    private Long tenantId;

    @ApiModelProperty("组织id 适用于定时任务发送消息场景")
    private Long orgId;

    @ApiModelProperty("消息体")
    private MessageBodyParam bodyParam;

    @ApiModelProperty("消息跳转参数")
    private List<MessageJumpParamVo> messageJumpParamVos;

    @ApiModelProperty("是否持久化 默认是")
    private Boolean isPersistence = true;

    /**
     * 部分参数构造
     */
    public MessagePushParam(Collection<Long> toIds, Long tenantId, Long orgId) {
        this.toIds = toIds;
        this.tenantId = tenantId;
        this.orgId = orgId;
    }

    /**
     * 部分参数构造
     */
    public MessagePushParam(Collection<Long> toIds) {
        this.toIds = toIds;
    }

    public List<MessageJumpParamVo> addMessageJump(Long billId, BizSourceBillTypeEnum billTypeEnum, String keyword, Long createBy) {
        if (messageJumpParamVos == null) {
            messageJumpParamVos = Lists.newArrayList();
        }
        MessageJumpParamVo messageJumpParamVo = new MessageJumpParamVo(billId, billTypeEnum.getValue(), keyword, createBy);
        messageJumpParamVos.add(messageJumpParamVo);
        return messageJumpParamVos;
    }

    public List<MessageJumpParamVo> addMessageJump(Long billId, BizSourceBillTypeEnum billTypeEnum, BizSourceBillTypeEnum sourceBillTypeEnum, String keyword, Long createBy) {
        if (messageJumpParamVos == null) {
            messageJumpParamVos = Lists.newArrayList();
        }
        MessageJumpParamVo messageJumpParamVo = new MessageJumpParamVo(billId, billTypeEnum.getValue(), sourceBillTypeEnum.getValue(), keyword, createBy);
        messageJumpParamVos.add(messageJumpParamVo);
        return messageJumpParamVos;
    }

}
