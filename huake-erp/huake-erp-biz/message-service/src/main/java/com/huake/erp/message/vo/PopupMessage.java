package com.huake.erp.message.vo;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 弹窗消息格式
 *
 * @author xiaokang
 * @since 2023-04-06
 */
@Getter
@Setter
@ToString
public class PopupMessage implements Serializable {

    @Serial
    private static final long serialVersionUID = 8870146907002379714L;

    @ApiModelProperty("消息id")
    private Long messageId;

    @ApiModelProperty("发送人id")
    private Long fromId;

    @ApiModelProperty("接收者id")
    private List<Long> toIds;

    @ApiModelProperty("推送类型 0-其他消息 1-聊天消息(前端显式N秒后会自动关闭)")
    private Integer pushType;

    /**
     * @see com.huake.erp.message.enums.MessageTypeEnum
     */
    @ApiModelProperty("消息类型")
    private Integer msgType;

    /**
     * @see MessageKeyEnum
     */
    @ApiModelProperty("消息key")
    private String msgKey;

    @ApiModelProperty("消息标题")
    private String msgTitle;

    @ApiModelProperty("消息内容")
    private String msgContent;

    @ApiModelProperty("消息是否跳转")
    private Boolean isJump;

    @ApiModelProperty("所属组织ID")
    private Long orgId;

    @ApiModelProperty("邮件消息推送扩展json数据：{'accountId': xxx, 'mailType': xxx}")
    private String mailExtJson;

    @ApiModelProperty("关联记录id")
    private Long recordId;

    @ApiModelProperty("消息跳转关键字设置")
    private List<MessageJumpParamVo> messageJumpList;

    @ApiModelProperty("静默：接收人关闭了该类提醒，前端照常刷新未读数与页面，但不弹窗")
    private Boolean silent;

    /**
     * 新增跳转参数
     *
     * @param billId       单据id
     * @param billTypeEnum 单据类型
     * @param keyword      关键字
     */
    public List<MessageJumpParamVo> addMessageJump(Long billId, BizSourceBillTypeEnum billTypeEnum, String keyword, Long createBy) {
        if (messageJumpList == null) {
            messageJumpList = new ArrayList<>();
        }
        messageJumpList.add(new MessageJumpParamVo(billId, billTypeEnum.getValue(), keyword, createBy));
        return messageJumpList;
    }
}
