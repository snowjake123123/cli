package com.huake.erp.mail.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 邮件收件人联想结果
 *
 * @author 杨海生
 * @since 2026-02-09
 */
@Data
@ApiModel(value = "MailRecipientSuggestVO", description = "邮件收件人联想结果")
public class MailRecipientSuggestVO {

    @ApiModelProperty("邮箱昵称")
    private String nickname;

    @ApiModelProperty("邮箱地址")
    private String email;
}
