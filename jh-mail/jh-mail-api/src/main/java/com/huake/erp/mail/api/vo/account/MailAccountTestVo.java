package com.huake.erp.mail.api.vo.account;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;


/**
 * 邮箱账号测试结果VO
 *
 * @author xiaokang
 * @since 2023-11-27
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MailAccountTestVo", description = "邮箱账号测试结果VO")
public class MailAccountTestVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -5619121384843773042L;

    @ApiModelProperty("连接接收服务器状态")
    private boolean connectionReceiveServerStatus = false;

    @ApiModelProperty("接收邮件状态")
    private boolean receiveStatus = false;

    @ApiModelProperty("连接发送服务器状态")
    private boolean connectionSendServerStatus = false;

    @ApiModelProperty("发送邮件状态")
    private boolean sendStatus = false;
}
