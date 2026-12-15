package com.huake.erp.mail.vo.send;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;


/**
 * 邮件发送后简要信息
 *
 * @author xiaokang
 * @since 2025-02-26
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel("邮件发送后简要信息")
public class MailSendSimpleVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6591826746627846028L;

    @ApiModelProperty("邮件MESSAGE_ID")
    private String messageId;

    @ApiModelProperty("邮件uid")
    private String uid;

    @ApiModelProperty("发送时间")
    private Date sendDate;

    @ApiModelProperty("邮件size")
    private String mailSize;


}
