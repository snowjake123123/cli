package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizChatMessage;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author xiaokang
 * @since 2023-03-31
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class BizChatMessageVo extends BizChatMessage {

    @Serial
    private static final long serialVersionUID = 8493504248787580177L;

    @ApiModelProperty(value = "单据ID")
    private Long billId;

    /**
     * @see BizSourceBillTypeEnum
     */
    @ApiModelProperty(value = "单据类型 1销售询价单 5采购询价单")
    private Integer billType;

    @ApiModelProperty(value = "发送消息用户")
    private String userName;

    @ApiModelProperty(value = "发送消息用户英文名")
    private String userEnName;

    @ApiModelProperty(value = "用户头像")
    private String userAvatar;

    @ApiModelProperty(value = "文件信息")
    private BizFileResp file;

    @ApiModelProperty(value = "引用消息的文件信息")
    private BizFileResp quotedFile;

    @ApiModelProperty(value = "引用消息的用户头像")
    private String quotedUserAvatar;

    @ApiModelProperty(value = "引用消息的发送消息用户")
    private String quotedUserName;

    @ApiModelProperty(value = "引用消息的发送消息用户英文名")
    private String quotedUserEnName;

    @ApiModelProperty(value = "仅向撤回文字的原发送人返回的可编辑内容")
    private String reeditContent;

    @ApiModelProperty(value = "该消息是否启用阅读回执")
    private Boolean receiptTracked = false;

    private Integer recipientCount;

    private Integer readCount;

    private Integer unreadCount;

    private Boolean allRead;
}
