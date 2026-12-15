package com.huake.erp.mail.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.Max;

/**
 * 邮件收件人联想请求参数
 *
 * @author 杨海生
 * @since 2026-02-09
 */
@Data
@ApiModel(value = "MailRecipientSuggestQuery", description = "邮件收件人联想请求参数")
public class MailRecipientSuggestQuery {

    @ApiModelProperty(value = "搜索关键字（邮箱昵称或地址）", required = true)
    private String keyword;

    @ApiModelProperty(value = "返回条数，默认5，最大20")
    @Max(value = 20, message = "{Max.MailRecipientSuggestQuery.limit}")
    private Integer limit = 5;
}
