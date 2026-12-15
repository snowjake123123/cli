package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 聊天组群成员vo
 *
 * @author sunxk
 * @since 2023-03-25
 */

@Getter
@Setter
@ToString
@ApiModel(value = "BizChatMemberVo", description = "聊天组群成员信息")
public class BizChatMemberVo implements Serializable {

    private static final long serialVersionUID = -65456762314657497L;

    @ApiModelProperty("成员id")
    private Long memberId;

    @ApiModelProperty("用户Id")
    private Long userId;

    @ApiModelProperty("是否移除用户")
    private Boolean isRemove;

    @ApiModelProperty("组群Id")
    private Long groupId;

    @ApiModelProperty(value = "发送消息用户")
    private String userName;

    @ApiModelProperty(value = "发送消息用户英文名")
    private String userEnName;

    @ApiModelProperty(value = "用户头像")
    private String userAvatar;


}

