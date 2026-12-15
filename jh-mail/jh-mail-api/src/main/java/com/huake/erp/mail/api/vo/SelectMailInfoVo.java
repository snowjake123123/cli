package com.huake.erp.mail.api.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件信息查询结果
 *
 * @author 杨海生
 * @since 2025-7-24
 */
@Data
@ApiModel(value = "SelectMailInfoVo", description = "邮件信息查询结果")
public class SelectMailInfoVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2460334082467908426L;

    @ApiModelProperty(value = "用户ID")
    private Long userId;

    @ApiModelProperty(value = "邮件地址")
    private String email;
}