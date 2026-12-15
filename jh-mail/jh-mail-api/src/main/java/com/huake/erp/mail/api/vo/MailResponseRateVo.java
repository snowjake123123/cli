package com.huake.erp.mail.api.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 邮件回复率统计响应结果
 *
 * @author 杨海生
 * @since 2025-7-24
 */
@Data
@ApiModel(value = "MailResponseRateVo", description = "邮件回复率统计响应结果")
public class MailResponseRateVo implements Serializable {

    @ApiModelProperty(value = "用户ID")
    private Long id;

    @ApiModelProperty(value = "邮件回复率（带百分号）")
    private String value;
}